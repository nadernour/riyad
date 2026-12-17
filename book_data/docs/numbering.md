# Step 3: numbering the hadith as printed

Every hadith gets the book's number and page, and every chapter the book's chapter number. The result is in `content/hadith/`, built by `tools/convert_v1.py`; the places where v1 doesn't map one to one onto the book are in `content/numbering.json`, and the app's database turns them into `v1_ids`, so v1's bookmarks open the right hadith.

## Result

- **Hadith:** the book numbers 1,898 hadith; v1 has 1,893 entries. Every one of the book's numbers is used exactly once.
- **Pages:** each hadith's page is the PDF page where its matn starts, and pages rise with the numbers.
- **Chapters:** the book numbers 372 chapters (373 is the narrator biographies). v1 has 366; the six it lacks are listed below. Only one of them holds a hadith, so `content/hadith/` has 367 chapters; the other five come in with their introductions.
- **Titles:** every hadith has a short title. 48 of v1's titles were moved to the hadith they belong to, and 8 were written in this step (listed below).

## How it was checked

1. **Alignment.** Each v1 matn was aligned word by word with the book's OCR text, in book order (`tools/numbering.py`). Where the OCR kept the number printed above a hadith (about 45% of them), it was read.
2. **The gap.** The difference between the book's number and v1's id holds steady over long runs. Each of the seven places where it changes was settled on the scan.
3. **The mapping.** Built from `content/numbering.json`, it was compared with all 864 numbers the OCR kept:
   - 817 agree;
   - each of the other 47 is a number the reader attached to the neighbouring hadith, an OCR misread (e.g. «٧٤٠» for ٧٤٤), or the book's own misprint below.
4. **Chapters** (`tools/chapters.py`). v1's chapters were matched to the chapter headings in the OCR text by their titles. All 235 headings whose number the OCR kept agree with the chapter numbers given.
5. **The audit.** The 30 hadith of the audit, whose numbers and pages were read from the scans by hand, all agree with the built content.

## Where v1 and the book differ

| Book | v1 | What | Effect on the gap |
|---|---|---|---|
| 153 | — | A cross-reference the book numbers («حديث عائشة … وقد سبق في الباب قبله»); v1 skips it | +1 |
| 172 | — | A cross-reference the book numbers («وعن العرباض بن سارية … حديثه السابق»); v1 skips it | +1 |
| 297, 298 | 295 | Two printed hadith in one v1 entry | +1 |
| — | 454 | A cross-reference v1 makes an entry of, but the book doesn't number; left out | −1 |
| 712, 713 | 710 | Two printed hadith in one v1 entry | +1 |
| 1126 | — | A cross-reference the book numbers, opening chapter 203; v1 skips it | +1 |
| 1548 | — | Umm Kulthum's hadith in chapter 261, which v1 lacks (v1 has the same hadith as 249) | +1 |

Other differences that don't change the count:

- **v1 357 repeats v1 356's matn** (the book's 359) ahead of its own (the book's 360). The repeat is dropped.
- **v1 1529 is filed under the wrong chapter.** It belongs to باب ما يباح من الغيبة.
- **Numbers left in v1's text.** v1 23, 555, 646, 1014, 1033, 1823 and 710 start with a number from v1's source («23-»). It is removed; v1 1823's «1826-» was wrong anyway (it is the book's 1828).
- **The book prints ٧٢٧ twice**, for the 6th and 7th hadith of its chapter. The first is 726 in the sequence.
- **Five pages were corrected in step 4** (`pages` in `content/numbering.json`), each by one page: h. 244, whose v1 text is another hadith, so the alignment couldn't place it (p. 256); h. 830, 1253 and 1254, at the top of the next page (651, 886, 886); and h. 1330, whose words repeat 1329's (p. 924). The numbers printed above them and the scans settle each.

The four hadith v1 lacks were transcribed from the scan in this step, and step 4 checks their tashkeel at high zoom.

### Chapters v1 lacks

| Chapter | Why |
|---|---|
| 9 | Verses only, no numbered hadith |
| 70 | Nawawi's words and a verse, no numbered hadith |
| 126 | One sentence of Nawawi's, no numbered hadith |
| 202 | A cross-reference only |
| 261 | Holds hadith 1548; added to the content |
| 265 | Verses and Nawawi's words, no numbered hadith |

The chapters with no hadith come in with their introductions (step 7, [introductions.md](introductions.md)): `tools/build_db.py` puts each in the book of the chapter before it, as the print sets them, with its title from `content/titles.json`, read on the scan and weighed under rule 8 like the others (2026-12-17, [matn.md](matn.md)); the titles in `content/numbering.json` are step 3's first reading, which missed the lines the headings of 9 and 70 run on over. Only chapter 126 is at a book's edge: it ends p. 643, and book 5's heading («كتاب آداب النوم») opens p. 644, so it is book 4's last chapter (read on the scan, 2026-12-17).

### Titles

The short titles aren't in the book; v1 has them, and the app shows them above each hadith.

- **v1's titles slip out of step with its texts in places.** From v1 454 to 485 each entry carries the next hadith's title, and the same happens at v1 1570 and 1598–1615. It looks like v1's source added an entry to its texts without adding one to its titles. The build pairs titles and texts again in order, each title going to the text it fits best (48 titles moved).
- **8 hadith have no v1 title:**
  - the four v1 lacks;
  - the second half of each merged entry;
  - two whose title was lost to the slip.

  Step 3 wrote these titles from the hadith's own words, and the owner agreed (2026-11-17):

| Book | Title |
|---|---|
| 153 | أحب الدين إليه ما داوم صاحبه عليه |
| 172 | وعظنا الرسول موعظة وجلت منها القلوب |
| 298 | اليد العليا خير من اليد السفلى |
| 712 | أذكركم الله في أهل بيتي |
| 1126 | صلى مع النبي ركعتين بعد الجمعة |
| 1548 | ليس الكذاب الذي يصلح بين الناس |
| 1575 | إياكم والظن فإن الظن أكذب الحديث |
| 1603 | لعن من اتخذ شيئاً فيه الروح غرضاً |
