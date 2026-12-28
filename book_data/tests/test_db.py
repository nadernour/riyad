"""Tests of the app's database, output/riyad.db: the file the apps copy in, checked against its plan
(docs/database.md) and against content/, whatever build made it.

Usage, from book_data/: .venv/bin/python -m pytest tests
       RIYAD_DB=other.db .venv/bin/python -m pytest tests     another file, e.g. a build not yet copied over

tools/build_db.py checks the content as it builds; these check the finished file, after each build and before
each commit of it. The query plans are this Python's SQLite's; Android's is older, so the app's own tests open the
file there too.
"""

import functools
import json
import os
import re
import sqlite3
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parent.parent   # book_data/
sys.path.insert(0, str(ROOT / "tools"))

from arabic import simplify, words  # noqa: E402
from commentary import corrected, kept  # noqa: E402
import introductions  # noqa: E402
import narrators as narrator_entries  # noqa: E402

DB = Path(os.environ.get("RIYAD_DB", ROOT / "output" / "riyad.db"))
PLAN = ROOT / "docs" / "database.md"
CONTENT = ROOT / "content"

# The figures the plan gives (docs/database.md, the README's artifact): change them there and here together.
FIGURES = {
    "books": 20, "chapters": 372, "hadith": 1898, "narrators": 258, "surahs": 84, "v1_ids": 8, "intro_pieces": 996,
    "hadith WHERE benefits_of IS NOT NULL": 106, "hadith WHERE cross_ref IS NOT NULL": 97,
    "(SELECT DISTINCT chapter_id FROM intro_pieces)": 181, "pages": 2079,
}

# The app's queries (docs/database.md, "How the app uses it"). Only those in WHOLE read every row, by design.
APP = {
    "reading order": "SELECT chapter_id, hadith_id FROM pages ORDER BY chapter_id, hadith_id",
    "books": "SELECT id, title FROM books ORDER BY id",
    "chapters of a book": "SELECT id, title FROM chapters WHERE book_id = ? ORDER BY id",
    "hadith of a chapter": "SELECT id, title FROM hadith WHERE chapter_id = ? ORDER BY id",
    "chapter": "SELECT c.title, b.title FROM chapters c JOIN books b ON b.id = c.book_id WHERE c.id = ?",
    "hadith": "SELECT h.title, h.benefits_of, h.cross_ref, c.id, c.title, b.title FROM hadith h"
              " JOIN chapters c ON c.id = h.chapter_id JOIN books b ON b.id = c.book_id WHERE h.id = ?",
    "text": "SELECT role, text FROM matn_pieces WHERE hadith_id = ? ORDER BY seq",
    "meanings": "SELECT term, meaning FROM meanings WHERE hadith_id = ? ORDER BY seq",
    "benefits": "SELECT text FROM benefits WHERE hadith_id = ? ORDER BY seq",
    "benefits shared": "SELECT EXISTS (SELECT 1 FROM hadith WHERE benefits_of = ?)",
    "narrators": "SELECT n.name, n.biography FROM narrator_links l JOIN narrators n ON n.id = l.narrator_id"
                 " WHERE l.hadith_id = ? ORDER BY l.seq",
    "introduction": "SELECT p.text, s.name, p.ayah_from, p.ayah_to FROM intro_pieces p"
                    " LEFT JOIN surahs s ON s.number = p.surah WHERE p.chapter_id = ? ORDER BY p.seq",
    "v1 bookmark": "SELECT shift FROM v1_ids WHERE v1_from <= ? ORDER BY v1_from DESC LIMIT 1",
    # for a query of two words
    "search": "SELECT id FROM hadith WHERE search_text LIKE '%' || ? || '%' AND search_text LIKE '%' || ? || '%'"
              " ORDER BY instr(search_text, ?) = 0, id",
}
WHOLE = {"reading order", "books", "search"}


@pytest.fixture(scope="module")
def db():
    if not DB.exists():
        pytest.fail(f"{DB} doesn't exist: run tools/build_db.py")
    con = sqlite3.connect(DB.resolve().as_uri() + "?mode=ro", uri=True)
    yield con
    con.close()


def read(name: str):
    return json.loads((CONTENT / name).read_text(encoding="utf-8"))


@functools.cache
def books() -> list[dict]:
    return [json.loads(f.read_text(encoding="utf-8")) for f in sorted((CONTENT / "hadith").glob("*.json"))]


@functools.cache
def hadith() -> dict[int, dict]:
    """The content's hadith by id, with their chapter's number."""
    return {h["id"]: {**h, "chapter": c["number"]} for b in books() for c in b["chapters"] for h in c["hadith"]}


@functools.cache
def commentary() -> dict[int, dict]:
    return {i: corrected(e) for i, e in kept().items()}


def text(h: dict) -> str:
    return "".join(p["text"] for p in h["matn"])


def column(db, sql: str, *args) -> list:
    return [r[0] for r in db.execute(sql, args)]


# The file

def plain_sql(sql: str) -> str:
    """SQL without its comments and with its spacing evened out, to compare."""
    sql = re.sub(r"--[^\n]*", "", sql)
    sql = re.sub(r"\s+", " ", sql)
    return re.sub(r" ?([(),;=]) ?", r"\1", sql).strip()


def objects(con) -> dict[tuple[str, str], str]:
    return {(t, n): plain_sql(sql) for t, n, sql in
            con.execute("SELECT type, name, sql FROM sqlite_master WHERE sql IS NOT NULL")}


def test_schema_is_the_plans(db):
    block = re.search(r"^## Schema \d+$.*?^```sql\n(.*?)^```", PLAN.read_text(encoding="utf-8"), re.S | re.M)
    plan = sqlite3.connect(":memory:")
    plan.executescript(block.group(1))
    assert objects(db) == objects(plan)
    assert db.execute("PRAGMA user_version").fetchone()[0] == 0   # the version is the app's, not the file's


def test_file_is_sound(db):
    assert db.execute("PRAGMA integrity_check").fetchall() == [("ok",)]
    assert db.execute("PRAGMA foreign_key_check").fetchall() == []


def test_android_can_open_it(db):
    """Nothing newer than Android 7's SQLite (3.9.2; the app's minSdk is 24): no WAL, no STRICT tables or
    generated columns, UTF-8 text."""
    header = DB.read_bytes()[:100]
    assert header[18:20] == b"\x01\x01"   # the rollback journal, not WAL
    assert db.execute("PRAGMA encoding").fetchone()[0] == "UTF-8"
    for sql in objects(db).values():
        assert not re.search(r"\bSTRICT\b|\bGENERATED\b|\bAS\s*\(", sql, re.I), sql


def test_figures_are_the_plans(db):
    got = {k: db.execute(f"SELECT count(*) FROM {k}").fetchone()[0] for k in FIGURES}
    assert got == FIGURES


def test_queries_use_an_index(db):
    for name, sql in APP.items():
        plan = [row[-1] for row in db.execute("EXPLAIN QUERY PLAN " + sql, (1,) * sql.count("?"))]
        scans = [p for p in plan if p.startswith("SCAN") and p != "SCAN CONSTANT ROW"]   # no FROM: reads no table
        if name in WHOLE:
            assert scans, f"{name} reads no table whole: is it still the app's query? {plan}"
        else:
            assert not scans, f"{name} reads a whole table: {plan}"


# Books, chapters and hadith

def test_books(db):
    want = [b["title"] for b in books() if b["title"] is not None]
    assert db.execute(APP["books"]).fetchall() == list(enumerate(want, 1))


def test_chapters(db):
    want, book = {}, 0
    for b in books():
        book += b["title"] is not None
        for c in b["chapters"]:
            want[c["number"]] = (book, c["title"])
    titles = read("titles.json")
    settled = {int(n): t for n, t in titles["chapters"].items()} | {int(n): e[1] for n, e in titles["editions"].items()
                                                                if not n.startswith("book")}
    for c in read("numbering.json")["chapters_missing"]:
        if c["number"] not in want:
            want[c["number"]] = (want[c["number"] - 1][0], settled[c["number"]])
    assert {i: (b, t) for i, b, t in db.execute("SELECT id, book_id, title FROM chapters")} == want
    # every title is the one content/titles.json settles: read on the scan, weighed under rule 8
    assert {i: t for i, (_, t) in want.items()} == settled
    # read on the scan: book 5's heading opens p. 644, after chapter 126 on p. 643
    assert want[126][0] == want[125][0] == 4 and want[127][0] == 5


def test_hadith(db):
    rows = {i: r for i, *r in db.execute("SELECT id, chapter_id, title, search_text FROM hadith")}
    assert list(rows) == list(hadith())
    for i, h in hadith().items():
        chapter, title, search = rows[i]
        assert chapter == h["chapter"], i
        assert "".join(words(title)) == "".join(words(h["title"])), i   # the title's words, from the text
        assert search == simplify(text(h)), i


def test_text(db):
    role = {"speech": "narration"}
    for i, h in hadith().items():
        want = [(role.get(p["role"], p["role"]), p["text"]) for p in h["matn"]]
        assert want and db.execute(APP["text"], (i,)).fetchall() == want, i


# The commentary

def test_meanings_and_benefits(db):
    for i, e in commentary().items():
        assert db.execute(APP["meanings"], (i,)).fetchall() == [(m["term"], m["meaning"]) for m in e["meanings"]], i
        assert column(db, APP["benefits"], i) == e["benefits"], i


def test_shared_benefits(db):
    want = {j: i for i, e in commentary().items() for j in e["shared_with"]}
    got = dict(db.execute("SELECT id, benefits_of FROM hadith WHERE benefits_of IS NOT NULL"))
    assert got == want
    for j, i in got.items():
        assert i != j and column(db, APP["benefits"], i), f"h. {j} shares the benefits of {i}, which has none"


def test_cross_refs(db):
    got = dict(db.execute("SELECT id, cross_ref FROM hadith WHERE cross_ref IS NOT NULL"))
    assert got == {i: e["see"] for i, e in commentary().items() if e["see"]}


# The narrators

def test_narrators(db):
    entries = {e["id"]: narrator_entries.corrected(e) for e in read("narrators.json")["narrators"]}
    links = read("narrator_links.json")
    for i, items in links.items():
        h, found = text(hadith()[int(i)]), []
        for x in items:
            if x["narrator"] is not None:
                at = -1
                for _ in range(x["n"]):
                    at = h.find(x["text"], at + 1)
                assert at >= 0, (i, x["text"])
                found.append((at, x["narrator"]))
        want = [(entries[n]["name"], entries[n]["biography"]) for _, n in sorted(found)]
        assert db.execute(APP["narrators"], (int(i),)).fetchall() == want, i
    linked = {x["narrator"] for items in links.values() for x in items if x["narrator"] is not None}
    assert set(column(db, "SELECT id FROM narrators")) == linked   # only the biographies a hadith links to
    assert db.execute("SELECT count(*) FROM (SELECT DISTINCT hadith_id, narrator_id FROM narrator_links)"
                      ).fetchone() == db.execute("SELECT count(*) FROM narrator_links").fetchone()


# The introductions

def test_introductions(db):
    meta = ET.fromstring(introductions._get(introductions.QURAN / "quran-data.xml", introductions.META))
    surahs = {int(s.get("index")): (s.get("name"), int(s.get("ayas"))) for s in meta.iter("sura")}
    for c, intro in read("introductions.json").items():
        want = []
        for p in intro["pieces"]:
            if "lead" in p:
                want.append((p["lead"], None, None, None))
            else:
                v = p["verse"]
                want.append((p["text"], surahs[v["surah"]][0], v["from"][0], v["to"][0]))
        assert db.execute(APP["introduction"], (int(c),)).fetchall() == want, c
    for s, first, last in db.execute("SELECT surah, ayah_from, ayah_to FROM intro_pieces WHERE surah IS NOT NULL"):
        assert 1 <= first <= last <= surahs[s][1], (s, first, last)
    quoted = {p["verse"]["surah"] for i in read("introductions.json").values() for p in i["pieces"] if "verse" in p}
    assert set(column(db, "SELECT number FROM surahs")) == quoted


# The reading order, v1's bookmarks and search

def test_reading_order(db):
    pages = db.execute(APP["reading order"]).fetchall()
    assert [h for _, h in pages if h is not None] == list(hadith())   # the book's order
    intros = [c for c, h in pages if h is None]
    assert intros == sorted(int(c) for c in read("introductions.json"))   # each once
    for k, (c, h) in enumerate(pages):
        if h is None and k + 1 < len(pages) and pages[k + 1][0] == c:
            assert pages[k + 1][1] == min(i for i, x in hadith().items() if x["chapter"] == c)
    assert {c for c, _ in pages} == set(column(db, "SELECT id FROM chapters"))   # every chapter has a page


def test_v1_bookmarks(db):
    first = {}
    for i, h in hadith().items():
        if h["old_id"] is not None:
            first.setdefault(h["old_id"], i)
    ids = set(hadith())
    for v in range(1, 1894):
        got = v + db.execute(APP["v1 bookmark"], (v,)).fetchone()[0]
        assert got in ids, v
        if v in first:
            assert got == first[v], v
    for v, i in ((454, 456), (295, 297), (710, 712), (1, 1), (1893, 1898)):
        assert v + db.execute(APP["v1 bookmark"], (v,)).fetchone()[0] == i, v


def test_simplify_cases():
    cases = json.loads((ROOT / "docs" / "simplify.json").read_text(encoding="utf-8"))["cases"]
    assert [simplify(t) for t, _ in cases] == [want for _, want in cases]


def test_search_finds_the_hadith(db):
    """Two words from a hadith's text, typed with their marks and simplified as the app simplifies a query,
    find that hadith in either order, and the hadith that hold them as typed come first."""
    for i, h in hadith().items():
        if i % 20:
            continue
        ws = simplify(text(h)).split()
        one, two = ws[len(ws) // 2], ws[-1]
        typed = f"{one} {two}"
        found = column(db, APP["search"], one, two, typed)
        assert i in found, (i, typed)
        assert sorted(found) == sorted(column(db, APP["search"], two, one, f"{two} {one}")), (i, typed)
        exact = [typed in db.execute("SELECT search_text FROM hadith WHERE id = ?", (n,)).fetchone()[0] for n in found]
        assert exact == sorted(exact, reverse=True), (i, typed)
