# Riyad al-Salihin

A free, offline Android app for reading Imam al-Nawawi's *Riyad al-Salihin* (رياض الصالحين), one hadith per page, with the word meanings and benefits of *Nuzhat al-Muttaqin* (نزهة المتقين). v1 is live on [Google Play](https://play.google.com/store/apps/details?id=com.nad.riyadalsalheen) (branch `master`, tag `v1.0.0`); v2 is built on this branch, `v2`.

## Plan

- [x] **The content** ([book_data/](book_data/README.md)): the hadith text, commentary, narrator biographies and chapter introductions, all checked against the printed book and reviewed by the owner (2026-11-29).
- [x] **The database, schema 6** ([database/README.md](database/README.md)): reviewed table by table with the owner (2026-12-16), built and tested (`book_data/tests/test_db.py`, 2026-12-17).
- [ ] **The app**: upgrade v1's project in `android/` (moved from `v1/` on 2026-12-16), code and design, into v2. When it switches to `riyad.db`, v1's database (`app/src/main/assets/databases/riyad_salheen.db`, a source of `book_data/tools/sources.py`) moves into `book_data/`. v1's screens before any change, on the three test emulators in light and dark: [v1 baseline](https://claude.ai/artifact/RpPpDMZWZrTtVx4PDC4izu) (2026-12-17); `android/tools/screenshots.py` takes the same screenshots of any build, to compare. `android/tools/dev.py` builds, runs, screenshots and tests the app on a device by its short name (`old`, `phone`, `tablet`, `pixel`), on top of Google's Android CLI (`android`), which replaced the `emulator` and `avdmanager` tools (2026-12-18). The tests are instrumented tests only, run on the emulators (the owner's decision, 2026-12-18); written against v1 before any v2 change, they cover the hadith screen's own touch layer (`HadithTouchTest`, exact finger movements), v1's saved settings in their stored form (`V1SettingsFormatTest`, what v2 must carry over), the reading position and bookmarks, font size (applied to the text) and theme, search, the screens with Back, full screen, rotation, the database copy on first start and on update, and sharing. `dev.py test all` runs them on the three emulators at once (about 3.5 minutes, 2026-12-19), then the upgrade test on each: v1 installed and used (bookmarks, last hadith, font size, theme), this build installed over it as Play updates, and v1's settings checked (`UpgradeFromV1Test`; v1 is built once from commit `6e0b63b`, whose app is still exactly v1's, into `android/.cache/`, 2026-12-19). `versionCode` is 2, above v1's 1, so Play takes v2 as an update. What v1 gets wrong and v2 must fix is tested too, marked `@V2Target`: reported as not met yet rather than failed, so a new failure shows (the tashkeel search, Back with the menu open, the line width on the tablet, the text under Android 7's navigation bar).
- [ ] **The release**: internal testers, then a staged rollout.

## The app

- **The same listing:** package `com.nad.riyadalsalheen`, signed with v1's key (`riyad_keystore.jks`, passwords in `local.properties`, not in git), so v1's users get v2 as an update.
- **v1's saved data carries over:** font size, theme (v1's switch mapped to System, Light or Dark), bookmarks and the last hadith read, their v1 ids mapped to the book's numbers through `old_id` in `book_data/content/hadith/`.
- **Bookmarks and the last page read** are saved, as in v1, as one comma-separated text: a hadith by its number, a chapter's introduction as `c` and the chapter's number (`"87,c9,12"`), so every page, introductions too, can be bookmarked (2026-12-16). Never by a page's position in `pages`, which a rebuild can shift.
- **Small download, many devices:** any part of the stack can change if that makes the download smaller or lets the app run on more devices.
- **Android 7.0 and up** (`minSdk` 24), as v1, with every library at its latest (2026-12-18): Compose 1.13, Navigation 2.10, Core 1.20 and DataStore 1.3 need Android 7. Android 6.0, tried on 2026-12-17, would have held them at their September 2026 versions. The build runs on Gradle 9.9 and Android Gradle Plugin 9.5 with Android Studio's own Java; build changes follow the official docs and release notes.
- **Arabic only, right to left:** Amiri for the text, Cairo for the interface, with line height enough for the tashkeel.

**Features.** Everything v1 does: one hadith per page with swiping, full-screen reading, book and chapter titles above each hadith, bookmarks, search by word (ignoring tashkeel) or number, browsing by book and chapter, font size, dark mode, reopening at the last page read, sharing, an About screen. Fixes: a System/Light/Dark theme setting; the Prophet's words set apart; the hadith number in shared text; Back with the menu open closes the menu, not the app; on tablets, lines short enough to read; on older Android, no text under the navigation bar (all three found on 2026-12-17; the last seen on Android 6.0 and 7). New: the narrator's biography, in a section at the end of the page; a page for each chapter's introduction (Nawawi's lead-ins and the verses he quotes, with surah and verse), before its first hadith.

**What it shows** is only the book's text: none of v1's commentary, and none of *Nuzhat*'s footnotes on the verses. Search covers the hadith text only.

## Wishlist

Dropped for now, possible later; the content already holds what they need:

- Tap an explained word in the hadith to see its meaning.
- Cross-references as links: "explained at hadith N" opens hadith N (the targets are `see` in `book_data/content/commentary/`).

## Repository layout

```
book_data/   the content, the tools that check it, and each step's rules (book_data/docs/)
database/    riyad.db, built from book_data/content/ by book_data/tools/build_db.py; read by the apps
android/     the Android app: v1's project, being upgraded into v2 (ios/ may follow)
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
