# The app's database

`riyad.db` holds everything the app shows. `book_data/tools/build_db.py` builds it from `book_data/content/` into `book_data/output/riyad.db` (run from `book_data/`: `.venv/bin/python tools/build_db.py`); it is never edited by hand. `book_data/tests/test_db.py` tests the finished file (from `book_data/`: `.venv/bin/python -m pytest tests`); run it after each build. `output/` is not in git: each app keeps its own copy, committed, and copies the new file in when it needs the latest content (the Android app: [android/README.md](../../android/README.md)).

## Schema 6

Decided with the owner table by table against v1's database (2026-12-16), and built (2026-12-17): 5.1 MB.

```sql
CREATE TABLE books (
    id    INTEGER PRIMARY KEY,                 -- 1–20
    title TEXT NOT NULL
);

CREATE TABLE chapters (                        -- v1's doors; all 372, the 5 with no hadith too (9, 70, 126, 202, 265)
    id      INTEGER PRIMARY KEY,               -- the book's chapter number
    book_id INTEGER NOT NULL REFERENCES books (id),
    title   TEXT NOT NULL
);
CREATE INDEX chapters_book ON chapters (book_id);

CREATE TABLE hadith (                          -- v1's hadiths
    id          INTEGER PRIMARY KEY,           -- the book's number, 1–1,898
    chapter_id  INTEGER NOT NULL REFERENCES chapters (id),
    title       TEXT NOT NULL,                 -- the short title above it
    search_text TEXT NOT NULL,                 -- the text simplified for search (v1's hadith_normal)
    benefits_of INTEGER REFERENCES hadith (id),  -- shares that hadith's benefits list (106 hadith); its own, if any, first
    cross_ref   TEXT                           -- "explained at hadith N", shown as plain text (97 hadith)
);
CREATE INDEX hadith_chapter ON hadith (chapter_id);
CREATE INDEX hadith_benefits_of ON hadith (benefits_of) WHERE benefits_of IS NOT NULL;  -- the 106 that share: is a list shared?

CREATE TABLE matn_pieces (                     -- the hadith text, in pieces; v1 used tags in one text
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    role      TEXT NOT NULL CHECK (role IN ('narration', 'prophet', 'gloss')),
    text      TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE meanings (                        -- word meanings (لغة الحديث)
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    term      TEXT NOT NULL,
    meaning   TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE benefits (                        -- benefits (أفاد الحديث)
    hadith_id INTEGER NOT NULL REFERENCES hadith (id),
    seq       INTEGER NOT NULL,
    text      TEXT NOT NULL,
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE narrators (                       -- only the 258 biographies a hadith links to
    id        INTEGER PRIMARY KEY,
    name      TEXT NOT NULL,
    biography TEXT NOT NULL
);

CREATE TABLE narrator_links (                  -- shown in a section at the end of the hadith's page
    hadith_id   INTEGER NOT NULL REFERENCES hadith (id),
    seq         INTEGER NOT NULL,              -- the order they appear in the hadith
    narrator_id INTEGER NOT NULL REFERENCES narrators (id),
    PRIMARY KEY (hadith_id, seq)
) WITHOUT ROWID;

CREATE TABLE intro_pieces (                    -- chapter introductions: Nawawi's words, or a verse
    chapter_id INTEGER NOT NULL REFERENCES chapters (id),
    seq        INTEGER NOT NULL,
    text       TEXT NOT NULL,                  -- a verse's words come from Tanzil's text
    surah      INTEGER REFERENCES surahs (number),
    ayah_from  INTEGER,
    ayah_to    INTEGER,
    PRIMARY KEY (chapter_id, seq),
    CHECK ((surah IS NULL) = (ayah_from IS NULL) AND (surah IS NULL) = (ayah_to IS NULL))
) WITHOUT ROWID;

CREATE TABLE surahs (                          -- only the 84 surahs the introductions quote
    number INTEGER PRIMARY KEY,
    name   TEXT NOT NULL
);

CREATE TABLE v1_ids (                          -- v1 hadith id -> book number, as 8 ranges, from old_id
    v1_from INTEGER PRIMARY KEY,               -- a range runs to the next v1_from
    shift   INTEGER NOT NULL                   -- book number = v1 id + shift
);

CREATE VIEW pages AS                           -- the reading order: each chapter's introduction, then its hadith
    SELECT id AS chapter_id, NULL AS hadith_id FROM chapters c
        WHERE EXISTS (SELECT 1 FROM intro_pieces i WHERE i.chapter_id = c.id)
    UNION ALL
    SELECT chapter_id, id FROM hadith;
```

No `PRAGMA user_version`: the version that tells the app to copy the database again is a number in the app's code, raised by hand, as in v1.

**What the build does and checks:** every hadith, chapter and verse it writes is in the content; a chapter with no hadith goes in the book of the chapter before it, as the print sets them (book 5's heading opens p. 644, after chapter 126), with its title from `content/titles.json`; every verse's surah and ayahs are in the Qur'an (Tanzil's metadata, which also gives the surahs' names); every v1 id from 1 to 1,893 maps to a hadith (a merged v1 entry opens its first hadith; v1 454 opens 456); `speech` in the content's roles becomes `narration`; a hadith links to a narrator once; `pages` lists every chapter, and the hadith in the book's order.

**What the tests check** (`book_data/tests/test_db.py`), on the file itself: its schema is the SQL above; SQLite finds it sound, with no reference to a missing row; Android 7's SQLite can open it; the figures above; every chapter title is the one `content/titles.json` settles; every query below but the reading order, the book list and search finds its rows through an index (`EXPLAIN QUERY PLAN`); every row against `content/` (the text and its roles, the commentary as corrected, the narrators in order, the introductions); the reading order; every v1 id; search, with `simplify.json`'s cases.

## How the app uses it

- **Reading order:** at launch, `SELECT chapter_id, hadith_id FROM pages ORDER BY chapter_id, hadith_id` (the introduction, with no hadith, sorts first); next and previous are neighbours in that list. Bookmarks never store a position in it: a rebuild can shift it.
- **A hadith's page:** its row, its chapter and book; `matn_pieces` in `seq` order (`prophet` set apart, `gloss` as Nawawi's note); `meanings`; `benefits` (its own, then those of `benefits_of`, under a note that they are shared with other hadith: the owner, 2026-12-17); the same note on the page of a hadith whose own list others share, found by `SELECT EXISTS (SELECT 1 FROM hadith WHERE benefits_of = ?)`; `cross_ref`; the narrators of `narrator_links`, at the end.
- **An introduction's page:** `intro_pieces` in `seq` order, each verse followed by its surah's name and ayahs.
- **Bookmarks and the last page read** are kept in the app's own settings, never here: a hadith's number, or `c` and a chapter number for an introduction.
- **v1's bookmarks**, on the first launch after the update: `SELECT shift FROM v1_ids WHERE v1_from <= ? ORDER BY v1_from DESC LIMIT 1`.
- **Fonts:** the text writes the salutation as ﷺ (U+FDFA), and is fully vocalized: leave line height for the marks.

## Search

Hadith text only. A query of digits opens that hadith. Otherwise simplify the query exactly as the build simplifies `search_text` (`simplify` in `book_data/tools/arabic.py`; [`simplify.json`](simplify.json) has test cases for the app's tests) and, if it has 3 letters or more, find the hadith that hold every one of its words, in any order; those that hold it as typed come first. For a query of two words (`:query` is the whole of it):

```sql
SELECT id FROM hadith
WHERE search_text LIKE '%' || :word1 || '%' AND search_text LIKE '%' || :word2 || '%'
ORDER BY instr(search_text, :query) = 0, id;
```

```kotlin
private val TASHKEEL = Regex("[ؐ-ًؚ-ٰٟۖ-ۭـ]") // tashkeel and tatweel
private val ALIF = Regex("[أإآٱ]")
private val NOT_A_LETTER = Regex("[^ء-ي]+")

fun simplify(text: String): String =
    text.replace("ﷺ", " صلى الله عليه وسلم ")
        .replace(TASHKEEL, "")
        .replace(ALIF, "ا")
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace(NOT_A_LETTER, " ")
        .trim()
```
