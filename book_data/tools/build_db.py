"""Build the app's database, output/riyad.db, from content/ (docs/database.md has its schema, schema 6).

Usage: python tools/build_db.py

The app reads only this database, and the database holds only what the app shows:

- The books, and all 372 chapters: those of content/hadith/, and the five with an introduction but no numbered
  hadith (content/numbering.json's chapters_missing), each in the book of the chapter before it, as the print
  sets them (book 5's heading opens p. 644, after chapter 126 on p. 643), with their titles from
  content/titles.json, weighed under rule 8 like the others. A book with no title would go on in
  the book before (none now: content/titles.json).
- Each hadith's text as pieces with their roles, `speech` (other people's words) shown as `narration`, since the
  app sets apart only the Prophet's words; its short title as a phrase of its text, with the text's spelling and
  marks (title_text); and a copy simplified for search (arabic.simplify, whose test cases in
  docs/simplify.json the app's own simplify must pass too).
- The commentary (content/commentary/) as the app shows it, its misprints corrected: the word meanings, the
  benefits, the hadith whose benefits list a hadith shares (benefits_of), and the cross-reference's text.
- The narrator biographies a hadith links to (content/narrators.json, corrected), and each hadith's links to them
  (content/narrator_links.json) in the order its text names them.
- The chapter introductions (content/introductions.json): Nawawi's words, and the verses with their surah and
  ayahs; the names of the surahs they quote come from Tanzil's metadata (introductions.suras()).
- v1's hadith ids as ranges of book numbers (from old_id), so v1's bookmarks carry over.
- The view `pages`: the reading order.

It checks what the app relies on as it goes, and stops on the first thing wrong. The database is made anew each
time, and the same content makes the same file. It is committed, so the app can be built without the content
tools: build it again when the app should get the latest content (each commit of it adds its whole size to the
repository). tests/test_db.py checks the finished file.
"""

import hashlib
import json
import re
import sqlite3
import xml.etree.ElementTree as ET

from arabic import simplify, words
from commentary import corrected, kept
import introductions
import narrators as narrator_entries
from sources import REPO, ROOT

CONTENT = ROOT / "content"
OUT = ROOT / "output" / "riyad.db"   # not in git: each app copies it in (docs/database.md)
CASES = ROOT / "docs" / "simplify.json"
V1_LAST = 1893   # v1's last hadith id
WORD = re.compile(r"[ء-يٱً-ْٰ]+|ﷺ")  # a word of the text, its marks included, without the punctuation around it

# As docs/database.md has it, without the comments; tests/test_db.py checks that the two agree.
SCHEMA = """
CREATE TABLE books (
    id    INTEGER PRIMARY KEY,
    title TEXT NOT NULL
);

CREATE TABLE chapters (
    id      INTEGER PRIMARY KEY,
    book_id INTEGER NOT NULL REFERENCES books (id),
    title   TEXT NOT NULL
);
CREATE INDEX chapters_book ON chapters (book_id);

CREATE TABLE hadith (
    id          INTEGER PRIMARY KEY,
    chapter_id  INTEGER NOT NULL REFERENCES chapters (id),
    title       TEXT NOT NULL,
    search_text TEXT NOT NULL,
    benefits_of INTEGER REFERENCES hadith (id),
    cross_ref   TEXT
);
CREATE INDEX hadith_chapter ON hadith (chapter_id);
CREATE INDEX hadith_benefits_of ON hadith (benefits_of) WHERE benefits_of IS NOT NULL;

CREATE TABLE matn_pieces (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    role      TEXT NOT NULL CHECK (role IN ('narration', 'prophet', 'gloss')),
    text      TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE meanings (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    term      TEXT NOT NULL,
    meaning   TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE benefits (
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    text      TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE narrators (
    id        INTEGER PRIMARY KEY,
    name      TEXT NOT NULL,
    biography TEXT NOT NULL
);

CREATE TABLE narrator_links (
    hadith_id   INTEGER NOT NULL REFERENCES hadith (id),
    seq         INTEGER NOT NULL,
    narrator_id INTEGER NOT NULL REFERENCES narrators (id),
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE intro_pieces (
    chapter_id INTEGER NOT NULL REFERENCES chapters (id),
    seq        INTEGER NOT NULL,
    text       TEXT NOT NULL,
    surah      INTEGER REFERENCES surahs (number),
    ayah_from  INTEGER,
    ayah_to    INTEGER,
    PRIMARY KEY (chapter_id, seq),
    CHECK ((surah IS NULL) = (ayah_from IS NULL) AND (surah IS NULL) = (ayah_to IS NULL))
) WITHOUT ROWID;

CREATE TABLE surahs (
    number INTEGER PRIMARY KEY,
    name   TEXT NOT NULL
);

CREATE TABLE v1_ids (
    v1_from INTEGER PRIMARY KEY,
    shift   INTEGER NOT NULL
);

CREATE VIEW pages AS
    SELECT id AS chapter_id, NULL AS hadith_id FROM chapters c
        WHERE EXISTS (SELECT 1 FROM intro_pieces i WHERE i.chapter_id = c.id)
    UNION ALL
    SELECT chapter_id, id FROM hadith;
"""

ROLES = {"narration": "narration", "speech": "narration", "prophet": "prophet", "gloss": "gloss"}


def fail(message: str) -> None:
    raise SystemExit(f"build_db: {message}")


def read(name: str):
    return json.loads((CONTENT / name).read_text(encoding="utf-8"))


def check_simplify() -> None:
    """simplify() must pass the test cases the app's own simplify is held to."""
    cases = json.loads(CASES.read_text(encoding="utf-8"))["cases"]
    wrong = [f"«{text}» gives «{simplify(text)}», not «{want}»" for text, want in cases if simplify(text) != want]
    if wrong:
        fail(f"simplify() fails {CASES.relative_to(REPO)}: " + "; ".join(wrong))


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
    files = (sorted((CONTENT / "hadith").glob("*.json")) + sorted((CONTENT / "commentary").glob("[0-9][0-9].json"))
             + [CONTENT / n for n in ("numbering.json", "titles.json", "narrators.json", "narrator_links.json",
                                    "introductions.json")])
    for f in files:
        digest.update(f.read_bytes())
    return digest.hexdigest()[:12]


def chapter_title(titles: dict, n: int) -> str:
    """A chapter's title as content/titles.json settles it: the editions' where they outvote the print (rule 8),
    else the heading as read on the scan (a misprint already corrected), as titles.apply gives content/hadith/."""
    key = str(n)
    if key in titles.get("editions", {}):
        return titles["editions"][key][1]
    if key not in titles["chapters"]:
        fail(f"chapter {n} has no title in content/titles.json")
    return titles["chapters"][key]


def add_books(db: sqlite3.Connection) -> dict[int, dict]:
    """The books, chapters and hadith of content/hadith/, and the chapters with no hadith. Returns the hadith by id,
    each with its chapter's number and its text as one string."""
    hadith, book_of, book_id = {}, {}, 0
    for f in sorted((CONTENT / "hadith").glob("*.json")):
        book = json.loads(f.read_text(encoding="utf-8"))
        # The files follow v1's books. A book with no title goes on in the book before (none now: book 20,
        # which the print gives no كتاب heading, has the editions' «كتاب الاستغفار», content/titles.json).
        if book["title"] is not None or book_id == 0:
            if not book["title"]:
                fail(f"{f.name}: the first book has no title")
            book_id += 1
            db.execute("INSERT INTO books VALUES (?, ?)", (book_id, book["title"]))
        for c in book["chapters"]:
            book_of[c["number"]] = book_id
            db.execute("INSERT INTO chapters VALUES (?, ?, ?)", (c["number"], book_id, c["title"]))
            for h in c["hadith"]:
                hadith[h["id"]] = {**h, "chapter": c["number"], "text": "".join(p["text"] for p in h["matn"])}
    if list(hadith) != list(range(1, len(hadith) + 1)):
        fail("the hadith aren't numbered 1, 2, 3, … in the book's order")
    titles = read("titles.json")
    for c in read("numbering.json")["chapters_missing"]:
        n = c["number"]
        if n in book_of:
            continue   # in the content since step 3 (261, which holds hadith 1548)
        if n - 1 not in book_of:
            fail(f"chapter {n} has no hadith and no chapter before it to take the book of")
        book_of[n] = book_of[n - 1]
        db.execute("INSERT INTO chapters VALUES (?, ?, ?)", (n, book_of[n], chapter_title(titles, n)))
    if sorted(book_of) != list(range(1, len(book_of) + 1)):
        fail("the chapters aren't numbered 1, 2, 3, … with none missing")
    if [book_of[n] for n in sorted(book_of)] != sorted(book_of.values()):
        fail("a chapter's book comes before the book of the chapter before it")
    return hadith


def add_hadith(db: sqlite3.Connection, hadith: dict[int, dict]) -> int:
    """Each hadith's row, its text in pieces, and its commentary. Returns how many short titles are still v1's."""
    commentary = {i: corrected(e) for i, e in kept().items()}
    if set(commentary) != set(hadith):
        fail(f"hadith with no commentary entry: {sorted(set(hadith) - set(commentary))[:5]}, "
             f"entries with no hadith: {sorted(set(commentary) - set(hadith))[:5]}")
    benefits_of = {}
    for i, e in commentary.items():
        for j in e["shared_with"]:
            if j in benefits_of or j == i or j not in hadith:
                fail(f"h. {i}: shared_with names {j}, which is itself, not a hadith, or shares another list")
            if not e["benefits"]:
                fail(f"h. {i}: shares its benefits with {j}, but has none")
            benefits_of[j] = i
    from_v1 = 0
    for i, h in hadith.items():
        title = title_text(h["title"], h["text"])
        from_v1 += title is None
        e = commentary[i]
        db.execute("INSERT INTO hadith VALUES (?, ?, ?, ?, ?, ?)",
                   (i, h["chapter"], title or h["title"], simplify(h["text"]), benefits_of.get(i), e["see"]))
        if not h["matn"]:
            fail(f"h. {i} has no text")
        for k, p in enumerate(h["matn"], 1):
            if p["role"] not in ROLES:
                fail(f"h. {i}: piece {k} has the role «{p['role']}»")
            db.execute("INSERT INTO matn_pieces VALUES (?, ?, ?, ?)", (i, k, ROLES[p["role"]], p["text"]))
        db.executemany("INSERT INTO meanings VALUES (?, ?, ?, ?)",
                       [(i, k, m["term"], m["meaning"]) for k, m in enumerate(e["meanings"], 1)])
        db.executemany("INSERT INTO benefits VALUES (?, ?, ?)", [(i, k, b) for k, b in enumerate(e["benefits"], 1)])
    return from_v1


def add_narrators(db: sqlite3.Connection, hadith: dict[int, dict]) -> None:
    """Each hadith's links to the biographies, in the order its text names them (the n-th occurrence of the
    linked words), and the biographies they link to, as the app shows them (corrected)."""
    entries = {e["id"]: e for e in read("narrators.json")["narrators"]}
    linked = set()
    for i, items in read("narrator_links.json").items():
        i, text, found = int(i), hadith[int(i)]["text"], []
        for k, x in enumerate(items):
            if x["narrator"] is None:
                continue
            at = -1
            for _ in range(x["n"]):
                at = text.find(x["text"], at + 1)
            if at < 0:
                fail(f"h. {i}: «{x['text']}» ({x['n']}) isn't in the hadith's text (run narrator_links.py propose)")
            if x["narrator"] not in entries or entries[x["narrator"]].get("see"):
                fail(f"h. {i}: links to {x['narrator']}, which isn't a biography")
            found.append((at, k, x["narrator"]))
        ids = [n for _, _, n in sorted(found)]
        if len(set(ids)) != len(ids):
            fail(f"h. {i} links to the same narrator twice")
        db.executemany("INSERT INTO narrator_links VALUES (?, ?, ?)", [(i, k, n) for k, n in enumerate(ids, 1)])
        linked.update(ids)
    for n in sorted(linked):
        c = narrator_entries.corrected(entries[n])
        db.execute("INSERT INTO narrators VALUES (?, ?, ?)", (n, c["name"], c["biography"]))


def add_introductions(db: sqlite3.Connection) -> None:
    """The chapter introductions' pieces, and the surahs their verses quote, by Tanzil's names."""
    meta = ET.fromstring(introductions._get(introductions.QURAN / "quran-data.xml", introductions.META))
    surahs = {int(s.get("index")): (s.get("name"), int(s.get("ayas"))) for s in meta.iter("sura")}
    chapters = {n for (n,) in db.execute("SELECT id FROM chapters")}
    quoted = set()
    for c, intro in read("introductions.json").items():
        c = int(c)
        if c not in chapters:
            fail(f"content/introductions.json has chapter {c}, which isn't a chapter")
        for k, p in enumerate(intro["pieces"], 1):
            if "lead" in p:
                db.execute("INSERT INTO intro_pieces VALUES (?, ?, ?, NULL, NULL, NULL)", (c, k, p["lead"]))
                continue
            v = p["verse"]
            s, first, last = v["surah"], v["from"][0], v["to"][0]
            if s not in surahs or not 1 <= first <= last <= surahs[s][1]:
                fail(f"chapter {c}, piece {k}: surah {s}, ayahs {first}–{last} aren't in the Qur'an")
            db.execute("INSERT INTO intro_pieces VALUES (?, ?, ?, ?, ?, ?)", (c, k, p["text"], s, first, last))
            quoted.add(s)
    db.executemany("INSERT INTO surahs VALUES (?, ?)", [(s, surahs[s][0]) for s in sorted(quoted)])


def add_v1_ids(db: sqlite3.Connection, hadith: dict[int, dict]) -> None:
    """v1's hadith ids as ranges with the shift to add: a v1 id opens the first hadith of its entry (v1 merged two
    hadith in two entries), and an id with no hadith opens the one before it (v1 454, a cross-reference the book
    doesn't number, opens 456, v1 453's)."""
    first = {}
    for i, h in hadith.items():
        if h["old_id"] is not None:
            first[h["old_id"]] = min(first.get(h["old_id"], i), i)
    opens, ranges = {}, []
    for v in range(1, V1_LAST + 1):
        opens[v] = first.get(v, opens.get(v - 1))
        if opens[v] is None:
            fail(f"v1 {v} opens no hadith")
        if not ranges or ranges[-1][1] != opens[v] - v:
            ranges.append((v, opens[v] - v))
    if max(first) != V1_LAST:
        fail(f"v1's last hadith id is {max(first)}, not {V1_LAST}")
    db.executemany("INSERT INTO v1_ids VALUES (?, ?)", ranges)
    query = "SELECT ? + shift FROM v1_ids WHERE v1_from <= ? ORDER BY v1_from DESC LIMIT 1"
    wrong = [v for v in opens if db.execute(query, (v, v)).fetchone()[0] != opens[v]]
    if wrong:
        fail(f"the ranges map v1 {wrong[:5]} to the wrong hadith")


def check_pages(db: sqlite3.Connection, hadith: dict[int, dict]) -> int:
    """The reading order: every chapter has a page, the hadith come in the book's order, and a chapter's introduction
    just before its first hadith. Returns how many pages there are."""
    pages = db.execute("SELECT chapter_id, hadith_id FROM pages ORDER BY chapter_id, hadith_id").fetchall()
    ids = [h for _, h in pages if h is not None]
    if ids != list(hadith):
        fail("the reading order doesn't list the hadith in the book's order")
    chapters = {n for (n,) in db.execute("SELECT id FROM chapters")}
    if {c for c, _ in pages} != chapters:
        fail(f"chapters with no page: {sorted(chapters - {c for c, _ in pages})}")
    for k, (c, h) in enumerate(pages):
        if h is None and k + 1 < len(pages) and pages[k + 1][0] == c and pages[k + 1][1] is None:
            fail(f"chapter {c} has two introduction pages")
    return len(pages)


def main() -> None:
    check_simplify()
    OUT.parent.mkdir(exist_ok=True)
    tmp = OUT.with_name(OUT.name + ".tmp")
    tmp.unlink(missing_ok=True)
    db = sqlite3.connect(tmp)
    db.executescript(SCHEMA)
    hadith = add_books(db)
    from_v1 = add_hadith(db, hadith)
    add_narrators(db, hadith)
    add_introductions(db)
    add_v1_ids(db, hadith)
    pages = check_pages(db, hadith)
    broken = db.execute("PRAGMA foreign_key_check").fetchall()
    if broken:
        fail(f"rows that refer to nothing: {broken[:5]}")
    db.commit()
    db.execute("VACUUM")
    db.close()
    tmp.replace(OUT)
    with sqlite3.connect(OUT) as out:
        counts = {t: out.execute(f"SELECT count(*) FROM {t}").fetchone()[0]
                  for t in ("books", "chapters", "hadith", "matn_pieces", "meanings", "benefits", "narrators",
                            "narrator_links", "intro_pieces", "surahs", "v1_ids")}
    out.close()
    print(f"{OUT.relative_to(REPO)}: {OUT.stat().st_size / 1e6:.1f} MB, content {content_version()}, {pages} pages")
    print(", ".join(f"{t} {n}" for t, n in counts.items()))
    print(f"short titles that aren't a phrase of their hadith, so still v1's: {from_v1}")
    print("now run the tests: .venv/bin/python -m pytest tests")


if __name__ == "__main__":
    main()
