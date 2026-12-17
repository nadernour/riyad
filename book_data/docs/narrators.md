# Content step 6: the narrator biographies

**Done on 2026-11-29** ("Results", below). The owner reviewed its decisions on 2026-11-29 (https://claude.ai/artifact/Wv471AttVQ2Sszzpxu4wZ8; "Review", below).

The book ends with biographies of the narrators: chapter 373, «باب تراجم الرواة من الرجال والنساء» (PDF p. 1297–1341, after the last hadith and before the indexes). Its footnote says it covers only the people in the isnad Nawawi gives (usually the Companion at the head of the hadith), while people named in a hadith's text are explained in its commentary. It has four sections, each under its heading:

| `section` | Heading | Pages | What its entries are |
|---|---|---|---|
| 1 | «١- الأسماء» | 1297–1334 | the biographies, by name, under letter headings |
| 2 | «٢ - الكنى» | 1334–1337 | the kunyas («أبو هريرة»): most send the reader to the biography under the name, a few are biographies |
| 3 | «٣ - فيمن عرف بابن فلان» | 1338 | those known as «ابن فلان» («ابن عمر»): each sends the reader to the biography |
| 4 | «٤ - تراجم المخرجين» | 1339–1341 | the compilers of the collections (al-Bukhari, Muslim, …) |

The OCR text (aljam3) has about 300 entries. As in step 5, it is the draft, and each round corrects it against crops of the scan. A round is one fresh Claude Code session, started by `tools/long_run.sh` with `NARRATORS=1`. It transcribes 3 pages, then stops. It works only from the files: this doc is all it needs to read.

## A round

1. **Run** `.venv/bin/python tools/narrators.py next`. It writes the drafts of the entries that start on the round's pages to `content/narrators-inbox.json`, and prints the paths of the crops: each page's text in three or four crops, then the top of the next page. If the inbox already holds pages (a round that was cut off), it gives you those again: finish them.
2. **Read** `content/narrators-inbox.json` and every crop it lists.
3. **Correct each entry** against the crops, word by word and line by line, with Edit. Every word must be the one printed. The draft is the OCR text, split by a tool, and on these pages it is rough, so expect:
   - **dotted letters** read wrong: ث/ن/ت/ب/ي, ف/ق, ج/ح/خ, د/ذ, ر/ز, ص/ض, ط/ظ, ع/غ («النابعي» for «التابعي»);
   - **hamza seats**: the print writes many names with a bare alif («اسامة», «ابو المنذر») and some with «أ» or «إ»; the OCR adds or drops the hamza. Write what is printed, and zoom where you can't tell;
   - **fragments**: words of a line printed apart, as lines of their own («انه», «حج», «بن»), or at the end of another entry; and **lines out of order**. Put each word where the scan has it;
   - **words** dropped, run together or split, and letters dropped;
   - **the split**: two entries run into one where the OCR lost the line break («… روى عنه ابنه أبو المليح فقط اسلم مولى رسول الله …»), a name cut short or taken into the biography of the entry before («حميد بن عبد الرح»), and words of the next page's top in the last entry. Split, join and add entries until there is one per bold name on the scan, in printed order.
   Zoom on any word you can't read for certain on the crop, the page's doubtful spots in one command: `.venv/bin/python tools/zoom.py PAGE --crop TOP BOTTOM [LEFT RIGHT] --crop …` (fractions of the page; a crop's position on the page is printed with it, e.g. `p. 1298, 0.38–0.68`). Then read all the zooms in one step.
4. **Run** `.venv/bin/python tools/narrators.py done`. It checks the inbox. If it lists problems, fix them and run it again. Then it lists any run of the OCR text's words that the entries don't have: find each on the crops. A footnote, a page number, a heading, or a fragment the OCR read twice is left out; anything of an entry must be in it. When every one is checked, run `.venv/bin/python tools/narrators.py done --checked`, which files the entries in `content/narrators.json`.
5. **Stop.** Don't start more pages.

**What a round may do.** Read any file, edit `content/narrators-inbox.json`, and run the project's tools as plain commands from `book_data/`, e.g. `.venv/bin/python tools/zoom.py 1298 --crop 0.30 0.36`. No `cd`, pipes, `python -c` or other shell commands: they are refused, because nobody is there to approve them. Never commit, and never change `docs/` or `tools/`. If a rule or a tool seems wrong, say so in the entry's `notes` and carry on with the rules as they are.

## What is transcribed

Every entry that starts on the round's pages, in printed order: the text above the first bold name on the round's first page is the end of the entry before, which the round before filed. An entry that runs onto the next page takes its end from the top of that page (the last crop), up to the next bold name.

- **`name`**: the words printed in bold at the start of the entry, without the colon after them. A kunya or nickname printed in bold with them, in brackets, is part of the name, as printed: «ابي بن كعب ( ابو المنذر )». Where the bold words aren't followed by a colon, the name is the bold words all the same, and the biography starts after them.
- **`biography`**: everything after the name's colon, up to the next entry's name: its lines joined into one text. A kunya in brackets printed after the colon («بن جابر ( أبو عمرو )») is in the biography.
- **`section`**: the number of the section heading it is under (the table above).
- **`pages`**: the first and last PDF page it is printed on, or the one page.
- **Left out**: the chapter's heading, the section headings, the letter headings («( ب )»), footnotes and their markers («(١)»), page numbers, and the bullets or dots between entries.
- **Cross-references** (most entries of sections 2 and 3: «ابو هريرة : اسمه « عبد الرحمن بن صخر الدوسي » انظر ترجمته في حرف ال « ع » .»; the print's tatweel after «ال» is left out, as every kashida is) are entries like any other: the kunya is the name and the rest the biography, as printed. The rounds don't link them: the linking pass does, after the transcription (below).

## Text conventions

As in step 5 ([transcription.md](transcription.md), "Text conventions"): letters, hamza seats and final «ى» / «ي» and «ة» / «ه» exactly as printed; only the marks the book prints; no kashida; the book's punctuation with a space on each side, and brackets ( ) and « » with a space inside; Arabic-Indic digits; «هـ» after a year; printed lines joined; «ما», «لا» and «يا» written apart from the next word. The biography ends with « .», the book's full stop. And:

- **The salutation is written as printed.** These pages print «صلى الله عليه وسلم» and «عليه الصلاة والسلام» in full: write them in full. Write ﷺ only where the book prints the glyph.
- **Brackets as printed.** The print uses both « » and ( ) around names and titles, and sometimes opens with one and closes with the other («اسمه ( عويمر بن عامر »»): write what is printed, and say so in `notes` where they don't pair.

`done` refuses characters the book doesn't print (Latin letters, ASCII digits, the bullet «•», Persian look-alike letters and digits), doubled spaces and spaces at either end.

## Misprints

As in step 5 ([transcription.md](transcription.md), "Misprints"): a misprint is never fixed silently, the text keeps the printed words, and a correction goes in `corrections` next to them, which the app shows instead.

```json
"corrections": [{"part": "name", "printed": "صلى عليه وسلم", "correction": "صلى الله عليه وسلم", "reason": "a word dropped: the salutation is «صلى الله عليه وسلم»"}]
```

`part` is `name` or `biography`; `printed` must occur exactly once in it (take in a neighbouring word if needed).

- **The test** is step 5's: correct a word only when (a) the printed words make no sense where they stand, (b) the fix is the size of a typesetting slip (a dot, a letter, two letters swapped, a word dropped or doubled), and (c) only one fix fits. The salutation with «الله» dropped («صلى عليه وسلم», p. 1297) passes it.
- **Names** are corrected only from a source named in the reason: the hadith's own text, the book's other pages (the same person's name in another entry, a cross-reference, or the commentary), a collection in `.cache/hadith-api/`, or a classical work found online. Never from memory. With no source to name, keep the print, with a note.
- **Numbers** (years, how many hadith a narrator has) are kept as printed: a wrong number still makes sense, so it fails (a). Where a digit can't be read, or the print has none («سنة ه»), write what is printed and say so in `notes`.
- **The «هما» ligature and the toothless «سـ»** are read by the sense, not recorded as misprints ([transcription.md](transcription.md), "Misprints").

## The entry

`content/narrators.json` holds the chapter's heading, its sections' headings, how far the transcription has got (`transcribed_to_page`), and the entries in printed order. `content/narrators-inbox.json` holds the round's pages and their entries, without ids: `done` numbers them.

```json
{
 "id": 2,
 "section": 1,
 "name": "ابي بن كعب ( ابو المنذر )",
 "biography": "بن قيس بن عبيد ، من بني النجار من الخزرج ، كان قبل الاسلام يكتب ويقرا ، … وله في كتب الحديث ١٦٤ حديثا .",
 "pages": [1297],
 "corrections": [],
 "notes": []
}
```

| Field | Content |
|---|---|
| `id` | Its place in the chapter, from 1, in printed order |
| `section` | 1 (names), 2 (kunyas), 3 (known as «ابن فلان») or 4 (the compilers) |
| `name` | The bold words that open it, as printed |
| `biography` | The rest of the entry, as printed |
| `pages` | The first and last PDF page it is printed on (one if it fits on a page) |
| `see` | Cross-references only (sections 2 and 3): the `id` of the biography it sends the reader to, set after the transcription |
| `corrections` | Misprints, as above |
| `notes` | English notes: anything unusual, words zoomed on and what they showed |

## Linking the hadith to the biographies

After the transcription, `tools/narrator_links.py propose` links each hadith to the biographies of the narrators its isnad names, and writes `content/narrator_links.json`. The app shows the linked biographies in a section at the end of the hadith's page, in the order its text names them (`narrator_links`, [../../database/README.md](../../database/README.md); the owner's decision, 2026-12-16, in place of a tap on the name).

- **The isnad** is the names at the head of the hadith: «عن X [رضي الله عنه]», then any «عن Y» or «وY» after it («عن أبي سعيد وأبي هريرة»). Names in the hadith's own words aren't linked: the book's biographies cover the isnad only (its footnote on p. 1297). Relatives named only as such («عن أبيه عن جده») aren't names, and aren't linked.
- **A name** matches an entry where the entry's name is found in it word by word from its first word, until either ends: «جابر» matches «جابر بن سمرة» and «جابر بن عبد الله»; a genealogy that goes on differently doesn't match («كعب بن مالك» isn't «كعب بن عياض»). The kunya in brackets matches too, but alone it weighs less than a name, since many share one («أبو عبد الله»). A cross-reference (a kunya entry, «ابن عمر») stands for the biography it sends the reader to. The compilers (section 4) aren't in the isnad.
- **One entry fits** (`how: name`): linked.
- **«ابن عباس»** (`how: alias`) is the one name of the isnad that the book gives no cross-reference for: its section 3 has «ابن عمر» and «ابن مسعود», not «ابن عباس». Nawawi names him in full at his first hadith («أبي العباس عبد الله بن عباس بن عبد المطلب», h. 11), and «ابن عباس» after it is that man, so it is linked to «عبد الله بن عباس». `sources` says where Nawawi names him.
- **Several fit** (a bare «جابر», «علي», «معاذ»). Three checks settle it where they can, in this order:
  - **A Companion** (`how: companion`): «رضي الله عنه» after the name marks a Companion (Nawawi writes «رحمه الله» after a Tabi'i: «أبي إدريس الخولاني رحمه الله»). So it rules out the entries whose biography calls their man a Tabi'i («تابعي», «من كبار التابعين»). The bare «علي» isn't «علي بن ربيعة».
  - **The collections** (`how: collections`): the collection hadith that share the most runs of four words with this one (hadith-api's six books and the Muwatta) give the whole isnad. Where it names one of the entries only («جابر بن عبد الله»), that one is linked, and `sources` lists the hadith that name him.
  - **The student** (`how: student`): where the collections write the name bare too («عن عطاء عن جابر»), the narrator before it is his student, and the collections' other hadith show whom that student narrates from by full name («عطاء عن جابر بن عبد الله»). Where they name one entry only, or one at least ten times as often as any other, it is linked. `sources` lists the matching hadith, then those that name him in full.
- **«وعنه», «وعنها», «وعنهما»** (`how: pronoun`) take the narrator of the hadith before: the man for «عنه», the woman for «عنها», both for «عنهما». The pronoun itself is the link.
- **The rest are decided by hand** (`how: hand`, with a `note` saying why), and `propose` keeps them when it runs again. A hand link with `narrator: null` records a name the book gives no biography.

```json
"78": [{"narrator": 40, "text": "جابرٍ", "n": 1, "how": "collections", "sources": ["bukhari 1234", "muslim 567"]}]
```

`text` is the linked words as the hadith's text writes them, and `n` which occurrence of them in the text it is (from 1).

## Results

The 45 pages took 15 rounds of 3 pages on 2026-11-28 and 29, at medium effort, about 4 minutes a round. The OCR draft's entries were split and joined until there was one per bold name: 323 entries, against the draft's 300 or so.

| Section | Entries | |
|---|---|---|
| 1, the names | 269 | biographies |
| 2, the kunyas | 34 | 30 cross-references, 4 biographies («ابو ابراهيم الاشهلي», «ابو بكر بن ابي موسى الاشعري», «ام شريك», «ام عمارة الانصارية») |
| 3, «ابن فلان» | 4 | cross-references: «ابن شماسة», «ابن الحنظلية», «ابن عمر», «ابن مسعود» |
| 4, the compilers | 16 | biographies, not linked to the hadith |

- **Misprints: 97 corrections** in 79 entries, 9 of them to the bold names. After the run, Claude corrected 18 names that the rounds had kept as printed for want of a source a round can reach. The rounds work only from the repo; Claude found each name in the collections, in Nawawi's isnad, in the book's other pages, or in a classical biography found online, and named it in the reason. Two corrections are more than a slip, and both are in the review's first group: al-Barqani's bold line heads Ahmad ibn Hanbal's biography (#309), so the app shows «احمد بن محمد بن حنبل»; and another entry's words stand in place of Ma'qil ibn Yasar's own (#243), so the app leaves them out, as it leaves out the line printed twice in Shaqiq ibn Salama's entry (#104).
- **Kept as printed**: numbers that look wrong (Aisha «بنت سبع سنين», al-Daraqutni's death «٨٣٥»), and names a fix would take more than a slip to mend («صلة بن ايثم»). The review lists them, folded.
- **Where the print and `done` disagree**: a few entries have no full stop in the print, and the rounds added the book's « .», saying so in `notes`. al-Bukhari's «٦٠٠٬٠٠٠» is written without the Arabic thousands separator, which `done` refuses. Ibn Majah's «الرىٔ» is written «الرىء», since `done` refuses the small hamza.
- **Cross-references**: `see` set for all 34. `see_target` matched 32 by the name after «اسمه»; two were set by hand, with a note: «عائذ بن عبد الله» is section 1's «عائذ بن عبيد الله» (#125), and «سعيد بن ابي سعيد كيسان المقبري» is «سعيد المقبري» (#87).
- **Links: 1,930** (`content/narrator_links.json`), 1,923 of them to a biography, in 1,893 of the 1,898 hadith. By `how`: 1,508 `name`, 231 `pronoun`, 63 `alias`, 59 `collections`, 27 `student`, 20 `companion`, 22 `hand`. 258 of the 273 biographies are linked from some hadith. Seven hand links are `null`: the book has no biography of «الأغر المزني» (h. 14, 1871), «عبد الله بن يزيد الخطمي» (h. 716), «عمر بن عطاء» (h. 1132) or «أنس بن سيرين» (h. 1799), the five hadith with no link; and h. 1667 and 1671 name, beside narrators who are linked, a woman they don't name («امرأة من المبايعات», «بعض أزواج النبي»).
- **Most hand links follow Nawawi's own usage**: he names the rarer of two namesakes in full each time («أبي أمامة إياس بن ثعلبة الحارثي», «معاوية بن الحكم السلمي», «أسماء بنت يزيد»). So the bare name is the other man, as the collections confirm wherever they settle it. Each `note` says which hadith show it.
- **The isnad reader** also takes «حديث X» where a hadith is only pointed to (h. 153, 712, 1126), and a name the text opens with, «رضي الله عنه» after it (h. 1548). It takes both names in «أبي هريرة أو أبي سعيد» (h. 417).

## Review

`tools/narrator_review.py` gathers what the owner reviews, sorted by how likely each item is to need the owner, highest first, with why it is there: the corrections to the bold names (the app shows them, and the hadith are linked by them), the links decided by hand, then the lines the typesetter misplaced, the names corrected from a source, the readings kept as printed, the other misprints, and last the salutation with a word dropped. A crop is the line with the words boxed; where `misreads.locate` can't place them for certain (a match below 0.75 is often another entry's words), it shows the entry's opening lines, or lines placed by eye (`MANUAL`). It writes `.cache/narrator-review/items.json` and a crop of the scan for each misprint, the words boxed in red, for the review page. The owner's answers are kept on the page, where Claude reads them back and applies the disagreements here.

**The owner's answers (2026-11-29):** the owner agreed with all 61 items of the first four groups (the bold names, the links decided by hand, the misplaced lines and the names corrected from a source) and left the folded groups as they are. One note, on #17, asked for the name written in full: the correction was «بن ذباب» for the print's «بن ذياب», leaving the «أبي» the print also lacks as a second slip. It is now «بن أبي ذباب», and #197, the one other correction that left a second slip («عبد الرحمن ملحم»), is now «عبد الرحمن بن ملجم» by the same rule: where the reason's source gives the whole name, a correction supplies a word the print drops from it as well as the slipped letter.
