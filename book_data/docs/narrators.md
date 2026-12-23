# Step 6: the narrator biographies

The book ends with biographies of the narrators: chapter 373, «باب تراجم الرواة من الرجال والنساء» (PDF p. 1297–1341). Its footnote says it covers only the people in the isnad Nawawi gives, usually the Companion at the head of the hadith. They are transcribed into `content/narrators.json`, and each hadith is linked to the biographies of its isnad in `content/narrator_links.json`. Done on 2026-11-29: 15 rounds corrected the OCR draft against crops of the scan (`tools/narrators.py`), and the owner reviewed the decisions the same day. How the rounds were run is in git at commit `f327d67`.

| `section` | Heading | Pages | Its entries |
|---|---|---|---|
| 1 | «١- الأسماء» | 1297–1334 | 269 biographies, by name, under letter headings |
| 2 | «٢ - الكنى» | 1334–1337 | 34 kunyas: 30 cross-references to a biography, 4 biographies |
| 3 | «٣ - فيمن عرف بابن فلان» | 1338 | 4 cross-references («ابن عمر», «ابن مسعود», …) |
| 4 | «٤ - تراجم المخرجين» | 1339–1341 | 16 compilers of the collections, not linked to the hadith |

## What is transcribed

One entry per bold name, in printed order (323, where the OCR draft had about 300).

- **`name`**: the bold words that open the entry, without the colon; a kunya printed in bold with them, in brackets, is part of it («ابي بن كعب ( ابو المنذر )»).
- **`biography`**: everything after the colon up to the next name, its lines joined.
- **Left out:** the headings, letter headings («( ب )»), footnotes and their markers, page numbers, and the dots between entries.
- **Cross-references** (most of sections 2 and 3: «ابو هريرة : اسمه « عبد الرحمن بن صخر الدوسي » انظر ترجمته …») are entries like any other; `see` gives the biography they send the reader to.

**Text conventions** are step 5's ([transcription.md](transcription.md), "Text conventions"), and: the salutation is written as printed (these pages print «صلى الله عليه وسلم» in full); brackets are written as printed, « » or ( ), even where one kind opens and the other closes, with a note.

## Misprints

As in step 5 ([transcription.md](transcription.md), "Misprints"): the same test and the same rule for names (corrected only from a named source, never from memory), with the «هما» ligature and the toothless «سـ» read by the sense. `part` is `name` or `biography`. Numbers (years, how many hadith a narrator has) are kept as printed: a wrong number still makes sense, so it fails the test.

- **83 corrections** in 67 entries, 11 of them to bold names (97 in 79 before the third reading). 18 names the rounds kept for want of a source were corrected afterwards from the collections, Nawawi's isnad, the book's other pages or a classical biography, each named in its reason.
- Two are more than a slip: al-Barqani's bold line heads Ahmad ibn Hanbal's biography (#309), so the name is «احمد بن محمد بن حنبل»; another entry's words stand in place of Ma'qil ibn Yasar's own (#243), and are left out, as is the line printed twice in Shaqiq ibn Salama's entry (#104).
- **Kept as printed:** numbers that look wrong (Aisha «بنت سبع سنين», al-Daraqutni's «٨٣٥») and names a fix would take more than a slip to mend («صلة بن ايثم»).
- **A correction supplies a word the print drops** from the name as well as the slipped letter, where the reason's source gives the whole name (the owner, 2026-11-29): #17 «بن أبي ذباب», #197 «عبد الرحمن بن ملجم».

## The third reading

Every biography was read against the scan again (2026-12-23; [transcription.md](transcription.md), "The third reading").

- **The hamza.** This part of the book sets it as a small blob on the alif, which the rounds often took for a bare alif. Every alif that opens a word was measured, and the unclear ones looked at enlarged: 430 words in 226 entries got the hamza the book prints («اسلم» → «أسلم»). The rest are bare in print and stay so («الاسلام», «ابن»).
- **Worn type.** 21 recorded misprints were letters only partly printed («ومت» for «ومات»): the right word is in the text, and the correction is dropped.
- **New corrections:** «الصححين» (#18), «كنانه» (#36), «روّى» (#53), «خبير» (#158), «تابت» (#161), «خازم» (#212, the name), «انطره» (#301).

## The entry

| Field | Content |
|---|---|
| `id` | Its place in the chapter, from 1, in printed order |
| `section` | 1–4, as above |
| `name`, `biography` | As printed |
| `pages` | The first and last PDF page it is printed on (one if it fits on a page) |
| `see` | Cross-references only: the `id` of the biography it sends the reader to (32 matched by the name after «اسمه», 2 by hand: #125, #87) |
| `corrections`, `notes` | Misprints, as above; English notes |

## Linking the hadith to the biographies

`tools/narrator_links.py propose` links each hadith to the biographies of the narrators its isnad names. The app shows them in a section at the end of the hadith's page, in the order its text names them (the owner's decision, 2026-12-16, in place of a tap on the name). `content/narrator_links.json` has, by hadith: the biography's `narrator` id, the linked words as the `text` writes them, `n` (which occurrence of them, from 1), `how` the link was settled, and its `sources` or `note`.

- **The isnad** is the names at the head of the hadith: «عن X [رضي الله عنه]», and any «عن Y» or «وY» after it. Names in the hadith's own words aren't linked, nor relatives named only as such («عن أبيه عن جده»).
- **A name matches an entry** where the entry's name is found in it word by word from its first word until either ends («جابر» matches «جابر بن سمرة» and «جابر بن عبد الله»). A kunya alone weighs less, since many share one. A cross-reference stands for its biography.
- **One entry fits** (`name`): linked. **«ابن عباس»** (`alias`), which the book gives no cross-reference, is «عبد الله بن عباس», as Nawawi names him at h. 11.
- **Several fit**, settled in this order: **a Companion** (`companion`): «رضي الله عنه» rules out the entries the book calls a Tabi'i; **the collections** (`collections`): the matching collection hadith name one of them in their isnad; **the student** (`student`): the narrator before the bare name narrates from one of them by full name in the collections, alone or ten times as often as any other.
- **«وعنه», «وعنها», «وعنهما»** (`pronoun`) take the narrator of the hadith before.
- **The rest by hand** (`hand`, with a note); `propose` keeps them. Most follow Nawawi's usage: he names the rarer of two namesakes in full each time, so the bare name is the other man.

**The result:** 1,923 links to a biography, in 1,893 of the 1,898 hadith: 1,508 `name`, 231 `pronoun`, 63 `alias`, 59 `collections`, 27 `student`, 20 `companion`, 22 `hand`. 258 biographies are linked. Seven hand links are `null`: the book has no biography of the narrator in h. 14, 716, 1132, 1799 and 1871 (the five hadith with no link), and h. 1667 and 1671 name an unnamed woman beside narrators who are linked.

## Review

`tools/narrator_review.py` gathered the owner's review page, sorted by how likely each item is to need the owner: the corrections to the bold names, the hand links, the misplaced lines, the names corrected from a source, then the readings kept as printed and the other misprints. The owner agreed with all 61 items of the first four groups and left the rest as they are (2026-11-29, https://claude.ai/artifact/Wv471AttVQ2Sszzpxu4wZ8).
