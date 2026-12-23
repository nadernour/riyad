# Step 7: the chapter introductions

A chapter's introduction is Nawawi's text between its heading and its first hadith: most often a lead-in («قال الله تعالى:»), the verse or the part of it he quotes, and at times a note of his own; a few open with words of his own («اعلم أن …», chapter 53). v2 shows them on a page of their own before the chapter's first hadith (the owner's decision, 2026-11-29, reversing the earlier "no chapter introductions or verses"). Done for the whole book and reviewed on 2026-11-29: 181 chapters have one, 992 pieces, 438 of them verses; the others print their first hadith straight after the heading. In the database since schema 6 (`intro_pieces`). How the rounds were run is in git at commit `f327d67`.

## What is taken

Everything Nawawi prints between a chapter's heading and its first hadith:

- **His lead-ins, notes and opening words**, read on the scan. The lead-in formulas are written alike everywhere, fully marked («قَالَ اللهُ تَعَالَى:», «وَقَالَ تَعَالَى:»); his other words keep the print's marks, read on a zoom, with a plain alif for the wasla, as in the hadith text. Spelling and punctuation are the print's, with no space before a comma or colon.
- **The verses he quotes**, only the words he quotes, and **their references** (surah and verse), which the print gives in footnotes and al-Fahl in brackets. The app shows each verse's reference.
- **«وَأَمَّا الْأَحَادِيثُ:»**, which closes the verses of some chapters, printed after the first hadith's number: the hadith text leaves it out with the ordinal, so it ends the introduction, as al-Fahl sets it. The owner left it out on the pilot's review, then took it back on round 2's (2026-11-29): it is kept everywhere. Where Nawawi says more («وأما الأحاديث فمنها:»), or points to a hadith (chapter 9's «ومن الأحاديث الحديث السابق …»), his words are taken as printed.
- **The chapters with no numbered hadith** (9, 70, 126, 202, 265) come into the content with their introductions, so the app can show them.
- **Where the introduction ends:** where the print numbers a pointer or a sentence as the first hadith (203, 261, 96), the hadith text has it and the introduction stops before it. A sentence explaining the heading printed after it in body type (99, 267) is the introduction (the owner agreed, 2026-11-29).

Left out: Nuzhat's footnotes on the verses beyond the reference (the owner decided against taking them later, 2026-11-29), and Nuzhat's «أفادت الآيات», the commentary's benefits of the verses. Chapter 70 is the exception: it has no hadith to hold its benefits, so they end its introduction, after a line saying whose they are (the owner's decision, 2026-12-23).

## Where the witnesses differ

The witnesses are the print, al-Fahl's edition and al-Arna'ut's (sunnah.com's data has no introductions). Nawawi's words, and how much of a verse he quotes, follow them **by majority, a tie keeping the print**, as the titles do (rule 8 in [matn.md](matn.md)). One exception: **where the print quotes more of a verse than the editions, its quotation stands** (chapter 3's «وَرَابِطُوا», which its commentary explains; chapter 16's al-Nisa 59, the owner on round 2's review). An edition that quotes more than the print doesn't win by it: the majority decides (al-Hijr 94 in chapter 23, the owner on round 3's review). A reference is the editors' footnote, not Nawawi's: the print's stands where the verse it names has the words (they can recur: «وعلى الله فليتوكل المؤمنون» is in seven verses), else the verse that has them, recorded as a correction of the print.

## The verse text is never read off the scan

A verse's words come from a verified text of the Qur'an (Hafs), copied verbatim. The scan, the OCR and the editions settle only **which** words Nawawi quotes: `tools/introductions.py` matches each quotation letter by letter to the verified text and finds its exact span, and `introductions.py check` confirms every verse's text is the Qur'an's words over its span. Where the print's words differ from the Qur'an's, it is a misprint (or another reading): it is recorded, and the app shows the Qur'an's.

- **The script is the dictation script** (the owner's choice, 2026-11-29): the Qur'an's spelling in the standard script with full marks, as the print sets the verses and as the verses inside the hadith are written. The Uthmani script was the other choice; the tool can still map a span to it.
- **The source is Tanzil** ([tanzil.net](https://tanzil.net), the "simple" text, version 1.1, with pause marks), downloaded into `.cache/quran/`. Its terms: the text is copied verbatim, and an app that uses it names Tanzil and links to tanzil.net; the owner chose to name it in the README's credits (2026-11-29). The basmala at the head of verse 1 and the hizb sign «۞» are taken off, since neither is the verse's words; a pause mark goes with the word before it, and is dropped after a quotation's last word. The surahs' names come from Tanzil's metadata.

## Format

`content/introductions.json`, by chapter number: the chapter's `page`, its `pieces` in printed order, each `{"lead": "…"}` (Nawawi's words) or `{"verse": {"surah": 3, "from": [200, 1], "to": [200, 6]}, "text": "…"}` (a quotation by its first and last word, as verse and word, and its text as the Qur'an gives it), and its `corrections` (printed, correction, reason; 39 in all) and `notes`.

## The decisions

Every difference among the print, al-Fahl and al-Arna'ut was settled by the rules above and recorded in the chapter's `corrections` or `notes`. Each round's review page is sorted by priority, and the owner agreed with every decision except those named above:

| Chapters | Pieces | Review |
|---|---|---|
| 1–10, the pilot | 98 | https://claude.ai/artifact/VWdkTbV6oufixbaENuKJ11 |
| 11–20 | 94 | https://claude.ai/artifact/ToZtdHU6YJDazmZJ9H5YpF |
| 21–30 | 59 | https://claude.ai/artifact/R3jLKVDZ9dxAHhkqHhF4s4 |
| 31–40 | 53 | https://claude.ai/artifact/6z6Vvh2Vg6S7dFT1DMjx8m |
| 41–50 | 52 | https://claude.ai/artifact/UB3fBZVvyxGbn3Hovg2ijr |
| 51–372, in one go at the owner's request | 631 | https://claude.ai/artifact/Ttts2uawijFCPZh7GwRA9P (`ROUNDS[6]` in the tool) |

What they settled, in kind:

- **The print gives way to both editions** in 23 places of Nawawi's words: a lead-in («وَقَالَ:» for «وَقَالَ تَعَالَى:»), a word of his paragraphs («كَانَ» for «كَانَتْ», chapter 2), a closing sentence the print lacks (217), and «الآية» or «الآيات» that only the print adds.
- **References**: the print's footnote misprints are corrected (the wrong verse or surah, in 10 chapters); where it names one of two verses with the same words, it stands.
- **The print's spelling of a verse** differs from the Qur'an's in six places («بن مريم» for «ابن مريم», «أن لا» for «ألا»): recorded, and the app shows the Qur'an's.
- **Nawawi's own paragraphs** are taken whole and fully marked from the print: on repentance (2), hope and fear (53), mixing with people (70), weeping for the dead (153), the funeral prayer (157), guarding the tongue (254), when backbiting (256) and lying (261) are permitted, the cursing in the hadith (265), talk after the night prayer (334).

**The third reading** (2026-12-23; [transcription.md](transcription.md)): chapter 230's introduction had been passed over, and is added; the lead-in of chapter 296 and «إليهما» in chapter 265 go back to the print, which one edition also has; four words the print has otherwise are recorded (87, 126, 256, 267), but chapter 230 keeps the print's «في أيام البيض» against both editions (the owner's choice), and two marks fixed (256).
