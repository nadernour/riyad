# Riyad al-Salihin

A free, offline Android app for reading Imam al-Nawawi's *Riyad al-Salihin* (رياض الصالحين), one hadith per page, with the word meanings and benefits of *Nuzhat al-Muttaqin* (نزهة المتقين). v1 is live on [Google Play](https://play.google.com/store/apps/details?id=com.nad.riyadalsalheen) (branch `master`, tag `v1.0.0`); v2 is built on this branch, `v2`.

## Plan

- [x] **The content** ([book_data/](book_data/README.md)): the hadith text, commentary, narrator biographies and chapter introductions, all checked against the printed book and reviewed by the owner (2026-11-29).
- [x] **The database, schema 6** ([book_data/docs/database.md](book_data/docs/database.md)): reviewed table by table with the owner (2026-12-16), built and tested (`book_data/tests/test_db.py`, 2026-12-17).
- [ ] **The app** ([android/](android/README.md)): v1's project, code and design, upgraded into v2.
  - Groundwork (2026-12-19): the build upgraded, v1's screens taken as a baseline, the emulator tests written against v1, the upgrade test from v1 and the release run.
  - Switched to `riyad.db` (2026-12-19): the reading order with the chapter introductions, the text in its pieces, the commentary and the narrators, search through `simplify`. The new pages' look awaits the owner's review.
  - v1's saved settings carried over (2026-12-19): the last hadith read and the bookmarks mapped to the book's numbers through `v1_ids`, once, by the settings upgrade (`app_version`).
  - Next, each in a commit of its own so its diff stays readable: rename `NavigationScreen` to `ChaptersScreen`, and `RiyadSalheenRepository` to a name still to be chosen.
- [ ] **The release**: internal testers, then a staged rollout.
- [ ] **Tidy the .md files**: `CLAUDE.md` made concise, with only what is needed; points of this README that belong in `CLAUDE.md` or a small skill moved there (such as the review workflow: a batch of changes, questions, a review, the next round); what the code shows dropped (such as the app's design, and the line on v1's saved data).

## The app

- **The same listing:** package `com.nad.riyadalsalheen`, signed with v1's key (`riyad_keystore.jks`, passwords in `local.properties`, not in git), so v1's users get v2 as an update; its version is set once, as `appVersion` in `android/app/build.gradle.kts` (2.0.0), and its `versionCode`, computed from it (20000), is above v1's 1 (2026-12-19).
- **v1's saved data carries over:** font size, theme (v1's switch mapped to System, Light or Dark), bookmarks and the last hadith read, their v1 ids mapped to the book's numbers through `old_id` in `book_data/content/hadith/`.
- **Small download, many devices:** any part of the stack can change if that makes the download smaller or lets the app run on more devices.
- **Arabic only, right to left:** Amiri for the text, Cairo for the interface, with line height enough for the tashkeel.

**Features.** Everything v1 does: one hadith per page with swiping, full-screen reading, book and chapter titles above each hadith, bookmarks, search by word (ignoring tashkeel) or number, browsing by book and chapter, font size, dark mode, reopening at the last page read, sharing, an About screen.

**New:** the narrator's biography, in a section at the end of the page; a page for each chapter's introduction (Nawawi's lead-ins and the verses he quotes, with surah and verse), before its first hadith.

**Fixes** (those marked † are `@V2Target` tests, reported as not met until v2 passes them: see [android/](android/README.md)):

- A System/Light/Dark theme setting.
- The Prophet's words set apart.
- The hadith number in shared text.
- Opening one bookmark after another no longer stacks pages for Back to go through.
- Search ignores tashkeel in the word typed too. †
- Back with the menu open closes the menu, not the app (found on 2026-12-17). †
- On tablets, lines short enough to read (found on 2026-12-17). †
- On older Android, no text under the navigation bar (found on 2026-12-17, on Android 6.0 and 7). †
- The hadith page can be read by screen readers such as TalkBack: v1 covers it with its own touch layer, which hides it from accessibility (found on 2026-12-19). †

**What it shows** is only the book's text: none of v1's commentary, and none of *Nuzhat*'s footnotes on the verses. Search covers the hadith text only.

## Decisions

The owner's, with their dates; any can be revisited.

- Bookmarks and the last page read are saved, as in v1, as one comma-separated text: a hadith by its number, a chapter's introduction as `c` and the chapter's number (`"87,c9,12"`), so every page, introductions too, can be bookmarked; never by a page's position in `pages`, which a rebuild can shift (2026-12-16).
- Android 7.0 and up (`minSdk` 24), as v1, with every library at its latest: their latest versions need Android 7, and Android 6.0, tried on 2026-12-17, would have held them at their September 2026 versions (2026-12-18).
- Build changes follow the official docs and release notes; the build uses Android Studio's own Java (2026-12-18).
- Tests are instrumented tests only, run on the emulators (2026-12-18).
- Back: swiping adds no step; a search result opens on top of the page, so Back returns to the results, then to the page before; bookmarks (the menu's and the screen's) and the chapters move the page itself, so Back then leaves the app (2026-12-19).
- The database is built into `book_data/output/`, not in git; the app keeps its own copy, committed, under v1's name, and its version in the code, 2 now, is raised by hand with each new copy (2026-12-19).
- The release run tests the exact APK uploaded to Play, through AGP's experimental self-instrumenting setting, from Google's Macrobenchmark template and not in the docs; if an AGP upgrade drops it, the documented route is a copy of the release build signed with the debug key (2026-12-19).

## Wishlist

Dropped for now, possible later; the content already holds what they need:

- Tap an explained word in the hadith to see its meaning.
- Cross-references as links: "explained at hadith N" opens hadith N (the targets are `see` in `book_data/content/commentary/`).

## Repository layout

```
book_data/   the content, the tools that check it, each step's rules (book_data/docs/), and the app's database they build
android/     the Android app: v1's project, being upgraded into v2, its tests and tools (android/README.md; ios/ may follow)
CLAUDE.md    what a Claude Code session needs to know
```

## Credits and license

- *Riyad al-Salihin*, Imam Yahya ibn Sharaf al-Nawawi (d. 676 AH)
- Word meanings, benefits and narrator biographies: *Nuzhat al-Muttaqin Sharh Riyad al-Salihin* by Dr. Mustafa Said al-Khin, Dr. Mustafa al-Bugha, Muhyiddin Mistu, Ali al-Sharbaji and Muhammad Amin Lutfi (Mu'assasat al-Risala)
- Page scans and OCR text: [aljam3.com](https://aljam3.com)
- Text of the Qur'an in the chapter introductions: [Tanzil](https://tanzil.net)
- Cross-checks: [sunnah.com](https://sunnah.com) (through hadith-json) and [hadith-api](https://github.com/fawazahmed0/hadith-api) (public domain, Unlicense)

The MIT License ([LICENSE](LICENSE)) covers the code only. The text of *Nuzhat al-Muttaqin* belongs to its authors and publisher.

Developed by [Nader Hegazy](https://nadernour.github.io/).
