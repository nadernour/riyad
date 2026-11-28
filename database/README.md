# The app's database

`riyad.db` is the SQLite database the app reads. Everything the app shows from the books is in it, and nothing else is. It is built from the checked content in `book_data/` by `book_data/tools/build_db.py` (see "Building it" below), so it is never edited by hand.

## What it holds now

| | |
|---|---|
| Books and chapters | 20 books (كتاب) and their 367 chapters (باب), with the titles as the book prints its headings (checked on the scan, 2026-11-17), except where the other editions of Riyad al-Salihin outvote the print (rule 8, 2026-11-28): 18 chapters' titles, book 3's and book 20's, which the print doesn't head. |
| Hadith | All 1,898, with the book's numbers, their short titles and the page where each starts. |
| Hadith text | All 1,898 checked against the printed book, twice (content step 4). |
| Speaker roles | The Prophet's words (`prophet`) checked against al-Fahl's edition of Riyad al-Salihin (2026-11-17). `narration` and `speech` aren't kept apart consistently (v1 puts the Companion's account in either), so show them alike. |
| Word meanings, benefits, narrators | Empty tables, filled when content steps 5 and 6 transcribe them. |

Each new build replaces the file, and the `info` table says which build it is. Build every screen to work with what's there: a hadith with no word meanings or benefits yet shows nothing for them.

## Tables

`PRAGMA user_version` is the schema version, now 3. It rises whenever the tables change. Version 2 (2026-10-25) dropped `hadith.old_id` and the `v1_ids` table, because v1 users' saved data isn't carried over. Version 3 (2026-11-17) followed the print's books: 19, not v1's 20, and `books.title` can be NULL (no book has a NULL title now). Since 2026-11-28 there are 20 again, the schema unchanged: the print heads no book over chapters 371–372, but al-Fahl's edition, v1 and sunnah.com head them «كتاب الاستغفار», and the editions decide (rule 8).

**`info`**: `key` and `value` (text):

| key | value |
|---|---|
| `schema` | The schema version, as in `user_version` |
| `content` | A short hash of the content it was built from: it changes whenever the content does |
| `hadith` | The number of hadith, 1898 |
| `matn_checked` | How many hadith texts have been checked against the printed book |

**`books`**

| Column | |
|---|---|
| `id` | 1–20, in the book's order |
| `title` | The book's title as printed, e.g. «كتاب الأدب», or the editions' where they outvote the print (book 3's «كتاب أدب الطعام», book 20's «كتاب الاستغفار»). Book 1 is «المقدمات»: the book prints no كتاب heading over its first 83 chapters (الإخلاص, التوبة, …), so it has sunnah.com's name for them (the owner's choice, 2026-11-17). Never NULL now, though the column allows it. |

**`chapters`**

| Column | |
|---|---|
| `id` | The book's chapter number, 1–372, numbered through the whole book. The few chapters that have no numbered hadith, only verses, aren't included, so some numbers are missing. |
| `book_id` | Its book |
| `title` | The chapter's heading as printed, without its number and without marks, e.g. «باب التوبة» or «باب المبادرة إلى الخيرات وحث من توجه لخير على الإقبال عليه بالجد من غير تردد». Some are long (the longest has 44 words), so a screen that lists them should let them wrap. |

**`hadith`**

| Column | |
|---|---|
| `id` | The hadith number printed in the book, 1–1898, with no gaps. It never changes, so bookmarks can store it. |
| `book_id`, `chapter_id` | Its book and chapter |
| `title` | The short title shown above it: a phrase of the hadith, taken from its text with the text's marks, e.g. «إنَّما الأَعمالُ بالنِّيَّات». Every title is a phrase of its hadith (content step 4, 2026-11-17). |
| `page` | The page of the printed book where it starts |
| `search_text` | The text, simplified for search (see "Search") |

**`matn_pieces`**: the hadith text, as pieces in reading order, each with its speaker.

| Column | |
|---|---|
| `hadith_id`, `seq` | The hadith, and the piece's place in it: 1, 2, 3, … |
| `role` | `prophet`: the Prophet's words, which the app sets apart. `narration`: Nawawi's frame (the chain's lead-in, the source line, his explanations) and, in places, the Companion's account. `speech`: the Companion's account and other people's words. `gloss`: a word Nawawi explains after the hadith. `narration` and `speech` aren't kept apart consistently, so the app should show them alike. |
| `text` | The piece's text. Joined in order, the pieces make the whole text, with its spaces and punctuation; a `\n` starts a new line. |

**`meanings`**: the word meanings (لغة الحديث), in printed order: `hadith_id`, `seq`, `term` and `meaning`. Empty for now.

**`benefits`**: the benefits (أفاد الحديث), in printed order: `hadith_id`, `seq` and `text`. Empty for now.

**`narrators`**: the narrator biographies: `id`, `name`, `biography` and `page`. Empty for now.

How a term is linked to its words in the text (tap a word) and a narrator to their name (tap a narrator) comes with content steps 5 and 6. They will most likely be ranges of the text, so a renderer that can style any range of a hadith's text, not just whole pieces, will take them without a rewrite.

**`hadith_search`**: a full-text index (SQLite FTS5) of `hadith.search_text`. Android's own SQLite can't read it, so the app doesn't use it (see "Search"); the build drops it when the app's search is written.

## Common queries

```sql
-- a hadith, with the titles shown above it
SELECT h.id, h.title, b.title AS book, c.title AS chapter
FROM hadith h JOIN books b ON b.id = h.book_id JOIN chapters c ON c.id = h.chapter_id
WHERE h.id = ?;

-- its text
SELECT role, text FROM matn_pieces WHERE hadith_id = ? ORDER BY seq;

-- browsing: a book's chapters, each with its first hadith
SELECT c.id, c.title, min(h.id) AS first FROM chapters c JOIN hadith h ON h.chapter_id = c.id
WHERE c.book_id = ? GROUP BY c.id ORDER BY c.id;
```

The next and previous hadith are `id + 1` and `id - 1`.

## Search

Search finds any part of a word in the hadith text, ignoring the tashkeel and the forms of alif, ta marbuta and alif maqsura, or opens a hadith by its number:

1. A query of digits only opens the hadith with that number.
2. Otherwise, simplify the query (below). If it has 3 letters or more, find it anywhere in a text, even inside a word:

   ```sql
   SELECT id FROM hadith WHERE search_text LIKE '%' || ? || '%' ORDER BY id LIMIT 100;
   ```

   Over 1,898 texts this is fast enough. The database's FTS5 index, `hadith_search`, can't be used: Android's own SQLite isn't built with FTS5 (Room supports only FTS3 and FTS4), and FTS4 has no tokenizer that finds a part of a word. The app mustn't query `hadith_search`; the build drops it when the app's search is written.

The query must be simplified exactly as the build script simplifies the text (`simplify` in `book_data/tools/arabic.py`). [`simplify.json`](simplify.json) has the test cases, each an input and the output expected: run them in the app's tests. In Kotlin:

```kotlin
// The same steps as simplify() in book_data/tools/arabic.py; database/simplify.json has the test cases.
private val TASHKEEL = Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]") // tashkeel and tatweel
private val ALIF = Regex("[أإآٱ]")
private val NOT_A_LETTER = Regex("[^\u0621-\u064A]+")

fun simplify(text: String): String =
    text.replace("ﷺ", " صلى الله عليه وسلم ") // the salutation ﷺ, written out
        .replace(TASHKEEL, "")
        .replace(ALIF, "ا")
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace(NOT_A_LETTER, " ") // anything else but letters: one space
        .trim()
```

`search_text` has fewer characters than the text, so a match's position in it isn't its position in the text. To show where a match is, simplify the text word by word.

## Using it in the app

- **Bundle it as an asset** (`src/main/assets/`), and copy it into the app's storage on first launch: Room's `createFromAsset("riyad.db")` does this, or copy the file yourself and open it read-only with `SQLiteDatabase`.
- **Keep the user's data out of it.** Bookmarks, the last hadith read and the settings go in their own storage. Then a new version of the app can simply replace the database: copy it again when the `content` key in `info` differs from the copy's.
- **Fonts.** The text writes the salutation as the ligature ﷺ (U+FDFA), so check that the hadith font draws it. The text is fully vocalized: leave room for the marks above and below each line (a tight line height clips them).

## Building it

The owner builds it, from `book_data/` on the owner's machine:

```sh
.venv/bin/python tools/build_db.py
```

It is made anew each time, and the same content makes the same file. It is committed so that the app can be built without the content tools. Each commit of it adds its whole size to the repository, so it is built again when the app should get the latest content, not after every change.
