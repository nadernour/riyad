# Riyad al-Salihin

A free, offline Android app for reading Imam al-Nawawi's *Riyad al-Salihin* (رياض الصالحين), one hadith per page, with the word meanings and benefits of *Nuzhat al-Muttaqin* (نزهة المتقين). v1 is live on [Google Play](https://play.google.com/store/apps/details?id=com.nad.riyadalsalheen) (branch `master`, tag `v1.0.0`); v2 is built on this branch, `v2`.

## Plan

- [x] **The content** ([book_data/](book_data/README.md)): the hadith text, commentary, narrator biographies and chapter introductions, all checked against the printed book and reviewed by the owner.
- [x] **The database, schema 6** ([book_data/docs/database.md](book_data/docs/database.md)): reviewed table by table with the owner, built and tested (`book_data/tests/test_db.py`).
- [ ] **The app** ([android/](android/README.md)): v1's project, code and design, upgraded into v2.
- [ ] **The release**: internal testers, then a staged rollout.

## The app

**Features.** Everything v1 does: one hadith per page with swiping, full-screen reading, book and chapter titles above each hadith, bookmarks, search by word (ignoring tashkeel) or number, browsing by book and chapter, font size, dark mode, reopening at the last page read, sharing, an About screen.

**New:** the narrator's biography, in a section at the end of the page; a page for each chapter's introduction (Nawawi's lead-ins and the verses he quotes, with surah and verse), before its first hadith.

**Fixes** (what v2 still has to fix in v1):

- A System/Light/Dark theme setting.

**What it shows** is only the book's text: none of v1's commentary, and none of *Nuzhat*'s footnotes on the verses.

## Decisions

- Android 7.0 and up (`minSdk` 24), as v1, with every library at its latest: their latest versions need Android 7, and supporting Android 6.0 would hold them at older ones.
- Build changes follow the official docs and release notes.
- Tests are instrumented tests only, run on the emulators.
- The release run tests the exact APK uploaded to Play, through AGP's experimental self-instrumenting setting, from Google's Macrobenchmark template and not in the docs; if an AGP upgrade drops it, the documented route is a copy of the release build signed with the debug key.

## Wishlist

Dropped for now, possible later; the content already holds what they need:

- Tap an explained word in the hadith to see its meaning.
- Cross-references as links: "explained at hadith N" opens hadith N (the targets are `see` in `book_data/content/commentary/`).

## How to build

You need Python 3.10+, Java 17+, and the Android SDK with its Command-line Tools, with `ANDROID_HOME` set to the SDK's folder. Then:

```
python android/tools/dev.py build debug
```

The same script runs and tests the app: see [android/README.md](android/README.md).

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
