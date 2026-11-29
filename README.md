# Riyad al-Salihin

A free, offline app for reading Imam al-Nawawi's *Riyad al-Salihin* (رياض الصالحين), one hadith per page. Each hadith comes with its word meanings and benefits from *Nuzhat al-Muttaqin* (نزهة المتقين شرح رياض الصالحين).

## Status

- **v1** (branch `master`, tag `v1.0.0`) is the Android app on [Google Play](https://play.google.com/store/apps/details?id=com.nad.riyadalsalheen), written in Kotlin with Jetpack Compose. Its text came from the database of an abandoned app, [com.zad.riyadhsalheen](https://play.google.com/store/apps/details?id=com.zad.riyadhsalheen). The audit showed that its commentary is an edited version of the book's (see [book_data/docs/audit.md](book_data/docs/audit.md)).
- **v2** (this branch, `v2`) is under way: the hadith text has been checked against the printed book (content step 4, done), the commentary is transcribed (step 5, done, with its follow-ups), and the app can be started on its database (`database/`), which has both. It has two goals:
  1. Replace the text with one checked against the printed book.
  2. Rebuild the app on the checked content, in Kotlin for Android as v1 is, with the fixes and new features below. The iPhone app is dropped for now (the owner's decision, 2026-11-28).

The plan is below. Until v2's app replaces it, v1's code stays in `v1/`.

## What the app shows

One hadith per page, in the book's order. Each hadith has three parts:

| Part | Source |
|---|---|
| **The hadith** (المتن): the narrator, the hadith, Nawawi's source line (e.g. «متفق عليه»), and his explanation of rare words where he gives one | *Riyad al-Salihin*, Imam Yahya ibn Sharaf al-Nawawi (d. 676 AH) |
| **Word meanings** (لغة الحديث) | *Nuzhat al-Muttaqin* |
| **Benefits** (أفاد الحديث), including any «تنبيه» note printed with them | *Nuzhat al-Muttaqin* |

Tapping a narrator's name in the hadith opens their biography, from the narrator biographies at the end of *Nuzhat al-Muttaqin*.

The book and chapter titles are shown above each hadith, as in v1. Where Nawawi opens a chapter with an introduction (verses of the Qur'an, with his lead-ins and notes around them, or words of his own), it has a page of its own before the chapter's first hadith, each verse with its surah and number (the owner's decision, 2026-11-29; content step 7). The verses' words come from a verified text of the Qur'an, never from the scan. Nothing else from the books goes into the app: none of Nuzhat's footnotes, and none of its commentary on the verses.

## Features

v2 keeps everything v1 does:

1. One hadith per page; swipe to the next or previous hadith
2. Tap the page for full-screen reading
3. Above each hadith: the book (كتاب) and chapter (باب) titles, the hadith number and a short title
4. Bookmarks, newest first, with the latest ones in the side menu; remove one or clear all, with a confirmation
5. Search the hadith text by word, ignoring tashkeel, or by hadith number
6. Browse by book and chapter
7. Font size (14–30), dark mode, and reopening at the last hadith read
8. Share a hadith as text
9. About screen with contact by email
10. Fully offline, with no account, ads or tracking

Fixes:

- **Theme setting: System, Light or Dark.** v1's toggle means "the opposite of the phone's setting", so with it on, the app turns light when the phone turns dark at night.
- **The Prophet's words stand out from the rest of the hadith.** v1 marks them, but its hadith font (Amiri) has no semi-bold, so they look the same as the Companion's words.
- **Sharing includes the hadith number.**

New:

- **Tap an explained word** in the hadith to see its meaning.
- **Tap a narrator's name** in the hadith to read their biography.
- **The chapter introductions**: a page before a chapter's first hadith with Nawawi's opening of the chapter (the verses he quotes, his lead-ins and notes), and the chapters that have an introduction but no hadith.

## Content

The printed book is the reference. Every word in the app is either confirmed by independent sources or checked on a zoomed scan of the page. Misprints in the book are never fixed silently: a correction is stored next to the printed text, with its reason. The app shows only the book's text: none of v1's commentary is kept (the owner's decision, 2026-10-16).

The content is checked in [book_data/](book_data/README.md), on the owner's Debian machine: its README has the sources, the steps and the tools, and `book_data/docs/` the method and rules of each step. `book_data/tools/build_db.py` builds the database the app reads from it, [database/riyad.db](database/README.md).

## The v2 app

- **Kotlin with Jetpack Compose, for Android only,** as v1 is (the owner's decision, 2026-11-28). The iPhone app, and the plan for React Native with Expo that was made for it, are dropped for now.
- **Android's own SQLite** reads the bundled database. It has no FTS5, so search doesn't use the database's FTS5 index ([database/README.md](database/README.md), "Search").
- **Arabic only, right to left,** with Amiri for the hadith text and Cairo for the interface, as in v1.
- **Room for tashkeel:** the marks above and below a line are clipped when the line height is too tight.

### The database

The app reads all its text from `database/riyad.db`, which [database/README.md](database/README.md) describes: its tables, the common queries, how search must simplify the query, and how to bundle it in the app. It holds every hadith with its text, its commentary and its narrators' biographies as the content now stands, so the app can be built while the content is finished. Each new build replaces the file.

**User data** (bookmarks, last hadith read, settings) is stored apart from the database, so content updates never touch it.

### Releasing

v2 replaces v1 on the same Google Play listing, so v1's users get it as an update, and the listing keeps its installs and ratings:

- **Same package and key:** package `com.nad.riyadalsalheen` and a `versionCode` above v1's. It is signed with v1's key, `v1/riyad_keystore.jks`, whose passwords are in `v1/local.properties` (not in git).
- **v1's saved data isn't carried over** (the owner's decision, 2026-10-25: no backward compatibility). v1's bookmarks, last hadith read and settings stay behind, so users who update start afresh: the release notes say so.
- **Careful release:** internal testers first, then a staged rollout. v1 stays on `master` (tag `v1.0.0`) to roll back to.

## Plan

The order is: make the content clean, then build the app, then ship. The app is built meanwhile from the database as the content stands, and the release waits for the content.

- [x] Create branch `v2` and write this plan
- [x] Tag the commit that is live on Google Play (it is tagged `v1.0.0`)
- [x] Move v1 into `v1/`, and get the book's PDF and OCR text
- [x] Content step 1: audit 30 hadith ([book_data/docs/audit.md](book_data/docs/audit.md))
- [x] Content step 2: convert the v1 database (`book_data/content/hadith/`)
- [x] Content step 3: number the hadith as printed ([book_data/docs/numbering.md](book_data/docs/numbering.md))
- [x] Content step 4: check the hadith text ([book_data/docs/matn.md](book_data/docs/matn.md); done on 2026-11-17. The review rounds checked all 1,898 hadith against the scan by 2026-11-13, and a second reading of every hadith checked their work and changed 174 ([book_data/docs/matn-review.md](book_data/docs/matn-review.md)). The book and chapter titles were read on the scan. The owner ruled that Riyad al-Salihin itself (al-Fahl's critical edition) settles what the print leaves in dispute, and that where the print stands alone against al-Fahl and v1 or sunnah.com it gives way: 239 hadith changed. Every short title is now a phrase of its hadith, and the speaker roles were checked against al-Fahl's «»)
- [x] Transcribe the commentary (content step 5; [book_data/docs/transcription.md](book_data/docs/transcription.md); done on 2026-11-27. After the pilot on the audit's 33 hadith (2026-11-18: one word misread in 1,800), 391 rounds transcribed all 1,898 hadith: 5,227 word meanings and 3,591 benefits, with 390 misprints recorded. Follow-ups, decided by the owner on 2026-11-28, come before the database gets the commentary: the print's «هما» ligature and toothless «سـ», which the rounds misread; the test for correcting a misprint by its sense; names corrected only from a named source; and the database's tables for cross-references, shared benefits and term links (transcription.md, "The result"). All are done (2026-11-28): the owner reviewed the first four on two review pages, and the database has the commentary, its terms linked to the hadith's text and its cross-references to the hadith they name ([database/README.md](database/README.md)))
- [x] Rule 8 revised (2026-11-28): wherever the print's words and al-Fahl's differ, the hadith's source decides (the collections), else the editions of Riyad al-Salihin by majority (the print, v1, sunnah.com, al-Fahl), a tie keeping the print; `tools/riyad.py weigh` applies it ([book_data/docs/matn.md](book_data/docs/matn.md), rule 8). The hadith text is done (2026-11-28): of the 264 fixes that morning's wider rule had applied, 129 stay (128 on the evidence, and h. 1814 as the owner chose) and 135 went back to the print; the 28 al-Fahl readings raised as slips keep the print's words. The owner reviewed the result (https://claude.ai/artifact/TUgL6AnFpLMN46StUgDNST) and agreed, once the source was confirmed to have al-Fahl's words where it outweighs the print, v1 and sunnah.com together. The book and chapter titles were weighed the same way (2026-11-28, `tools/titles.py weigh`): only the editions of Riyad speak to Nawawi's own words, and sunnah.com's data has no chapter headings, so Shu'ayb al-Arna'ut's edition (al-Risala, on al-Maktaba al-Shamila) is the fourth; 18 chapter titles and 2 book titles take the editions' words, among them book 20's «كتاب الاستغفار», so the app has 20 books again.
- [x] Transcribe the narrator biographies and link them to the hadith (content step 6; [book_data/docs/narrators.md](book_data/docs/narrators.md); done on 2026-11-29. 15 rounds transcribed the 323 entries of chapter 373 (p. 1297–1341) against the scan, with 97 misprints recorded, 18 of the names corrected afterwards from sources the rounds couldn't reach. `tools/narrator_links.py` linked every hadith's isnad to the biographies: 1,923 links in 1,893 hadith, 22 decided by hand. The database has them (schema 5). The owner reviewed the decisions on 2026-11-29 and agreed with all 61 in the first four groups (https://claude.ai/artifact/Wv471AttVQ2Sszzpxu4wZ8); at their word, two names the print gives short now have the missing word too)
- [ ] The chapter introductions (content step 7; [book_data/docs/introductions.md](book_data/docs/introductions.md); decided on 2026-11-29). Nawawi's text before each chapter's first hadith: the verses he quotes, his lead-ins and notes, and his own opening words where he gives them; the verses' words from a verified Qur'an text and only their span read on the scan. The pilot on chapters 1–10 is done (2026-11-29): 41 verses, all matched word for word to Tanzil's text by `tools/introductions.py`; reviewed by the owner the same day (https://claude.ai/artifact/VWdkTbV6oufixbaENuKJ11): the verses in the dictation script, as the print sets them. Round 2, chapters 11–20, is done and reviewed (https://claude.ai/artifact/ToZtdHU6YJDazmZJ9H5YpF): «وأما الأحاديث» is kept, and where the print quotes more of a verse than the editions, its quotation stands. Round 3, chapters 21–30, is done and reviewed (https://claude.ai/artifact/R3jLKVDZ9dxAHhkqHhF4s4). Round 4, chapters 31–40, is done and reviewed (https://claude.ai/artifact/6z6Vvh2Vg6S7dFT1DMjx8m). Round 5, chapters 41–50, is done and reviewed (https://claude.ai/artifact/UB3fBZVvyxGbn3Hovg2ijr). Chapters 51–372 were done in one go the same day (180 chapters with an introduction in all) and reviewed (https://claude.ai/artifact/Ttts2uawijFCPZh7GwRA9P): every decision agreed. The database (schema 6) follows
- [x] Owner review of the questions the checks couldn't settle (content step 8; closed on 2026-11-29: each step put its open questions to the owner on its own review page, and all of them are answered)

The app:

- [x] Move the content pipeline into `book_data/`, so the repository's root is the app's (2026-10-25)
- [x] Write the build script that turns the content into the app's database, `book_data/tools/build_db.py`: a first build for the app to start on (2026-10-25). The commentary is in it since 2026-11-28 (schema 4), the narrator biographies and their links to the hadith since 2026-11-29 (schema 5).
- [ ] Build the v2 app in Kotlin, with v1's features, the fixes, tap-a-word, tap-a-narrator and the chapter introductions
- [ ] Release v2 on Google Play, once the content is done. It isn't released with v1's commentary, which is an edited version of the book's (the owner's decision, 2026-10-16).

## Repository layout

```
book_data/   the content: the checked text of the book, the tools that check it and the docs of each step (book_data/README.md)
database/    the SQLite database the app reads, built from book_data/content/ (database/README.md)
v1/          the v1 Android app (Kotlin, Jetpack Compose), kept for reference until v2 ships; v1's database is an input to the content
CLAUDE.md    what a Claude Code session working here needs to know (book_data/CLAUDE.md for the content)
```

v2's app carries on v1's code (the owner's decision, 2026-11-28), once the content is done: until then, `v1/` isn't changed. v1 itself stays on `master` and the `v1.0.0` tag.

## Building v1

You need Android Studio Ladybug or newer, JDK 11 and Android SDK 36. Open `v1/` as the project, and put `local.properties` (SDK path and signing settings) in `v1/`.

```sh
cd v1
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests
```

## Contributing

Before starting on something, open an issue to say what you'd like to work on. Keep scans, page images and other downloads in `book_data/.cache/`, never in git. Decisions go in git: under `book_data/content/`, or in `book_data/docs/` with their reasons. `CLAUDE.md` gives Claude Code what it needs to work here.

## Credits and license

- *Riyad al-Salihin*, Imam Yahya ibn Sharaf al-Nawawi (d. 676 AH)
- Word meanings and benefits: *Nuzhat al-Muttaqin Sharh Riyad al-Salihin* by Dr. Mustafa Said al-Khin, Dr. Mustafa al-Bugha, Muhyiddin Mistu, Ali al-Sharbaji and Muhammad Amin Lutfi (Mu'assasat al-Risala)
- Page scans and OCR text: [aljam3.com](https://aljam3.com)
- Text of the Qur'an in the chapter introductions: [Tanzil](https://tanzil.net)
- Cross-checks: [sunnah.com](https://sunnah.com) (through hadith-json) and [hadith-api](https://github.com/fawazahmed0/hadith-api) (public domain, Unlicense)

The MIT License (see [LICENSE](LICENSE)) covers the code only. The text of *Nuzhat al-Muttaqin* belongs to its authors and publisher.

Developed by [Nader Hegazy](https://nadernour.github.io/).
