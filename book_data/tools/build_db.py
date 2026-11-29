"""Build the app's database, ../database/riyad.db, from content/ (../database/README.md has its schema).

Usage: python tools/build_db.py

The app reads only this database. It holds the books, chapters and hadith of content/hadith/; a book
with no title (content/titles.json; none now) would go on in the book before. Each
hadith's text as pieces with their speaker roles (the text is kept only there: a second copy of it
whole would add a third to the file), and a copy simplified for search (arabic.simplify,
whose test cases in ../database/simplify.json the app's own simplify must pass too), indexed with
SQLite's full-text search. A hadith's short title is a phrase of its text, taken from the text with
its spelling and marks (title_text).

The commentary (content/commentary/, step 5) as the app shows it, its misprints corrected, with the
printed words and the reasons in corrections: the word meanings, each term linked to its words in the
hadith's text (commentary.term_links), the benefits, stored once with the hadith they are printed
after and shared with the hadith before it that they cover too, and the cross-references with the
hadith they name.

The narrator biographies (content/narrators.json, step 6) as the app shows them, their misprints corrected, with
the printed words and the reasons in narrator_corrections; a cross-reference (a kunya, «ابن فلان») with the
biography it sends the reader to. And each hadith's links to the biographies of the narrators its isnad names
(content/narrator_links.json), as ranges of its text like the terms'.

The database is made anew each time, and the same content makes the same file. It is committed, so
the app can be built without the content tools: build it again when the app should get the latest
content (each commit of it adds its whole size to the repository).
"""

import hashlib
import json
import re
import sqlite3

from arabic import simplify, words
from commentary import corrected, kept, term_links
import narrators as narrator_entries
from sources import REPO, ROOT

CONTENT = ROOT / "content"
OUT = REPO / "database" / "riyad.db"
CASES = REPO / "database" / "simplify.json"
SCHEMA_VERSION = 5   # raise it whenever the tables change, so the app can tell
WORD = re.compile(r"[ء-يٱً-ْٰ]+|ﷺ")  # a word of the text, its marks included, without the punctuation around it

SCHEMA = f"""
PRAGMA user_version = {SCHEMA_VERSION};
CREATE TABLE info (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE books (
    id INTEGER PRIMARY KEY,
    title TEXT
);
CREATE TABLE chapters (
    id INTEGER PRIMARY KEY,
    book_id INTEGER NOT NULL REFERENCES books (id),
    title TEXT NOT NULL
);
CREATE INDEX chapters_book ON chapters (book_id);
CREATE TABLE hadith (
    id INTEGER PRIMARY KEY,
    book_id INTEGER NOT NULL REFERENCES books (id),
    chapter_id INTEGER NOT NULL REFERENCES chapters (id),
    title TEXT NOT NULL,
    page INTEGER NOT NULL,
    search_text TEXT NOT NULL
);
CREATE INDEX hadith_book ON hadith (book_id);
CREATE INDEX hadith_chapter ON hadith (chapter_id);
CREATE TABLE matn_pieces (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq INTEGER NOT NULL,
    role TEXT NOT NULL CHECK (role IN ('narration', 'prophet', 'speech', 'gloss')),
    text TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;
CREATE TABLE meanings (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq INTEGER NOT NULL,
    term TEXT NOT NULL,
    meaning TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;
CREATE TABLE term_links (
    hadith_id INTEGER NOT NULL,
    seq INTEGER NOT NULL,
    start INTEGER NOT NULL,
    length INTEGER NOT NULL,
    PRIMARY KEY (hadith_id, seq, start),
    FOREIGN KEY (hadith_id, seq) REFERENCES meanings (hadith_id, seq)
) WITHOUT ROWID;
CREATE TABLE benefits (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq INTEGER NOT NULL,
    text TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;
CREATE TABLE shared_benefits (
    hadith_id INTEGER PRIMARY KEY REFERENCES hadith (id),
    benefits_of INTEGER NOT NULL REFERENCES hadith (id)
);
CREATE TABLE cross_refs (
    hadith_id INTEGER PRIMARY KEY REFERENCES hadith (id),
    text TEXT NOT NULL
);
CREATE TABLE cross_ref_targets (
    hadith_id INTEGER NOT NULL REFERENCES cross_refs (hadith_id),
    seq INTEGER NOT NULL,
    target_id INTEGER NOT NULL REFERENCES hadith (id),
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;
CREATE TABLE corrections (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    part TEXT NOT NULL CHECK (part IN ('cross_ref', 'term', 'meaning', 'benefit')),
    seq INTEGER,
    printed TEXT NOT NULL,
    correction TEXT NOT NULL,
    reason TEXT NOT NULL
);
CREATE INDEX corrections_hadith ON corrections (hadith_id);
CREATE TABLE narrators (
    id INTEGER PRIMARY KEY,
    section INTEGER NOT NULL CHECK (section BETWEEN 1 AND 4),
    name TEXT NOT NULL,
    biography TEXT NOT NULL,
    page INTEGER NOT NULL,
    see_id INTEGER REFERENCES narrators (id)
);
CREATE TABLE narrator_corrections (
    narrator_id INTEGER NOT NULL REFERENCES narrators (id),
    part TEXT NOT NULL CHECK (part IN ('name', 'biography')),
    printed TEXT NOT NULL,
    correction TEXT NOT NULL,
    reason TEXT NOT NULL
);
CREATE TABLE narrator_links (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    start INTEGER NOT NULL,
    length INTEGER NOT NULL,
    narrator_id INTEGER NOT NULL REFERENCES narrators (id),
    PRIMARY KEY (hadith_id, start, narrator_id)
) WITHOUT ROWID;
CREATE INDEX narrator_links_narrator ON narrator_links (narrator_id);
CREATE VIRTUAL TABLE hadith_search USING fts5 (search_text, content = 'hadith', content_rowid = 'id',
                                               tokenize = 'trigram');
"""


def check_simplify() -> None:
    """simplify() must pass the test cases the app's own simplify is held to."""
    cases = json.loads(CASES.read_text(encoding="utf-8"))["cases"]
    wrong = [f"«{text}» gives «{simplify(text)}», not «{want}»" for text, want in cases if simplify(text) != want]
    if wrong:
        raise SystemExit(f"simplify() fails {CASES.relative_to(REPO)}: " + "; ".join(wrong))


def joined(found: list[tuple[str, int, int]]) -> list[tuple[str, int, int]]:
    """Normalized words with their place in the text, a lone «و» or «ف» joined to the word after it,
    because the titles taken from v1 often space it off («نعم،و لك أجر»)."""
    out = []
    for w, start, end in found:
        if out and out[-1][0] in ("و", "ف"):
            out[-1] = (out[-1][0] + w, out[-1][1], end)
        else:
            out.append((w, start, end))
    return out


def title_text(title: str, matn: str) -> str | None:
    """The short title as the hadith's text prints it. The titles come from v1, and most are a phrase
    of the hadith («إنما الأعمال بالنيات»), so the phrase is taken from the text, with its spelling and
    marks. None when the title isn't a phrase of the text."""
    want = [w for w, _, _ in joined([(w, 0, 0) for m in WORD.finditer(title) for w in words(m.group())])]
    have = joined([(w, m.start(), m.end()) for m in WORD.finditer(matn) for w in words(m.group())])
    seq = [w for w, _, _ in have]
    for k in range(len(have) - len(want) + 1 if want else 0):
        if seq[k:k + len(want)] == want:
            return " ".join(matn[have[k][1]:have[k + len(want) - 1][2]].split())
    return None


def content_version() -> str:
    """A short hash of the content the database is built from."""
    digest = hashlib.sha256()
    extra = [f for f in (CONTENT / "narrators.json", CONTENT / "narrator_links.json") if f.exists()]
    for f in sorted((CONTENT / "hadith").glob("*.json")) + sorted((CONTENT / "commentary").glob("[0-9][0-9].json")) + extra:
        digest.update(f.read_bytes())
    return digest.hexdigest()[:12]


PARTS = {"see": "cross_ref", "term": "term", "meaning": "meaning", "benefits": "benefit"}


def add_commentary(db: sqlite3.Connection, i: int, matn: str, entry: dict) -> None:
    """A hadith's commentary as the app shows it: corrected, the terms linked to the text (character offsets into
    the hadith's text, its pieces joined; all of it is in the BMP, so they are UTF-16 offsets too)."""
    e = corrected(entry)
    db.executemany("INSERT INTO meanings VALUES (?, ?, ?, ?)",
                   [(i, k, m["term"], m["meaning"]) for k, m in enumerate(e["meanings"], 1)])
    for k, links in enumerate(term_links(e["meanings"], matn), 1):
        if links is None:
            raise SystemExit(f"h. {i}: meaning {k}'s term isn't in the hadith's text (commentary.py check)")
        db.executemany("INSERT INTO term_links VALUES (?, ?, ?, ?)", [(i, k, a, b - a) for a, b in links])
    db.executemany("INSERT INTO benefits VALUES (?, ?, ?)", [(i, k, b) for k, b in enumerate(e["benefits"], 1)])
    db.executemany("INSERT INTO shared_benefits VALUES (?, ?)", [(j, i) for j in e["shared_with"]])
    if e["see"]:
        db.execute("INSERT INTO cross_refs VALUES (?, ?)", (i, e["see"]))
        db.executemany("INSERT INTO cross_ref_targets VALUES (?, ?, ?)",
                       [(i, k, j) for k, j in enumerate(e["see_ids"], 1)])
    for c in entry["corrections"]:
        where = c["part"].split(".")
        part = PARTS[where[-1] if where[0] == "meanings" else where[0]]
        db.execute("INSERT INTO corrections VALUES (?, ?, ?, ?, ?, ?)",
                   (i, part, None if part == "cross_ref" else int(where[1]) + 1, c["printed"], c["correction"],
                    c["reason"]))


def add_narrators(db: sqlite3.Connection, texts: dict[int, str]) -> None:
    """The biographies as the app shows them (corrected), and each hadith's links to them: the n-th occurrence of
    the linked words in the hadith's text, as character offsets (UTF-16 offsets too, as for the terms)."""
    path = CONTENT / "narrators.json"
    if not path.exists():
        return
    data = json.loads(path.read_text(encoding="utf-8"))
    for e in data["narrators"]:
        c = narrator_entries.corrected(e)
        db.execute("INSERT INTO narrators VALUES (?, ?, ?, ?, ?, ?)",
                   (e["id"], e["section"], c["name"], c["biography"], e["pages"][0], e.get("see")))
        db.executemany("INSERT INTO narrator_corrections VALUES (?, ?, ?, ?, ?)",
                       [(e["id"], x["part"], x["printed"], x["correction"], x["reason"]) for x in e["corrections"]])
    links = CONTENT / "narrator_links.json"
    if not links.exists():
        return
    for i, items in json.loads(links.read_text(encoding="utf-8")).items():
        text = texts[int(i)]
        for x in items:
            if x["narrator"] is None:
                continue
            at = -1
            for _ in range(x["n"]):
                at = text.find(x["text"], at + 1)
            if at < 0:
                raise SystemExit(f"h. {i}: «{x['text']}» ({x['n']}) isn't in the hadith's text (run narrator_links.py propose)")
            db.execute("INSERT INTO narrator_links VALUES (?, ?, ?, ?)", (int(i), at, len(x["text"]), x["narrator"]))


def main() -> None:
    check_simplify()
    OUT.parent.mkdir(exist_ok=True)
    tmp = OUT.with_name(OUT.name + ".tmp")
    tmp.unlink(missing_ok=True)
    db = sqlite3.connect(tmp)
    db.executescript(SCHEMA)
    ids, from_v1, book_id, texts = [], 0, 0, {}
    commentary = kept()
    for f in sorted((CONTENT / "hadith").glob("*.json")):
        book = json.loads(f.read_text(encoding="utf-8"))
        # The files follow v1's books. A book with no title goes on in the book before (none now: book 20,
        # which the print gives no كتاب heading, has the editions' «كتاب الاستغفار», content/titles.json).
        if book["title"] is not None or book_id == 0:
            book_id += 1
            db.execute("INSERT INTO books VALUES (?, ?)", (book_id, book["title"]))
        for c in book["chapters"]:
            db.execute("INSERT INTO chapters VALUES (?, ?, ?)", (c["number"], book_id, c["title"]))
            for h in c["hadith"]:
                matn = "".join(p["text"] for p in h["matn"])
                title = title_text(h["title"], matn)
                from_v1 += title is None
                db.execute("INSERT INTO hadith VALUES (?, ?, ?, ?, ?, ?)",
                           (h["id"], book_id, c["number"], title or h["title"], h["page"], simplify(matn)))
                db.executemany("INSERT INTO matn_pieces VALUES (?, ?, ?, ?)",
                               [(h["id"], k, p["role"], p["text"]) for k, p in enumerate(h["matn"], 1)])
                if any(ord(ch) > 0xFFFF for ch in matn):
                    raise SystemExit(f"h. {h['id']}: a character outside the BMP, so offsets in it differ in UTF-16")
                if h["id"] in commentary:
                    add_commentary(db, h["id"], matn, commentary[h["id"]])
                ids.append(h["id"])
                texts[h["id"]] = matn
    if ids != list(range(1, len(ids) + 1)):
        raise SystemExit("the hadith aren't numbered 1, 2, 3, … in the book's order")
    add_narrators(db, texts)
    db.execute("INSERT INTO hadith_search (hadith_search) VALUES ('rebuild')")
    checked = sum(len(json.loads(f.read_text(encoding="utf-8"))) for f in (CONTENT / "matn").glob("[0-9][0-9].json"))
    info = {"schema": SCHEMA_VERSION, "content": content_version(), "hadith": len(ids), "matn_checked": checked}
    db.executemany("INSERT INTO info VALUES (?, ?)", [(k, str(v)) for k, v in info.items()])
    broken = db.execute("PRAGMA foreign_key_check").fetchall()
    if broken:
        raise SystemExit(f"rows that refer to nothing: {broken[:5]}")
    db.commit()
    db.execute("VACUUM")
    db.close()
    tmp.replace(OUT)
    counts = {t: sqlite3.connect(OUT).execute(f"SELECT count(*) FROM {t}").fetchone()[0]
              for t in ("books", "chapters", "hadith", "matn_pieces", "meanings", "term_links", "benefits",
                        "shared_benefits", "cross_refs", "cross_ref_targets", "corrections", "narrators",
                        "narrator_corrections", "narrator_links")}
    print(f"{OUT.relative_to(REPO)}: {OUT.stat().st_size / 1e6:.1f} MB, content {info['content']},"
          f" matn checked in {checked} of {len(ids)} hadith")
    print(", ".join(f"{t} {n}" for t, n in counts.items()))
    print(f"short titles that aren't a phrase of their hadith, so still v1's: {from_v1}")


if __name__ == "__main__":
    main()
