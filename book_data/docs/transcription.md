# Content step 5: transcribing the commentary

Each hadith's commentary in *Nuzhat al-Muttaqin* is transcribed from the scans: its word meanings (لغة الحديث) and its benefits (أفاد الحديث). The OCR text of the page (aljam3) is the draft, and each round corrects it against crops of the scan. The pipeline is adapted from the owner's azkar project (`book_data/README.md`, step 5).

A round is one fresh Claude Code session, started by `tools/long_run.sh` with `COMMENTARY=1` (and `PILOT=1` for the pilot). It transcribes up to 6 hadith or 4 pages, then stops. It works only from the files: this doc is all it needs to read.

## A round

1. **Run** `.venv/bin/python tools/commentary.py next`. It writes the drafts of the round's hadith to `content/commentary/inbox.json`. For each hadith it prints the source note and the benefits' heading as the OCR read them, and the paths of its crops. If the inbox already holds hadith (a round that was cut off), it gives you those again: finish them.
2. **Read** `content/commentary/inbox.json` and every crop it lists. A crop runs from the end of the hadith's matn (with its source note) to the start of the next hadith, so it can show the matn's last line, a chapter heading or the next hadith's first line: leave those out.
3. **Correct each draft** against its crops, word by word and line by line, with Edit. Every word must be the one printed. The draft is the OCR text, cut and split by a tool, so expect:
   - **dotted letters** read wrong: ث/ن/ت/ب/ي, ف/ق, ج/ح/خ, د/ذ, ر/ز, ص/ض, ط/ظ, ع/غ («حنية» for «حثية», «مهمة» for «مبهمة», «لطب» for «لطلب»);
   - **words** dropped, run together («ماحرم») or split («رؤيا كم»), and letters dropped («وهذ» where the book prints «وهذه»; but see misprints below);
   - **the ﷺ glyph** read as «لا», «الا», «الله», «علالالال» or left out: write ﷺ wherever the book prints the glyph;
   - **lines out of order**: a line of the benefits can be in the meanings, or in the wrong place among the benefits (h. 84);
   - **the split**: two meanings joined where the OCR lost the full stop between them, a meaning cut at a colon inside it, two benefits joined where it lost the bullet, the heading of the benefits left inside the meanings.
   Zoom on any word you can't read for certain on the crop, the page's doubtful spots in one command: `.venv/bin/python tools/zoom.py PAGE --crop TOP BOTTOM [LEFT RIGHT] --crop …` (fractions of the page; a crop's position on the page is printed with it, e.g. `p. 847, 0.78–0.93`). Then read all the zooms in one step.
4. **Run** `.venv/bin/python tools/commentary.py done`. It checks the inbox and files its entries in `content/commentary/NN.json`. If it lists problems, fix them in the inbox and run it again.
5. **Stop.** Don't start more hadith.

**What a round may do.** Read any file, edit `content/commentary/inbox.json`, and run the project's tools as plain commands from `book_data/`, e.g. `.venv/bin/python tools/zoom.py 847 --crop 0.30 0.36`. No `cd`, pipes, `python -c` or other shell commands: they are refused, because nobody is there to approve them. Never commit, and never change `docs/` or `tools/`. If a rule or a tool seems wrong, say so in the entry's `notes` and carry on with the rules as they are.

## What is transcribed

Everything the book prints between a hadith's matn and the next hadith (or the next chapter's heading), except what is listed as left out.

- **`meanings`**: the items under «لغة الحديث», in printed order, each `{"term": …, "meaning": …}`. The term is the words before the colon, the meaning everything after it up to the next term. A new item starts after a full stop with a word or phrase of the hadith and a colon. Where the book leaves out that full stop but the words before the colon are the hadith's («… بيمينه الكاذبة غضبان : يريد الانتقام منه», h. 1714), a new item starts there all the same, and the one before ends with « .» as every item does; say so in `notes`. So does a word or phrase of the hadith printed after a full stop with no colon and glossed by what follows it («تكسر : أي تطوى وتثنى . أفواهها جمع فم .», h. 762; «قبضت أخذت .», h. 938): it is an item of its own, with no colon added; say so in `notes`. Where an item's first words aren't the hadith's but the book plainly starts an item there with no colon («الآية / ٢٨٤ من سورة البقرة .», h. 169), the word it explains («الآية») is the term and the rest the meaning; a slash used as its colon isn't kept. A word of the meaning explained in turn («متحريها : التحري : القصد …») stays inside the meaning.
- A paragraph between the meanings and the benefits with a label of its own («سبب الحديث :», h. 1) is one more item of the meanings: its label, without the colon, is the term, and `in_text` is "" since it explains no word of the hadith.
- Word meanings printed under the heading «أفاد الحديث» (terms with colons, no bullets, h. 989) are a misprinted heading: they go in `meanings`, and the benefits are empty unless bullets follow. Say so in `notes`.
- **`benefits`**: the items under «أفاد الحديث», one per bullet, in printed order. A paragraph printed after them with a label of its own («فائدة :», «تنبيه :», «ملاحظة :») is one more item, with its label. So is a benefit printed as «ما أفاد سابقه …».
- **`shared_with`**: the hadith before it that its benefits are printed for too, when the heading says so: «أفاد الحديثان» (the one before), «أفادت الأحاديث الثلاثة» (the two before), «أفاد الحديث والذي قبله», «أفادت الأحاديث المتقدمة» or «السابقة» (each one before it in the chapter since the last that has benefits of its own). The draft proposes it; check it against the heading on the scan and the hadith numbers before it. The benefits stay with the hadith they are printed after; the app shows them with each.
- **`see`**: where the book sends the reader to the hadith's earlier place instead of, or besides, a source note («تقدم شرح الحديث في باب الخوف رقم ٤٤٧ .», «انظر الحديث في الباب المذكور برقم ٣ .»), that sentence as printed, else `null`. Its benefits are often headed «وأفاد هنا»: they are the benefits as usual.
- **`see_ids`**: with a `see`, the hadith it names, in its order: the book's number after the slash («١٠ / ٤٠٦» is the 10th hadith of its chapter, the book's 406, as the book prints above each hadith), or after «رقم» alone. Where the sentence names a chapter but no number, give the one meant (the chapter named and the hadith's own words settle it), with a note starting «see_ids:» that says why; where a digit slipped, correct it (see "Misprints"). Where the numbers name another hadith than this one, by more than a slip, the cross-reference is left out (`see` null), with a note starting «see:» that quotes it and says why (the owner, 2026-11-28).
- **Left out**: the source note («الحديث رواه البخاري في …»), footnotes, the headings themselves («لغة الحديث», «أفاد الحديث»), the bullets, hadith and page numbers, and a chapter's verses and their commentary (step 7 takes them as the chapter introductions, the verses from a verified Qur'an text: [introductions.md](introductions.md)). If the book prints something else, such as a paragraph of explanation with no heading, keep it where it falls (inside the meaning or benefit it follows) and say so in `notes`.

## Text conventions

| What | Rule | Example |
|---|---|---|
| Letters | Exactly as printed: hamza seats, final «ى» or «ي», «ة» or «ه» | «يهيء», «الانسان» |
| Marks | Only the marks the book prints, where it prints them. Never add one. The commentary prints few: tanween on an alif, a shadda, a damma to tell a passive verb | «جمعاً», «يُرزق» |
| ﷺ | The glyph is written ﷺ (U+FDFA) | «يأتي النبي ﷺ» |
| Kashida | Not kept: a word stretched with tatweel is written plain | «قيـــل» → «قيل» |
| Punctuation | As printed: «،» «؛» «؟» «:» «.» with a space before and after; brackets ( ) and « » with a space inside | «أبصر ( من الرؤية ) .» |
| Item ends | Every meaning and every benefit ends with « .». The book's full stop and its bullet are the same dot, so where items run on in one paragraph, the dot between them ends the one before | «أي بسببه .» |
| Digits | Arabic-Indic, as printed | «رقم ٤٤٧» |
| The year's sign | «هـ» after a year, with its tail as printed (the owner, 2026-11-28): the one tatweel kept | «سنة ٥٣ هـ» |
| Lines | Printed lines are joined into one text; a word broken across lines is joined | |
| Words after «ما», «لا» and «يا» | Two words, though the print often shows no space after the alif: the letter doesn't join, so a lost space can't be told from a narrow one. A word that begins with these letters stays whole | «ما بين», «لا يخلو», «يا أيها»; but «ماتت», «لاحق», «لاستكباره», «يابسة» |

`done` refuses characters the book doesn't print (Latin letters, ASCII digits, the bullet «•», Persian look-alike letters), doubled spaces and spaces at either end.

## Misprints

A misprint is never fixed silently: the text keeps the printed words, and a correction is added next to them, which the app shows instead. Correct only what is plainly wrong: a word that isn't one («وهذ هي» → «وهذه هي»), a broken grammar, a name misspelled. Not the style, nor a spelling the book uses throughout («الانسان»).

**The test for a correction** (the owner's decision, 2026-11-28). Correct a word only when all three hold: (a) the printed words make no sense where they stand; (b) the fix is the size of a typesetting slip: a dot, a letter, two letters swapped, a word dropped or doubled; (c) only one fix fits. Otherwise keep the print and say why in `notes`. A real word that fits less well than another is kept («حرف» isn't a slip for «خطوة», h. 1054).

**Names** are corrected only from a source named in the reason: the hadith's own text, the book's other pages, a hadith collection in `.cache/hadith-api/`, or a classical work found online (the owner's decision, 2026-11-28). Never from memory. With no source to name, keep the print, with a note.

**Two shapes of this print are misread, not misprinted.** Read them by the sense, on the zoomed scan, and write the word as it is meant, with no correction recorded:
- **The «هما» ligature.** After a joining letter, the print sets «هما» as a tight ligature that looks like «ها» (`docs/matn.md`, rule 8). Decide «ها» or «هما» by what the pronoun refers to, never by the shape: «كلاً منهما» for the two suras (h. 1015), «رضي الله عنهما» for Ibn Umar (h. 1359).
- **The toothless «سـ».** The print often draws «سـ» with no teeth: a flat stroke with a small head (h. 844's «الأسر», read «الأمر», and «للأنساب» on the line above it), or a loop like «صـ» (h. 967's «سراته», which the OCR has as «مراته»). Its «مـ» is a closed, filled loop. Where reading the letter as «س» gives another real word, decide by the sense.

```json
"corrections": [{"part": "benefits.1", "printed": "وهذ هي", "correction": "وهذه هي", "reason": "a letter dropped: «وهذ» isn't a word"}]
```

`part` is `see`, `meanings.N.term`, `meanings.N.meaning` or `benefits.N` (N from 0). `printed` must occur exactly once in that part: take in a neighbouring word if needed.

## Terms and the hadith

Each term is linked to its words in the hadith, so a reader could tap a word and see its meaning: the feature is on the README's wishlist, dropped from v2 for now (2026-12-16), so the database doesn't hold the links, but the content keeps what they need. `done` looks for each term in the hadith's text (from `content/hadith/`), ignoring the marks and the prefixes و ف ب ل ك ال. Where it isn't found, add `"in_text"` to the item: the hadith's words that the term explains, written as in the hadith's text («الهجرة» explains «هجرته»: `"in_text": "هجرته"`). Where the words it explains aren't side by side in the hadith, give each stretch, in the text's order, joined by « … » (h. 140's «الأكلة والشربة»: `"in_text": "الأكلة … الشربة"`). Where the term explains no word of the hadith's text (a word of another narration, or of the source note), set `"in_text": ""` and say why in `notes`. Never change the term itself: it is what the book prints.

`commentary.term_links` links each term to its words in the text. Two words match where one is the other with a prefix (و ف ب ل ك ال) added or taken away, so «فضول» is found in «الفضول». Where the text repeats a word, the places are chosen together, in the commentary's order: the fewest steps back in the text from one term to the next, then the earliest places.

## The entry

`content/commentary/NN.json` holds one book's (كتاب) entries, by hadith number; `inbox.json` the round's.

```json
"1193": {
 "id": 1193,
 "pages": [847, 848],
 "see": null,
 "meanings": [{"term": "في الوتر", "meaning": "أي في الليالي المفردة ؛ كإحدى وعشرين ، وثلاث وعشرين وهكذا ."}],
 "benefits": ["أن ليلة القدر تكون في العشر الأواخر من رمضان …", "الحث على الاعتكاف وإحياء ليالي العشر الأواخر …"],
 "shared_with": [1191, 1192],
 "corrections": [{"part": "benefits.1", "printed": "وهذ هي", "correction": "وهذه هي", "reason": "…"}],
 "notes": []
}
```

| Field | Content |
|---|---|
| `id` | The hadith's number |
| `pages` | The first and last PDF page of its commentary (one if it fits on a page) |
| `see` | The cross-reference, or `null` |
| `see_ids` | With a cross-reference only: the hadith it names |
| `meanings` | `{term, meaning}`, with `in_text` where the term isn't found in the hadith |
| `benefits` | The benefits, in order |
| `shared_with` | The hadith before it that its benefits cover too, or `[]` |
| `corrections` | Misprints, as above |
| `notes` | English notes: anything unusual, words zoomed on and what they showed, why a field is empty |

A hadith with no word meanings or no benefits has an empty list: the book doesn't give every hadith both.

## The pilot

The pilot transcribes the 30 hadith of the v1 audit (`COMMENTARY=1 PILOT=1 tools/long_run.sh`), whose commentary was read with the book's text in `content/audit/` (docs/audit.md). `.venv/bin/python tools/commentary.py score` lists every word where a transcription differs from the audit's text. Each difference is settled on the scan: the audit's text can be wrong too (it fixed «وهذ» silently, and left «بعشر» in h. 1193 to check again). The rest of the book follows once the rounds' error rate is acceptable.

## The result

**The run (2026-11-18 to 11-27).** 391 rounds at medium effort transcribed all 1,898 hadith: 5,227 word meanings and 3,591 benefits. 381 hadith have no word meanings and 188 no benefits, as printed; 55 have neither (a cross-reference only, or benefits printed after the next hadith). There were 99 cross-references (`see`; 94 since the owner's review, below), 65 shared benefits (`shared_with`), 390 misprints recorded in 311 hadith, and 307 terms linked to the hadith by hand (`in_text`), 14 of them to no word of it. `commentary.py check` passes on all of them. `commentary.py next` often placed a hadith's draft or crops wrongly: on pages where a short commentary is followed at once by the next hadith, where a commentary starts at the top of a page or runs onto the next one, and for the book's last hadith. The rounds noticed and read those hadith from zooms of the page, but h. 804 was filed with h. 806's benefits; it was fixed on 2026-11-27. A check that every entry's words are on its pages in the OCR text, and that no long item is filed twice, finds nothing else.

**Made consistent afterwards (2026-11-27).** Cross-reference numbers printed as a fraction are written «١٢ / ٢٣٥» in all of them (three had kept only the book's number); «...» is written «…»; «بالإضافة إلى ما سبق :» starts the first benefit wherever the book prints it (h. 120 and 122 had it as an item of its own, h. 977 had dropped it).

**Follow-ups, decided by the owner on 2026-11-28, to do before the commentary goes into the app's database.** Each pass that changes words ends in a review page for the owner: a crop of the scan, the reading chosen and Agree / Disagree for each item, sorted by priority (root `CLAUDE.md`).
- **The «هما» ligature** (rule under "Misprints"). The rounds weren't told, and read it as «ها». Where the grammar needs the dual they recorded a misprint (19, in 15 hadith, every one after a joining letter: h. 1015's «كلاً منها», «لعمومها», «عليها», «لاشتمالها» for the two suras, while «سواهما» and «عداهما» after a non-joining letter came out right). Where «ها» still reads, they wrote it as it looks: h. 1022's «لأن كلا منها يكون نوراً» (two lights) and «من قرأهما … ما فيها», h. 992's «وأنها تجادلان … العامل بها». Done (2026-11-28): the 19 recorded misprints (20 words) became plain «هما». `tools/misreads.py ligature` listed the 344 «ـها» after a joining letter whose sentence or term has a dual near, or whose hadith has the dual of the same word; each was decided by what the pronoun refers to (the scan shows the same shape for both): 20 more words were taken as «هما», 6 read either way and kept «ها», and the rest refer to one thing or to more than two. The owner reviewed all 364 on a review page (2026-11-28) and disagreed with ten, giving no reasons: 7 duals go back to the print's «ها» (two of the rounds' misprints, h. 1513's «عنها» and h. 1706's «لا أعلمها», and h. 1706's «فليمتها» and «ريحها», h. 1884's «وصفها», h. 719's «فقرائها», h. 918's «النطق بها»), and 3 of the either-way words take «هما» (h. 933, 1051, 1147). So 36 words are «هما» now, 18 of the rounds' and 18 of this pass, and h. 1706's printed term «فليمتها» has the hadith's «فَلْيُمِتْهُمَا» as its in_text. The decisions, with the owner's verdicts, are in `content/commentary/misreads.json`. The filter can miss a dual whose referent is outside the sentence.
- **The toothless «سـ»** (rule under "Misprints"). h. 844 and 1359 read «الأمر» where the print has «الأسر» (the owner's reading, 2026-11-28): both get «الأسر», with no correction recorded. Done (2026-11-28): seven of the rounds' recorded misprints were this shape: «امم» for «اسم» (h. 751, 1160, 1196, 1223), «مرية» for «سرية» (h. 798, twice) and «صرية» for «سرية» (h. 890); they are plain text now. `tools/misreads.py sin` lists the words where Tesseract's reading of the scan is nearer the «س» word than the transcription: it found h. 1310's «ورعاية أسر المجاهدين» (read «أمر»). Every occurrence of the pairs where both words are common («الأمر»/«الأسر», «الحمد»/«الحسد», «صورة»/«سورة», «العصر»/«العسر», «المرور»/«السرور», «العمل»/«العسل», …; 620 in all) was read for its sense: none other takes «س».
- **Misprints corrected by their sense** (the test under "Misprints"). About 77 corrections go by the sense (a real word that doesn't fit), and 25 doubts were kept as printed; the rounds didn't draw the line alike. Applied (2026-11-28): of the 100 corrections whose printed words are real words, two don't pass the test and the print stays (h. 20's verse, quoted in al-Isra's wording; h. 1054's «حرف»); of the 27 doubts the rounds kept, two pass it and are corrected (h. 919's «لا يرتد», h. 1069's «الاعتياد»). The owner's review page had all of them, with the «سـ» misreadings and the names cited today, the changed ones first, and the owner agreed with every one (2026-11-28).
- **Names.** Of the six the rounds weighed, h. 482's «سليمان بن أسلم», h. 967's «أحمد بن أحمد بن غالب» and h. 25's «ابن عمر» stay as printed (the owner agreed). h. 21's «حمزة بن عمرو» (Bukhari, Muslim, Nasa'i and Tirmidhi name him so) and h. 1507's «سعيد بن زيد» (the hadith's own text) have their source; h. 643's «أبو عامر الراهب» is now cited from al-Halabi's al-Sira al-Halabiyya (Ghazwat Uhud), and h. 1368's «زيد بن شعبة» is corrected to «زيد بن سعنة» from al-Bayhaqi's Dala'il al-Nubuwwa (2026-11-28).
- **Where the hadith takes al-Fahl's word, the commentary follows** (`docs/matn.md`, rule 8). In h. 1680 («الصورة»), 618 («فمن نازعني»), 115 («عليه») and 1814 («إصبهان»), the commentary explains the print's word: it changes to al-Fahl's, with the print's word in `corrections`. So does every word rule 8 changes that the commentary explains. Done (2026-11-28): those four, and the meanings whose term quotes a word that changed: where the term still names the hadith's words in order, it points at them with `in_text` (h. 734, 554); where it already had al-Fahl's reading it needs no `in_text` now (h. 87 «فتناً», 711 «أطباق ثلاث»); where a word of it changed, it follows the hadith, with the printed term in `corrections` (h. 554, 1727). Where the commentary explains the print's word and the hadith's source has it too, the hadith keeps it (the owner's decision, 2026-11-28, on h. 21's «وثار: وثب ونهض»): when rule 8 was revised that day, h. 21, 60, 80, 151, 1231 and 1838 went back to the print's words, and so did their terms.
- **The database** (the owner's answers): cross-references are stored, with the sentence and the hadith they name, and how the app shows them is decided with the app; a shared benefit is stored once, with the hadith it covers; the app shows a correction as plain text, and the database keeps the printed words and the reason; each term is linked to a range of the hadith's text, worked out at build time (h. 140's «الأكلة والشربة» links both words; the 14 terms that explain no word of the text are listed with the others, with no link). «هـ» after a year is allowed. (Revised in schema 6, 2026-12-16: the database keeps a cross-reference's sentence only, the corrected text without the printed words, and no term links; `content/` still has all three.) Done (2026-11-28): `tools/build_db.py` reads `content/commentary/` into schema 4 (`../database/README.md`). The 17 years have «هـ». Each cross-reference has `see_ids`; checking them, the print's numbers turned out to slip: in 10, the book's number names the hadith next to the one meant, which the chapter named and the place in it both give (h. 689's «١ / ٢٠٠» for h. 201), and in 8 the place in the chapter is off by one from the number the book prints above that hadith (h. 613's «٥ / ١٦٠», where h. 160 is the 4th). Each is one digit, read on the scan as transcribed, so each is corrected. In 5 more the numbers name another hadith in a way no single slip explains (h. 308's «٥ / ١٢١» for h. 124, 761, 1343, 1383, 1544). Three name only a chapter or a place in this chapter (h. 531, 1209, 1272), and link to the hadith there. The owner reviewed all 26 (https://claude.ai/artifact/Q49J9rKp7LFRusSRVqBWmU) and agreed, except that the 5 are left out altogether: a reference whose numbers name another hadith would send the reader to the wrong one, so `see` is null and a «see:» note quotes the sentence (2026-11-28). So 94 cross-references remain, naming 97 hadith.
- **Settled as the rounds decided** (the owner didn't object): h. 1413's «أفاد الحديث وما قبله» covers 1411 and 1412; h. 1750's «أفاد الحديثان» covers 1749; h. 1729 and 1730 get no benefits; the 33 notes of dots and marks read uncertainly stand.
- **The tool, before step 6 reuses it:** `commentary.py next` misplaces drafts and crops (about 40 rounds read from zooms instead), its term check stripped prefixes from the term itself («فضول», «كفّر», «كفانا» weren't found; fixed on 2026-11-28: a word matches with a prefix added or taken away), and the book's last hadith got the wrong page.

**The pilot's result (2026-11-18).** 11 rounds transcribed the 33 hadith for $3.6 at API prices (about $0.11 a hadith), 26% of the 5-hour window and about 2% of the weekly one. Against the audit's 1,800 words, after each difference was settled on the scan, the rounds misread one word («الكلاً» for «الكلأ», h. 1379). The other differences were the audit's: a meaning it left out (h. 160), marks it left out or added, hamza seats and tanween it normalized, misprints it fixed silently, and ﷺ written out. The pilot also settled three things, now in this doc and the tool: the rounds split «ما»/«لا» run-togethers differently (now always two words); two rounds kept a term inside the meaning before it where the book lost a full stop (now an item of its own); and the crop of a commentary could stop a line short (h. 1714) or run on into the next hadith's (h. 1534).
