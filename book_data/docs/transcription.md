# Step 5: the commentary

Each hadith's commentary in *Nuzhat al-Muttaqin*, its word meanings (لغة الحديث) and its benefits (أفاد الحديث), transcribed from the scans into `content/commentary/NN.json`, one file per book. The OCR text was the draft, and 391 rounds (2026-11-18 to 11-27) corrected it word by word against crops of the scan (`tools/commentary.py`); the owner's follow-ups were done and reviewed on 2026-11-28. How the rounds were run is in git at commit `f327d67`.

## What is transcribed

Everything the book prints between a hadith's matn and the next hadith (or chapter heading), except what is left out below.

- **`meanings`**: the items under «لغة الحديث», in printed order, each `{"term": …, "meaning": …}`: the words before the colon, and everything after it up to the next term. A new item starts after a full stop with a word or phrase of the hadith and a colon.
  - Where the book leaves out that full stop but the words before the colon are the hadith's (h. 1714), a new item starts there all the same, and the one before ends with « .».
  - **An item without a colon:** a word or phrase of the hadith printed after a full stop and glossed by what follows it («أفواهها جمع فم .», h. 762; «قبضت أخذت .», h. 938) is an item of its own, with no colon added (the owner's decision, 2026-11-20).
  - Where the book plainly starts an item with no colon and its first words aren't the hadith's («الآية / ٢٨٤ من سورة البقرة .», h. 169), the word it explains is the term; a slash used as its colon isn't kept (2026-11-20). A word of the meaning explained in turn stays inside the meaning.
  - A paragraph with a label of its own between the meanings and the benefits («سبب الحديث :», h. 1) is one more item: its label is the term, and `in_text` is "" (2026-11-20).
  - Word meanings printed under the heading «أفاد الحديث» (terms with colons, no bullets, h. 989) are a misprinted heading: they go in `meanings`, and the benefits are empty unless bullets follow.
- **`benefits`**: the items under «أفاد الحديث», one per bullet, in printed order. A labelled paragraph after them («فائدة :», «تنبيه :») is one more item, with its label, and so is «ما أفاد سابقه …».
- **`shared_with`**: the hadith before it that its benefits are printed for too, as the heading says: «أفاد الحديثان» (the one before), «أفادت الأحاديث الثلاثة» (the two before), «المتقدمة» or «السابقة» (each one back to the last with benefits of its own). The benefits stay with the hadith they are printed after.
- **`see`**: the sentence that sends the reader to the hadith's earlier place («تقدم شرح الحديث في باب الخوف رقم ٤٤٧ .»), as printed, else `null`; **`see_ids`**, the hadith it names, from the book's number after the slash («١٠ / ٤٠٦») or after «رقم». A digit that slipped is corrected (see "Misprints"). Where the numbers name another hadith by more than a slip, the cross-reference is left out (`see` null), with a «see:» note that quotes it (the owner, 2026-11-28).
- **Left out:** the source note («الحديث رواه البخاري في …»), footnotes, the headings, the bullets, hadith and page numbers, and a chapter's verses and their commentary ([introductions.md](introductions.md)). Anything else, such as an unheaded paragraph, stays where it falls, with a note.

## Text conventions

| What | Rule | Example |
|---|---|---|
| Letters | Exactly as printed: hamza seats, final «ى» or «ي», «ة» or «ه» | «يهيء», «الانسان» |
| Marks | Only those the book prints; never one added | «جمعاً», «يُرزق» |
| ﷺ | The glyph, U+FDFA | «يأتي النبي ﷺ» |
| Kashida | Not kept, except the year's sign «هـ» (the owner, 2026-11-28) | «قيـــل» → «قيل», «سنة ٥٣ هـ» |
| Punctuation | As printed, with a space before and after; brackets with a space inside | «أبصر ( من الرؤية ) .» |
| Item ends | Every meaning and benefit ends with « .» | «أي بسببه .» |
| Digits | Arabic-Indic, as printed | «رقم ٤٤٧» |
| Lines | Joined into one text; a word broken across lines is joined | |
| After «ما», «لا», «يا» | Two words, though the print often shows no space after the alif (the letter doesn't join); a word that begins with these letters stays whole | «ما بين», «لا يخلو»; but «ماتت», «لاحق» |

`commentary.py check` refuses characters the book doesn't print (Latin letters, ASCII digits, «•», Persian look-alikes), doubled spaces and spaces at either end.

## Misprints

A misprint is never fixed silently: the text keeps the printed words, and a correction goes next to them, which the app shows instead (`corrections`: `part` as `see`, `meanings.N.term`, `meanings.N.meaning` or `benefits.N`, N from 0; the `printed` words, once in that part; the `correction`; the `reason`).

- **The test** (the owner's decision, 2026-11-28): a word is corrected only when the printed words make no sense where they stand, the fix is the size of a typesetting slip (a dot, a letter, two letters swapped, a word dropped or doubled), and only one fix fits. A real word that fits less well is kept («حرف», h. 1054). Not the style, nor a spelling the book uses throughout.
- **Names** are corrected only from a source named in the reason (the hadith's text, the book's other pages, a collection, a classical work online), never from memory (2026-11-28).
- **Two shapes of this print are misread, not misprinted**, so the word is written as meant, with no correction:
  - **The «هما» ligature:** after a joining letter the print sets «هما» tight, like «ها». Decide by what the pronoun refers to («كلاً منهما» for the two suras, h. 1015).
  - **The toothless «سـ»:** often drawn as a flat stroke with a small head, or a loop like «صـ» (h. 844's «الأسر», read «الأمر»). Where «س» gives another real word, decide by the sense.

- **Worn type isn't a misprint** (the third reading, 2026-12-23). Where part of a letter is printed (a foot, a tooth, one of its dots), or its neighbours' joining forms show it was set («كن» for «كان», with the ن in its isolated form), the right word goes in the text, with a note on what didn't print. A letter with no trace at all is a dropped letter: a misprint.

## Terms and the hadith

Each term is linked to the words of the hadith it explains, for a tap-a-word feature: it is on the "Later" list in `android/README.md`, dropped from v2 for now (2026-12-16), so the database doesn't hold the links, but the content keeps what they need. `commentary.term_links` finds each term in the hadith's text, ignoring marks and a prefix (و ف ب ل ك ال) added or taken away. Where it isn't found, the item has `in_text`: the hadith's words as the text writes them («الهجرة» explains «هجرته»), stretches joined by « … » («الأكلة … الشربة», h. 140), or "" where it explains no word of the text, with a note. The term itself is never changed: it is what the book prints.

## The entry

| Field | Content |
|---|---|
| `id` | The hadith's number |
| `pages` | The first and last PDF page of its commentary (one if it fits on a page) |
| `see`, `see_ids` | The cross-reference and the hadith it names, or `null` |
| `meanings` | `{term, meaning}`, with `in_text` where the term isn't found in the hadith |
| `benefits` | The benefits, in order |
| `shared_with` | The hadith before it that its benefits cover too, or `[]` |
| `corrections` | Misprints, as above |
| `notes` | English notes: anything unusual, what a zoom showed, why a field is empty |

A hadith with no word meanings or no benefits has an empty list: the book doesn't give every hadith both.

## The result

All 1,898 hadith: 5,231 word meanings and 3,592 benefits (380 hadith have no meanings, 186 no benefits, 53 neither, as printed), 97 cross-references naming 100 hadith, 65 shared benefit lists, 382 misprints recorded, and 319 terms linked by hand (`in_text`). The pilot on the audit's 30 hadith (2026-11-18) misread one word in 1,800. Made consistent afterwards (2026-11-27): fractions written «١٢ / ٢٣٥», «…» for «...», «بالإضافة إلى ما سبق :» opening the first benefit.

**The owner's follow-ups** (decided and done 2026-11-28, each reviewed on a page of crops with Agree / Disagree):

- **The «هما» ligature.** The rounds weren't told of it. `tools/misreads.py ligature` listed the 344 «ـها» after a joining letter with a dual near; each was decided by its referent, and the rounds' 19 misprints of it became plain «هما». The owner disagreed with ten: 7 go back to «ها», 3 either-way words take «هما». So 36 words became «هما» then, and the third reading found more; the decisions and verdicts are in `content/commentary/misreads.json`.
- **The toothless «سـ».** h. 844, 1310 and 1359 read «الأمر» for «الأسر», and seven recorded misprints were this shape («امم», «مرية», «صرية»): all are plain text now. The 620 occurrences of the common pairs (الأمر/الأسر, الحمد/الحسد, صورة/سورة, …) were read for their sense: no other takes «س».
- **Misprints corrected by their sense,** held to the test: two corrections didn't pass and the print stays (h. 20, 1054), two kept doubts did and are corrected (h. 919, 1069). The owner agreed with every one.
- **Names.** h. 482, 967 and 25 stay as printed; h. 21's «حمزة بن عمرو», h. 1507's «سعيد بن زيد», h. 643's «أبو عامر الراهب» and h. 1368's «زيد بن سعنة» (al-Bayhaqi's Dala'il) are corrected from their sources.
- **Where the hadith takes al-Fahl's word, the commentary follows** ([matn.md](matn.md), rule 8): h. 1680, 618, 115 and 1814, and the terms that quote a changed word, with the printed term in `corrections`. Where the commentary explains the print's word and the hadith's source has it too, the hadith keeps it (the owner, on h. 21's «وثار»), and so does the term.
- **Cross-references.** Checking `see_ids` found the print's numbers slipping: 18 by one digit, corrected; 3 name only a chapter or a place, linked there; 5 name another hadith by more than a slip and are left out, so the reader isn't sent to the wrong one. The owner agreed (https://claude.ai/artifact/Q49J9rKp7LFRusSRVqBWmU).
- **Settled as the rounds decided:** h. 1413's «أفاد الحديث وما قبله» covers 1411 and 1412; h. 1750's covers 1749; h. 1729 and 1730 have no benefits; the 33 notes of uncertain dots and marks stand.
- **The database.** The owner's answers of 2026-11-28 (cross-references with their targets, corrections with the printed words, term links) were revised in schema 6 (2026-12-16): the database keeps a cross-reference's sentence only, the corrected text without the printed words, and no term links; `content/` still has all three.

## The third reading

The owner asked for the whole transcription to be reviewed when a newer model came out (Opus 5.6; read 2026-12-23): every page of the hadith, commentary, introductions and biographies was read again against the scan, beside its text, and every difference looked at enlarged.

- **How well it reads.** 220 errors were planted in the working copies (a dot, a letter, a vowel, a word dropped), without marking them: 213 were found (96.8%). Most of the misses were a single vowel of the matn or a dropped word, so a few slips of those kinds may be left.
- **Checks over the whole text,** beside the reading: every hamza at the start of a word, «ها» against «هما», «ه» against «ة», the notes that say a mark isn't printed, impossible combinations of marks, and words missing against the OCR.
- **The commentary:** 535 changes in 423 hadith, nearly all a hamza, a dot, a mark or a final letter. The ones that matter: h. 456's and h. 1339's missing blocks, the cross-references of h. 1176 and 1681, and the wrong number in h. 537's; more duals read as «ها»; misprints that were worn type, dropped; and new misprints recorded.
- **Its notes.** Each hadith changed has one note that starts "Third reading (2026-12-23)" and lists the changes. It stands where an older note says otherwise.
- **The other steps** have their own sections: [matn.md](matn.md), [narrators.md](narrators.md), [introductions.md](introductions.md).
- **The owner's answers** (2026-12-23; [the review page](https://claude.ai/artifact/8YzPz8Cnx1ZCX3kx7UGY14)): h. 1513 takes the dual «عنهما»; h. 713's «لتحصيل» is printed right, with a worn lam; h. 121's lost word stays «إيناس», a guess from its last letter; chapter 70's benefits (p. 512) go at the end of its introduction; the epilogue (p. 1296) stays out. Slips of sense in one word are corrected and recorded (h. 720, 945, 1884); the authors' own description of Lake Tiberias (h. 1810) stays as printed. The rest of the 26 stand as they were shown, but for those in the other steps' sections.
