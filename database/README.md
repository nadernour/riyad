# The app's database

`riyad.db` is the SQLite database the app reads. Everything the app shows from the books is in it, and nothing else is. It is built from the checked content in `book_data/` by `book_data/tools/build_db.py` (see "Building it" below), so it is never edited by hand.

## What it holds now

| | |
|---|---|
| Books and chapters | 20 books (كتاب) and their 367 chapters (باب), with the titles as the book prints its headings (checked on the scan, 2026-11-17), except where the other editions of Riyad al-Salihin outvote the print (rule 8, 2026-11-28): 18 chapters' titles, book 3's and book 20's, which the print doesn't head. |
| Hadith | All 1,898, with the book's numbers, their short titles and the page where each starts. |
| Hadith text | All 1,898 checked against the printed book, twice (content step 4). |
| Speaker roles | The Prophet's words (`prophet`) checked against al-Fahl's edition of Riyad al-Salihin (2026-11-17). `narration` and `speech` aren't kept apart consistently (v1 puts the Companion's account in either), so show them alike. |
| Commentary | *Nuzhat al-Muttaqin*'s word meanings (5,227) and benefits (3,588) for all 1,898 hadith, as printed, its misprints corrected (content step 5, 2026-11-27), with each term linked to its words in the hadith's text, and the 94 cross-references with the hadith they name. 381 hadith have no word meanings and 188 no benefits, as printed. |
| Narrators | The 323 entries of the book's narrator biographies (chapter 373, p. 1297–1341), as printed, their misprints corrected (content step 6, 2026-11-29): 273 biographies, 34 cross-references from a kunya or «ابن فلان» to the biography, and the 16 compilers of the collections. Each hadith's isnad is linked to its narrators' biographies: 1,923 links in 1,893 hadith. |

Each new build replaces the file, and the `info` table says which build it is. Build every screen to work with what's there: a hadith with no word meanings or benefits shows nothing for them.

## Tables

`PRAGMA user_version` is the schema version, now 5. It rises whenever the tables change. Version 2 (2026-10-25) dropped `hadith.old_id` and the `v1_ids` table, because v1 users' saved data isn't carried over. Version 3 (2026-11-17) followed the print's books: 19, not v1's 20, and `books.title` can be NULL (no book has a NULL title now). Version 4 (2026-11-28) brought the commentary, with the tables `term_links`, `shared_benefits`, `cross_refs`, `cross_ref_targets` and `corrections`. Since 2026-11-28 there are 20 again, the schema unchanged: the print heads no book over chapters 371–372, but al-Fahl's edition, v1 and sunnah.com head them «كتاب الاستغفار», and the editions decide (rule 8). Version 5 (2026-11-29) brought the narrator biographies: `narrators` gained `section` and `see_id`, and the tables `narrator_corrections` and `narrator_links` came with them.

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
| `id` | The book's chapter number, 1–372, numbered through the whole book. The few chapters that have no numbered hadith, only verses, aren't included yet, so some numbers are missing; content step 7 adds them, with each chapter's introduction (`book_data/docs/introductions.md`). |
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

The commentary's text is the book's, with its own few marks; it isn't vocalized as the hadith text is. Its misprints are corrected in the text the tables give, which is what the app shows; `corrections` keeps the printed words.

**`meanings`**: the word meanings (لغة الحديث), in printed order.

| Column | |
|---|---|
| `hadith_id`, `seq` | The hadith, and the meaning's place in its list: 1, 2, 3, … |
| `term` | The words explained, as the commentary prints them, e.g. «الهجرة». It needn't be spelled as in the hadith's text (h. 1's «الهجرة» explains «هجرته»): `term_links` says where it is. |
| `meaning` | The explanation, ending with « .» |

**`term_links`**: where each term is in the hadith's text, for tap-a-word.

| Column | |
|---|---|
| `hadith_id`, `seq` | The meaning |
| `start`, `length` | A range of the hadith's text: its `matn_pieces` joined in order, counted in characters. The text is all in Unicode's BMP, so these are Kotlin `String` (UTF-16) indexes too: `text.substring(start, start + length)` is the word or words. A range can cross from one piece into the next. |

Every meaning has one range, with two exceptions: h. 140's «الأكلة والشربة» has two, one per word, since the words aren't side by side in the text; and 14 meanings have none, because the term explains no word of this hadith's text (a word of another narration, or of the source note). Show those in the list of meanings all the same. Where the text repeats a word, one place is linked, chosen by the commentary's order. Ranges can overlap: h. 21's «حبسه برداه والنظر في عطفيه» and «عطفيه» both take in «عطفيه», so tapping a word can find more than one meaning.

**`benefits`**: the benefits (أفاد الحديث), in printed order: `hadith_id`, `seq` and `text`, each ending with « .».

**`shared_benefits`**: where one list of benefits is printed for several hadith («أفاد الحديثان», «أفادت الأحاديث الثلاثة»), it is stored once, with the hadith it is printed after (the last of them), and each of the others has a row here: `hadith_id`, and `benefits_of`, the hadith whose benefits it shows. 106 hadith share another's. Two of them (h. 13 and h. 932) have benefits of their own too: show their own first, then the shared ones.

**`cross_refs`**: where the commentary sends the reader to the hadith's earlier place («تقدم شرح الحديث في باب الخوف رقم ١٠ / ٤٠٦ .»): `hadith_id` and `text`, the sentence as printed. 94 hadith have one; the commentary of many of them is only this sentence, or this and the benefits. The numbers «١٠ / ٤٠٦» are the hadith's place in its chapter and its number in the book. How the app shows a cross-reference is decided with the app.

**`cross_ref_targets`**: the hadith a cross-reference names, in its order: `hadith_id`, `seq` and `target_id`. Most name one; three name two. Where a digit of the print's numbers slipped, the sentence has the corrected number (the printed one is in `corrections`), and the target is the hadith it names. Where the sentence names only a chapter, or a place in this chapter, the target is the hadith there. The five whose numbers name another hadith, by more than a slip, are left out (the owner, 2026-11-28).

**`corrections`**: the misprints corrected in the commentary, for the record; the app needn't read it. `hadith_id`; `part`: `term`, `meaning` or `benefit`, with `seq` the item's place, or `cross_ref`, with `seq` NULL; `printed`, the words as printed; `correction`, what the text has instead; and `reason`, in English.

**`narrators`**: the narrator biographies (تراجم الرواة) at the end of *Nuzhat al-Muttaqin*, in printed order. Their text is the book's, like the commentary's, with its misprints corrected.

| Column | |
|---|---|
| `id` | The entry's place in the chapter, 1–323 |
| `section` | 1: the names (الأسماء), 2: the kunyas (الكنى), 3: those known as «ابن فلان», 4: the compilers of the collections (تراجم المخرجين) |
| `name` | The bold words that open the entry, e.g. «ابي بن كعب ( ابو المنذر )»: the name, with the kunya where the book prints it there |
| `biography` | The rest of the entry, ending with « .» |
| `page` | The page of the printed book where it starts |
| `see_id` | For a cross-reference, the biography it sends the reader to; NULL otherwise. The 34 cross-references (30 kunyas, «ابو هريرة», and the 4 of section 3, «ابن عمر») are entries of their own, whose `biography` is the book's pointer («اسمه « عبد الرحمن بن صخر الدوسي » انظر ترجمته في حرف ال « ع » .»). Open the `see_id` entry instead. |

The compilers (section 4) aren't in any isnad, so no hadith links to them; a list of narrators would show sections 1 and 2's biographies, or all four sections with the cross-references leading on.

**`narrator_links`**: where each hadith names a narrator who has a biography, for tap-a-narrator. `hadith_id`; `start` and `length`, a range of the hadith's text as in `term_links` (its `matn_pieces` joined, UTF-16 offsets); and `narrator_id`, the biography (never a cross-reference). The range is the name as the isnad gives it, kunya and lineage included («أَبِي عَبْدِ الرَّحْمن عَبْدِ اللَّهِ بْنِ عُمرَ بْنِ الخطَّاب»), or the pronoun of «وعنه» / «وعنها» / «وعنهما», which stands for the narrator of the hadith before. One range can have two rows: «وعنهما» names two narrators. Only the isnad is linked, not names in the hadith's own words: the book's biographies cover the isnad (content step 6, `book_data/docs/narrators.md`). 1,893 hadith have links; the other five name only men the book gives no biography.

**`narrator_corrections`**: the misprints corrected in the biographies, for the record, as `corrections` is for the commentary: `narrator_id`; `part`, `name` or `biography`; `printed`; `correction`; and `reason`, in English.

**`hadith_search`**: a full-text index (SQLite FTS5) of `hadith.search_text`. Android's own SQLite can't read it, so the app doesn't use it (see "Search"); the build drops it when the app's search is written.

## Common queries

```sql
-- a hadith, with the titles shown above it
SELECT h.id, h.title, b.title AS book, c.title AS chapter
FROM hadith h JOIN books b ON b.id = h.book_id JOIN chapters c ON c.id = h.chapter_id
WHERE h.id = ?;

-- its text
SELECT role, text FROM matn_pieces WHERE hadith_id = ? ORDER BY seq;

-- its word meanings, with where each term is in its text (several rows for a term with two ranges)
SELECT m.seq, m.term, m.meaning, l.start, l.length FROM meanings m
LEFT JOIN term_links l ON l.hadith_id = m.hadith_id AND l.seq = m.seq
WHERE m.hadith_id = ? ORDER BY m.seq, l.start;

-- its benefits: its own, then any it shares with the hadith they are printed after
SELECT text FROM (
    SELECT 0 AS shared, seq, text FROM benefits WHERE hadith_id = ?1
    UNION ALL
    SELECT 1, b.seq, b.text FROM shared_benefits s JOIN benefits b ON b.hadith_id = s.benefits_of
    WHERE s.hadith_id = ?1
) ORDER BY shared, seq;

-- its cross-reference, and the hadith it names
SELECT r.text, t.target_id FROM cross_refs r JOIN cross_ref_targets t USING (hadith_id)
WHERE r.hadith_id = ? ORDER BY t.seq;

-- the narrators its isnad names, for tap-a-narrator
SELECT l.start, l.length, n.id, n.name FROM narrator_links l JOIN narrators n ON n.id = l.narrator_id
WHERE l.hadith_id = ? ORDER BY l.start;

-- a biography; a cross-reference leads on to the one it names
SELECT n.name, n.biography, n.page FROM narrators n WHERE n.id = coalesce((SELECT see_id FROM narrators WHERE id = ?1), ?1);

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
