# Step 7: the chapter introductions

A chapter's introduction is Nawawi's text between its heading and its first hadith. Most open with verses of the Qur'an: a lead-in («قال الله تعالى:», «وقال تعالى:»), the verse or the part of it he quotes, and at times a note of his own after them («والآيات في الأمر بالصبر وبيان فضله كثيرة معروفة»). A few open with words of his own instead («اعلم أن …», chapter 53). v2 shows the introductions, on a page of their own before the chapter's first hadith (the owner's decision, 2026-11-29, reversing the earlier "no chapter introductions or verses"). Until now they were left out: step 5 didn't transcribe them, and the chapters that have an introduction but no numbered hadith aren't in the content ([numbering.md](numbering.md), "Chapters v1 lacks").

Status: done for the whole book and reviewed (2026-11-29). The pilot on chapters 1–10 and rounds 2–5 (chapters 11–50) were each reviewed the same day; the owner then asked for the rest in one go, its questions on one page ("Chapters 51–372"). 180 chapters have an introduction (991 pieces); the others print their first hadith straight after the heading, or (109, 165, 168, 207, 239, 305, 328) only run their heading on in the editions. In the database since schema 6 (`intro_pieces`, 2026-12-17); still to come: the app.

## What is taken

Everything Nawawi prints between a chapter's heading and its first hadith:

- **His lead-ins, notes and opening words**, read on the scan. The lead-in formulas are written alike everywhere, fully marked («قَالَ اللهُ تَعَالَى:», «وَقَالَ تَعَالَى:»), whatever marks the print sets on them; his other words keep the print's marks, read on a zoom, with a plain alif for the wasla, as in the hadith text. Spelling and punctuation are the print's, without a space before a comma or colon.
- **The verses he quotes**, only the words he quotes: he often gives part of a verse.
- **Their references** (surah and verse), which the print gives in footnotes («(١) آل عمران / ٢٠٠») and al-Fahl in brackets («[آل عمران: ٢٠٠]»). The app shows each verse's reference.

- **«وَأَمَّا الْأَحَادِيثُ:»**, which closes the verses of some chapters, printed after the first hadith's number («١/٥٤ وأما الأحاديث فالأول عن …»): the hadith text leaves it out with the ordinal, so it ends the introduction, as al-Fahl sets it. Where Nawawi says more («وأما الأحاديث فكثيرة جدا، وهي غير منحصرة، فنذكر طرفا منها», chapter 13; «وأما الأحاديث فمنها:», chapter 15), his words are taken as printed. So is a sentence that points to a hadith (chapter 9's «ومن الأحاديث الحديث السابق …», 17's «وفيه من الأحاديث حديث أبي هريرة …»). The owner left «وأما الأحاديث» out on the pilot's review, then took it back on round 2's (2026-11-29): it is kept everywhere.

Left out: Nuzhat's footnotes on the verses beyond the reference (the word explanations it prints there, e.g. on «اصبروا» in chapter 3). The owner decided against taking them as a later step (2026-11-29).

And Nuzhat's «أفادت الآيات» after some introductions (chapter 6), the commentary's benefits of the verses.

The chapters with an introduction but no numbered hadith (9, and whatever 70, 126 and 265 print) come into the content, so the app can show them; their hadith stay none.

## Where the witnesses differ

The witnesses are the print, al-Fahl's edition and al-Arna'ut's (sunnah.com's data has no introductions). Nawawi's words, and how much of a verse he quotes, follow them **by majority, a tie keeping the print**, as the book and chapter titles do (rule 8 in [matn.md](matn.md)). One exception: **where the print quotes more of a verse than the editions, its quotation stands** (chapter 3's «وَرَابِطُوا», which its commentary explains, as rule 8 keeps such a word in a hadith; chapter 16's al-Nisa 59 to «وَالْيَوْمِ الْآخِرِ», by the owner on round 2's review, 2026-11-29). The words are the Qur'an's either way. An edition that quotes more than the print doesn't win by it: the majority decides (al-Hijr 94 in chapter 23, the owner on round 3's review). A reference is the editors' footnote, not Nawawi's: the print's stands where the verse it names has the words (they can recur: «وعلى الله فليتوكل المؤمنون» is in seven verses), else the verse that has them, recorded as a correction of the print.

## The verse text is never read off the scan

A verse's words come from a verified text of the Qur'an (Hafs), copied verbatim, never from the OCR or a reading of the scan. The scan, the OCR and al-Fahl only settle **which** words Nawawi quotes: the surah, the verses, and where the quotation starts and ends within them. A tool matches each quotation, letter by letter (`arabic.normalize_word`), to the verified text and finds its exact span; the print's and al-Fahl's references are two witnesses to check it by. Where the print's words differ from the Qur'an's, it is a misprint (or Nawawi quoting another reading): it is recorded, with the printed words, and the app shows the Qur'an's.

**The script is the dictation script** (the owner's choice on the pilot's review, 2026-11-29): the Qur'an's spelling in the standard script with full marks, Tanzil's "simple" text, which is how the print sets the verses and how the verses inside the hadith are written, shown in Amiri like the hadith text. The Uthmani script of the mushaf, in Amiri Quran, was the other choice; the tool can still map a span to it (`uthmani_words`).

**The source is Tanzil** ([tanzil.net](https://tanzil.net), "simple" and "uthmani" texts, version 1.1, with pause marks), downloaded by `tools/introductions.py` into `.cache/quran/`. Its terms: the text is copied verbatim, never changed; an app that uses it names Tanzil as its source and links to tanzil.net. The owner chose to name it in the README's credits (2026-11-29). Tanzil writes the basmala at the head of verse 1 of each surah but al-Fatiha and al-Tawba, and the hizb sign «۞» at the head of some verses: the tool takes both off, since neither is the verse's words, and a pause mark goes with the word before it, dropped after a quotation's last word. The Uthmani text splits some words otherwise («يَـٰٓأَيُّهَا» for «يَا أَيُّهَا»), so its span is found by matching the letters of the two texts.

## Format

`content/introductions.json`, by chapter number: the chapter's pieces in printed order, each one of

- `{"lead": "وقال تعالى:"}`: Nawawi's words (a lead-in, a note, an opening paragraph), as printed;
- `{"verse": {"surah": 3, "from": [200, 1], "to": [200, 6]}, "text": "…"}`: a quotation, by surah, its first and last word (verse, word), and its text as the verified Qur'an gives it;

with the chapter's `page`, any `corrections` (the printed words, the reading and the reason) and `notes`, as elsewhere. A tool checks that every `text` is the verified text's words over its span.

The database gets them in a new table (schema 6), and the chapters with no hadith in `chapters`; the hadith and their numbers don't change, so bookmarks don't either.

## In the app

The chapter's page comes before its first hadith as the reader swipes: the book and chapter titles, then the pieces in order, each verse in «﴿ ﴾» with its reference. Browsing by chapter opens it. A chapter with no introduction has no such page. Search stays on the hadith text, as the owner decided (2026-10-17).

## The tool

```sh
.venv/bin/python tools/introductions.py show 3 9     # the editions' introductions, the print's OCR, each quotation matched to the Qur'an
.venv/bin/python tools/introductions.py draft 51 52  # al-Fahl's pieces as content, al-Arna'ut's differences, misprinted footnotes and print-only words, to read the scan by
.venv/bin/python tools/introductions.py find WORDS   # where some words are in the Qur'an
.venv/bin/python tools/introductions.py check        # every verse in content/introductions.json is the Qur'an's words over its span
.venv/bin/python tools/introductions.py review 2     # a round's review page: its items and scan crops (ROUNDS in the tool)
```

`show` is the draft a chapter is read by: both editions' introductions cut into lead-ins and quotations, each quotation's span in the Qur'an with the editions' references, and the print's OCR from the heading to the first hadith. Only the lead-ins, the extent of each quotation and the references are then read on the scan.

## The pilot (2026-11-29)

Chapters 1–10, read in one session on the scan against `show`'s draft: 98 pieces, 41 verses, every one of them found in the Qur'an word for word (`check` passes). Chapter 2 opens with a paragraph of Nawawi's on repentance's conditions before its verses, and chapter 9, which has no hadith, ends by pointing to hadith 66.

What the witnesses differ on, and how it was settled:

- «وَأَمَّا الْأَحَادِيثُ:» ends chapters 4, 5, 6, 7 and 10 (left out on the owner's review, then restored on round 2's);
- the print gives way to both editions three times: chapter 2's «وَإِنْ كَانَ» twice («كَانَتْ», the sin being the subject), and chapter 3's «وَقَالَ:» (they have «وَقَالَ تَعَالَى:»);
- the print is kept where one edition differs: Hud 3 from «اسْتَغْفِرُوا» (al-Fahl adds «وَأَنِ»), Fussilat 30–32 in full (al-Arna'ut stops at «نحن»), chapter 9's «وَمِنَ الْأَحَادِيثِ الْحَدِيثُ السَّابِقُ …» (al-Fahl lacks it), chapter 6's «وَقَالَ تَعَالَى» (al-Arna'ut adds «الله»);
- «وَرَابِطُوا» is kept against both editions (the exception above);
- references: the print's al-Anfal 3 is a misprint for 2; Al Imran 160 is kept for «وعلى الله فليتوكل المؤمنون» (the editions give Ibrahim 11); al-Fahl's al-Shu'ara' 219–220 and Al Imran 6 are its slips (218–219, 5);
- the print's spelling of a verse differs from the Qur'an's twice (al-Nur 31's «أيها» for «أَيُّهَ», al-Hadid 4's «أينما» for «أَيْنَ مَا»): the app shows the Qur'an's.

**The cost.** The editions agree with each other and with the print nearly everywhere, so most of the reading is confirming `show`'s draft on a page view at 100 dpi; zooms were needed only for Nawawi's own paragraph (chapter 2) and a footnote. A round of about ten chapters fits one session at high effort. The book has 372 chapters; the pilot's rough count of the OCR put about 120 with an introduction, but the editions, counted after round 4 (`edition_intros` with a verse or words of Nawawi's), give 189: 149 after chapter 40, some 15 rounds of ten.

**The owner's review** (https://claude.ai/artifact/VWdkTbV6oufixbaENuKJ11, its answers in the page's `verdicts` collection): the dictation script, and agreement with every decision above but «وأما الأحاديث», which it left out; round 2's review put it back.

## Running a round

A round takes about ten chapters in book order, from the first chapter not yet in `content/introductions.json`:

1. `tools/introductions.py draft N …` for the round's chapters (`show` for the full detail): al-Fahl's pieces with each verse's span, written to `.cache/introductions-draft.json`, and what to check. A span from a quotation that matched below 1.0 is checked word by word: two dropped a verse's last word («مسئولا»).
2. Each chapter's introduction read on the scan (`tools/render_pages.py`, `tools/zoom.py` for Nawawi's own words and the footnotes): the lead-ins with the print's marks, where each quotation starts and ends, and its reference. Every difference among the print, al-Fahl and al-Arna'ut is settled by the rules above and goes to the chapter's `corrections` or `notes`.
3. The chapter written to `content/introductions.json`, each verse's `text` taken from the tool's span, never typed.
4. `tools/introductions.py check` passes.

The decisions are Claude's and applied, as in the earlier steps; a round's review page for the owner (as the pilot's, sorted by priority) is made only for what the rules above don't settle. A chapter with no introduction gets no entry. The page is made by `review N` from the round's entry in the tool's `ROUNDS` (its decisions and the crops of each introduction, found by eye on a page view and checked on the crops).

## Round 2 (2026-11-29)

Chapters 11–20, one session at high effort: 94 pieces, 40 verses, all found in the Qur'an word for word. Chapter 12 has Nawawi's own paragraph on the verse (the readings of «أولم نعمركم» and «النذير»), taken whole, and chapter 17 ends by pointing to hadith 157. Settled by the rules:

- the print gives way to both editions: chapter 11's «وقال سبحانه وتعالى» and 12's «قال تعالى» (theirs «وقال تعالى», «قال الله تعالى»), and the mark of chapter 12's «أَوَلَمْ» where Nawawi restates the verse (the print's «أَوْ لَمْ»);
- the print is kept against both editions on al-Nisa 59 in chapter 16, quoted to «واليوم الآخر» where they stop at «والرسول» (the owner, on the review; the exception above);
- the print is kept where one edition differs: al-Muzzammil 20 to «أجرا» (11), al-Shura 52–53 to «صراط الله» (16);
- references: chapter 20's footnote gives al-Hajj 76 (no such words; 67 has them) beside al-Qasas 87, which the editions give and is kept, and al-Naml 125 for al-Nahl 125;
- the print's «بن مريم» for the Qur'an's «ابن مريم» (al-Hadid 27, chapter 15).

The print's OCR missed some headings (the other digit set, no dash), which the tool now reads. **The owner's review** (https://claude.ai/artifact/ToZtdHU6YJDazmZJ9H5YpF, its `verdicts` collection): «وأما الأحاديث» kept everywhere, the pilot's chapters too, and al-Nisa 59 as the print quotes it; every other decision agreed. After it: 196 pieces in 20 chapters.

## Round 3 (2026-11-29)

Chapters 21–30: 59 pieces, 27 verses, all found in the Qur'an word for word. Chapter 21 ends with al-Shafi'i's words on al-Asr, as Nawawi reports them, and chapter 26 by pointing to hadith 111, unnumbered. Settled by the rules:

- the print gives way to both editions: chapter 21's «أَنَّ النَّاسَ» (theirs «إنّ») and chapter 30's «قال تعالى» (theirs «قال الله تعالى»);
- the print is kept where one edition differs: al-Hijr 94 to «تؤمر» (23; al-Arna'ut goes on to «وأعرض عن المشركين»), al-A'raf 165 from «أنجينا» (23; al-Fahl's «فأنجينا»), Ghafir 18 to «يطاع» (26);
- the print's «بن مريم» for the Qur'an's «ابن مريم» (al-Ma'ida 78, chapter 23).

**The owner's review** (https://claude.ai/artifact/R3jLKVDZ9dxAHhkqHhF4s4, its `verdicts` collection) agreed with every decision, al-Hijr 94 among them: an edition quoting more of a verse than the print is outvoted like any other difference.

## Round 4 (2026-11-29)

Chapters 31–40: 53 pieces, 26 verses, all found in the Qur'an word for word; most chapters are verses only. Chapter 35 ends by pointing to hadith 278 (Amr ibn al-Ahwas's, in chapter 34), unnumbered. Settled by the rules:

- the print gives way to both editions on chapter 40's «الآية» after al-Ra'd 21, which they don't have;
- references: chapter 36's footnote gives al-Baqara 223 for 233; al-Fahl's al-Ma'un 6 (chapter 33) is its slip;
- the print's «أن لا تعبدوا» for the Qur'an's «ألا تعبدوا» (al-Isra 23, chapter 40).

The tool's reading of al-Arna'ut missed chapter 38's heading; its text there, read in the download, has the print's two verses. Nothing was open for the owner. **The owner's review** (https://claude.ai/artifact/6z6Vvh2Vg6S7dFT1DMjx8m, its `verdicts` collection) agreed with all three decisions.

## Round 5 (2026-11-29)

Chapters 41–50: 52 pieces, 24 verses, all found in the Qur'an word for word. Chapter 42 has no introduction (its first hadith follows the heading), so it has no entry. Chapter 46 has «إلى آخر السورة» after al-Fath 29, chapter 45 «إلى قوله تعالى» between two verses of al-Kahf, chapter 48 a paragraph pointing to hadith 387, 262 and 263, and chapter 50 Nawawi's closing on the verses and the hadith. Settled by the rules:

- the print gives way to both editions on chapter 50's «الآيات» after al-Rahman 46 (as chapter 40's «الآية»);
- the print is kept where one edition differs: al-Fath 29 to «بينهم» (46; al-Arna'ut stops at «رحماء»);
- references: chapter 41's footnote gives Muhammad 21–22 for 22–23;
- the print's «تبوّؤوا» for the Qur'an's «تبوّءوا» (al-Hashr 9, chapter 46).

Nothing was open. **The owner's review** (https://claude.ai/artifact/UB3fBZVvyxGbn3Hovg2ijr, its `verdicts` collection) agreed with all three decisions. The owner then asked for the rest of the book in one go, its questions gathered on one review page at the end (2026-11-29).

## Chapters 51–372 (2026-11-29)

Read in one go at the owner's request, from `draft`'s output, every introduction on a page view of the scan (zooms where marks or digits were doubtful): 131 chapters, 631 pieces. The decisions follow the rules above; what they don't settle went to the review page as a question.

- **Nawawi's own paragraphs**, taken whole and fully marked from the print: on hope and fear (53), mixing with people (70, a chapter with no hadith), the funeral prayer (157), weeping for the dead (153), guarding the tongue (254), the six reasons backbiting is permitted (256), when lying is permitted (261), the cursing in the hadith (265), talk after the night prayer (334). Pointers to earlier hadith are kept, as before (77, 107, 114, 120, 177, 201, 258, 270, 304, and 126 and 202, chapters with no hadith of their own).
- **The print gives way to both editions** on Nawawi's words 13 times: lead-ins (55, 71, 76, 87, 296), words of his paragraphs (53, 153, 157, 256), a closing sentence the print lacks (217), and «الآية»/«الآيتين» the print alone adds (253, 259, 287, 288, 296).
- **Kept against both editions**: Al Imran 134 to «المحسنين» (73), the print quoting more of the verse. Where the editions quote more than the print (Muhammad 19 in 371), the majority stands.
- **References**: the print's footnote misprints corrected in 54, 75, 76, 212, 263, 282 (and 41 before); where it names one of two verses with the same words (al-A'raf 34 for al-Nahl 61 in 65, al-A'raf 200 for Fussilat 36 in 369, Al Imran 30 for 28 in 368), it stands.
- **Where the introduction ends**: where the print numbers a pointer or a sentence as the first hadith (203, 261's «أم كلثوم …», 96's «وأما الأحاديث فمنها حديث زيد …»), the hadith text has it and the introduction stops before it.
- **Open**: chapters 99 and 267 print a sentence explaining the heading («كالوضوء والغسل …», «وهي التحذير من الاقتداء به …») after it in body type; the settled titles end before it. It is taken as the introduction, the question put to the owner, who agreed.

**The owner's review** (https://claude.ai/artifact/Ttts2uawijFCPZh7GwRA9P, its `verdicts` collection; `ROUNDS[6]` in the tool) agreed with all 23 items, the two open questions among them: the sentences after the headings of 99 and 267 are the introduction. Nothing changed.

