# iOS support plan: the Expo app

This is the plan for v2 on iPhone as well as Android: one React Native app, built with Expo, in TypeScript. It is the code on the branch `v2-app` (`src/`, `assets/`, `app.json` and the rest at the repo root).

**Status: a proposal, not the plan.** On 2026-11-28 the owner decided that v2's app is Kotlin with Jetpack Compose, for Android only, carrying on v1's code, and dropped the iPhone app and the Expo plan for now ([README.md](README.md), "The v2 app"). The README is the plan the work follows. This file keeps what the Expo app is, how it works and what it would take to ship it, for if iPhone support comes back. Nothing here overrides the README or `CLAUDE.md`.

The Expo app was built through phase P5, with follow-ups, from 2026-10-30 to 2026-11-10, against the database as it stood then (schema 2), and caught up with schema 5 on 2026-12-14.

## Catching up with the content

The owner's content moved on after the app's P5. Where it stands (2026-12-14):

- [x] **Schema 5.** The tables the app read were unchanged, so only `SCHEMA_VERSION` rose; book 1 is now «المقدمات», and chapter 1 has Nawawi's full heading.
- [x] **The book's commentary.** The word meanings and benefits are the book's, and a hadith that shares its benefits with the one they are printed after (106 of them) shows its own, then the shared ones.
- [x] **Tap-a-word and tap-a-narrator.** A word with a meaning, and a narrator's name in the isnad, are on a quiet tint (`tappable` in `src/theme`); a tap opens a sheet from the foot of the screen with the meaning, or the narrator's biography and its page (`src/reader/GlossSheet.tsx`). A biography that is only the book's pointer («ابو هريرة») opens the one it names. Ranges can overlap and cross pieces (`src/reader/spans.ts`): h. 1's «حفص» is a term inside the narrator's name, and opens both.
- [x] **Cross-references.** «تقدم شرح الحديث في باب …» shows under the text, with a link to each hadith it names.
- [x] **The preview database is gone,** with its scripts, its Metro switch and its label: the book's commentary is in `riyad.db`.
- [x] **Search keeps working if the index is dropped.** `database/README.md` says a later build drops `hadith_search`, which Android's own SQLite can't read. The app makes it again in its copy on the phone when it is missing (`ensureSearchIndex`, `src/db/content.ts`), the same FTS5 table, in milliseconds, so search finds the same hadith either way (tested in `src/db/content.test.ts`).
- [ ] **The chapter introductions** (the owner's decision, 2026-11-29), each on a page of its own before the chapter's first hadith, and the chapters that have an introduction but no hadith. They wait for the database's schema 6, which the owner's README says "follows".

**Full screen stays on a tap.** The plan was to move it to a header button once words became tappable. Instead a tap on a tinted word or name is the word's, and a tap anywhere else still toggles full screen: the word claims its tap (`src/reader/tapGuard.ts`), as the chapter link does, and the pager's tap gesture no longer cancels React Native's touch (`cancelsJSResponder: false`, `src/reader/Pager.tsx`), which had cancelled the word's press. A swipe that starts on a word still turns the page.

## Why Expo

- **React Native with Expo, in TypeScript:** one codebase for Android and iPhone. Expo's cloud build service (EAS) builds and submits the iPhone app without a Mac.
- **expo-sqlite** for the bundled database and its full-text search.
- **Arabic only, right to left,** with Scheherazade New for the hadith text and Cairo for the interface. v1's Amiri was dropped (2026-10-30): it crowds the marks of short letters (لَيْلَةَ, وَآخِرَ), and Scheherazade New, made by SIL for fully vocalized text, keeps each mark clear.
- **Room for tashkeel:** iOS clips the marks when the line height is too tight.

**Why not Kotlin Multiplatform?** It would keep about half of v1's code. But building and testing the iPhone app needs a Mac, and the owner works on Linux. Also, on iOS it draws its own text instead of using the phone's, which matters in an app that is all text.

## What the Expo app does beyond the README's list

Choices made while building it (the collaborator's, 2026-11-04 to 2026-11-10):

- **Full screen:** a tap on the page, but not on a tinted word or name, slides the header and the phone's bars away and the text rises into their place (a page already scrolled down stays where it is).
- **Bookmarks:** removing one happens at once, on the bookmarks screen or with the reader's button, with «تراجع» (undo) for a few seconds (`src/components/UndoBar.tsx`); v1 asks first.
- **Sharing is the way to copy a hadith:** the text isn't selectable, which would compete with the swipes and the tap for full screen.
- **The Prophet's words** are shown in colour and in bold.
- **Three palettes**, in the settings: the first, green one; «ذهبي», gold on the icon's near-black, with a deeper bronze-gold in light mode; and «مخطوطة», the gold one with the Prophet's words in a rubric red, as printed hadith books mark them. Each has light and dark, and `src/theme/index.test.ts` checks every text colour's contrast.
- **Where you are, and links from it:** «الحديث رقم 181 من 1898»; the chapter opens Books & chapters, and the number opens search.
- **The screen stays on while reading.**
- **Errors in Arabic, with «إعادة المحاولة»** (try again), and the technical message in small type under it.
- **Search by words, in any order**, each anywhere in the hadith; the closest matches first, or the book's order (the choice is kept); the words found highlighted in the results and the reader; 100 results at a time with «عرض المزيد»; and «هل تقصد؟» with the closest word the text has, for a word in no hadith.

## Running it

You need Node.js 22.13 or newer (React Native 0.88's minimum); Xcode and CocoaPods for the iPhone simulator, or Android Studio for an Android emulator. The app uses Expo SDK 58, newer than most training data: before using an Expo, EAS or React Native API, read the docs for that version (https://docs.expo.dev/versions/v58.0.0/, index at https://docs.expo.dev/llms.txt). Add packages with `npx expo install`, never `npm install <pkg>`, so versions match the SDK. Run `npm run lint`, `npm run typecheck` and `npm test` before calling app work done.

```sh
npm install
npx expo run:ios        # or run:android: builds a development app and starts it on a simulator or emulator
npx expo start          # later runs, once the development app is installed
npm test                # unit tests
npm run lint
npm run typecheck
maestro test .maestro/   # device tests (Maestro, https://maestro.dev): swipes, taps and links on a Release test build
```

The device tests start each flow with `clearState`, which makes a development build forget its dev server, so run them on a Release test build, which carries its JavaScript: `npx expo run:ios --configuration Release` (still the `.dev` test app). Maestro needs Java; Android Studio's will do (`JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`).

The app forces right-to-left layout, which Expo Go doesn't apply reliably, so use a development build (`expo run:ios`, `expo run:android`, or `eas build --profile development`) rather than Expo Go. `ios/` and `android/` are generated from `app.json` by `npx expo prebuild` and are not in git: configure native settings in `app.json`, never in those folders.

Every build but the release is a test build, «رياض الصالحين (تجربة)» with the id `com.nad.riyadalsalheen.dev`, so it installs next to the app from the store instead of conflicting with it (`app.config.js`). Only `APP_VARIANT=production` gives the release id, name and link scheme: the `production` build profile in `eas.json` sets it, and `npm run submit` sets it for EAS Submit, whose profiles can't. Submit with `npm run submit`, not `eas submit` directly.

`npm run typecheck` checks twice: everything, and the app's code alone (`tsconfig.app.json`), without Node's types, so code that would only work in Node (`Buffer`, `fs`) fails before it reaches a phone.

## The app's data

- `src/db/content.ts` reads `riyad.db`. Its tests run the same SQL against the real file with Node's own SQLite, so `npm test` checks them whenever the database is rebuilt.
- On the phone, the copy of `riyad.db` is named after the bundled file's hash (`src/db/ContentProvider.tsx`). An app version with a new `riyad.db` copies it afresh and deletes the old copy, with no version number to raise by hand.
- At startup the app checks the database's `user_version`. A database with a schema the code isn't written for stops the app with an error, rather than showing wrong data.
- A new copy of `riyad.db` is checked whole (`PRAGMA quick_check`) the first time it opens. One cut short as it was made (no room left, or the app closed on its first launch) is copied again, once, rather than kept and failing at every launch.
- `user.db` failing never stops the book from opening: the copy's name is kept there only for tidying up.
- On Android, v1's own 15 MB copy of its database (`databases/riyad_salheen.db`), which v2 doesn't read, is deleted at startup.
- A search query's Persian and Urdu keyboard letters (ی، ک، ہ، ۃ) are read as the Arabic ones (`src/search/simplify.ts`).
- The user's bookmarks and settings are in their own `user.db` (`src/db/user.ts`), which content updates never touch. Its tables change only through a new entry at the end of `MIGRATIONS`.
- Screens see the bookmarks through `src/db/bookmarks.ts`, so the reader's button, the bookmarks screen and the side menu change together. The settings (font size, theme) work the same way, through `src/db/settings.ts`. Both are built on `src/db/userDbStore.ts`: a bookmark change re-reads `user.db`, so screens show what was saved; a settings change shows at once, even if saving it fails.
- The theme setting is applied twice: `useColors()` (`src/theme`) reads it for the app's own views, and `Appearance.setColorScheme` (`src/app/_layout.tsx`) for the phone's (alerts, the keyboard, the share sheet).
- Icons come from `expo-symbols`, named by meaning in `src/components/Icon.tsx`: SF Symbols on iPhone, Material Symbols on Android. On Android they are font glyphs, which `Icon` keeps from growing with the phone's text size.
- Screens use `Text` from `src/components/Text.tsx`, not React Native's: the phone's text size enlarges it at most 1.5 times, the reader's text 2 times and the bars' titles 1.3 times (`MAX_SCALE` in `src/theme`). Without a limit, iPhone's largest accessibility size (about 3 times) left a letter or two of a title on a line.
- The app's icon is v1's (its gold calligraphy of the name, on `#111318`), rebuilt from `v1/app/src/main/res/drawable/ic_launcher_foreground.xml`; the splash screen shows the same calligraphy in the theme's green, small enough for Android's circle (`assets/splash-icon*.png`).

### Using the database in Expo

- **Bundle it as an asset.** Metro bundles a `.db` file only if `db` is in its asset extensions, in `metro.config.js`: `config.resolver.assetExts.push('db')`.
- **Open it with expo-sqlite's `SQLiteProvider`**, which copies it into the app's storage on first launch: `<SQLiteProvider databaseName="riyad.db" assetSource={{ assetId: require('<path to>/database/riyad.db') }}>`.
- **Fonts.** The text writes the salutation as the ligature ﷺ (U+FDFA), so check that the hadith font draws it. The text is fully vocalized: leave room for the marks above and below each line (iOS clips them when the line height is tight).
- **Keep Metro out of `book_data/`** (its `.cache/` holds hundreds of megabytes of page images) and `v1/`, with `resolver.blockList`.

### Search

Search finds the hadith with every word of the query, in any order, each anywhere in the text (even inside a word), ignoring the tashkeel and the forms of alif, ta marbuta and alif maqsura, or opens a hadith by its number:

1. A query of digits only opens the hadith with that number.
2. Otherwise, simplify the query (as `database/README.md` says) and split it at its spaces. Leave out the words shorter than 3 letters: the index is of trigrams, so they match nothing, and a query with one would find nothing. Search with each word left in double quotes, which finds it anywhere in a text, even inside a word, and with the words side by side, which FTS5 takes as all of them:

   ```sql
   -- For «الصلاة الزكاة»
   SELECT rowid FROM hadith_search WHERE hadith_search MATCH '"الصلاه" "الزكاه"' ORDER BY rowid LIMIT 100;
   ```

   `SELECT id FROM hadith WHERE search_text LIKE '%الصلاه%' AND search_text LIKE '%الزكاه%' ORDER BY id LIMIT 100` gives the same results, more slowly. expo-sqlite has FTS5 on Android and iPhone, but not on web.

   That is the book's order. The closest matches first puts the hadith with the whole query together, as typed, first, then orders by FTS5's bm25 rank, where more of the words in a shorter text come first. It ranks every match before it keeps the first 100, which for 1,898 hadith takes milliseconds:

   ```sql
   SELECT rowid, rowid IN (SELECT rowid FROM hadith_search WHERE hadith_search MATCH '"الصلاه الزكاه"') AS together
   FROM hadith_search WHERE hadith_search MATCH '"الصلاه" "الزكاه"' ORDER BY together DESC, rank, rowid LIMIT 100;
   ```

3. When nothing is found, and a word is in no hadith, the app suggests the closest word the text has («هل تقصد؟»): one letter wrong, missing or extra in a word of up to 5 letters, two in a longer one. The words are those of `search_text`, split at its spaces.

`search_text` has fewer characters than the text, so a match's position in it isn't its position in the text. To show where a match is, the app's `simplifyMapped` (`src/search/highlight.ts`) simplifies the text one character at a time, keeping where each came from, and is tested to give exactly `simplify`'s output for every hadith.

## Releasing on both platforms

The Google Play side follows the README (same listing, package `com.nad.riyadalsalheen`, v1's key, no v1 data carried over, internal testers then a staged rollout). For the Expo app:

- **`versionCode`:** v1's is 1; `app.json` has 2, raised by hand for each upload.
- **Built on the collaborator's Mac,** for both platforms, with no EAS account (the collaborator's decision, 2026-11-08). EAS remains a way to build the iPhone app without a Mac. A release build must run with `APP_VARIANT=production`: without it, it is a test build, with the `.dev` id and the permissions (`app.config.js`). P6 adds the local release commands that set it.
- **No permissions,** as v1 asks for none: the release blocks those the native modules add (internet, storage, drawing over other apps, vibration) in `app.config.js`, so v1's users see none new in the update. Test builds keep them, since the development build loads its JavaScript over the network.
- **iPhone only, not iPad** (`supportsTablet: false`, the collaborator's decision, 2026-11-08): the layout isn't made for a tablet's width. It can come later, with a narrower reading column.
- **The iPhone app needs an Apple Developer account** ($99 a year), and goes through TestFlight before the App Store.

## Phases

- [x] P0: project setup (Expo SDK 58, Expo Router with a drawer, forced right-to-left, Amiri and Cairo, Jest, ESLint, `eas.json`), checked on the iPhone simulator (2026-10-30)
- [x] P1: data layer: open `database/riyad.db`, typed queries, the user's own database, and `simplify()` passing `database/simplify.json`, checked on the iPhone simulator and an Android phone (2026-10-30)
- [x] P2: the reader: swipe between hadith, the text styled by speaker, word meanings and benefits, full screen, reopening at the last hadith, opening a hadith by link (`/?id=12`), checked on a Galaxy A17 (0.3% janky frames over 30 fast swipes) and the iPhone simulator (2026-10-30)
- [x] P3: browse by book and chapter, search, bookmarks (with the newest in the side menu), its 6 Maestro flows passing on the iPhone simulator and a Galaxy A17 (2026-11-03)
- [x] P4: settings (font size 14–30; System, Light or Dark), About, sharing with the hadith number, code-reviewed; its 7 Maestro flows pass on the iPhone simulator and a Galaxy A17 (2026-11-03). The books list became a measured ScrollView, which checks it reached the chapter: Android cut short the FlatList's scroll to a chapter far down a long book.
- [x] P5: polish and tests: v1's icon and a splash screen (on Android 12+ the splash icon is cut to a circle, so its art is 46% of the image, and Android draws it at 300 dp, iPhone at 420); screen readers read only the hadith on screen, and turn pages with «الحديث التالي» and «الحديث السابق» actions; every screen checked at the largest text size and in dark mode on both platforms; the search field takes the focus when opened from the side menu. Code-reviewed; its 7 Maestro flows pass on the iPhone simulator and a Galaxy A17 (2026-11-04). Not yet tried: the page-turn actions with VoiceOver and TalkBack, which Maestro can't trigger.
- [x] Follow-ups to the codebase review of 2026-11-06: the palettes, the release's permissions, iPhone only, Arabic errors with «إعادة المحاولة», the position and its links, bookmark undo, keep-awake, «عرض المزيد» in search (2026-11-08)
- [x] Full-screen text rises, search by words with «هل تقصد؟» (2026-11-10)
- [x] Catch up with the database: schema 5, the book's commentary with shared benefits and cross-references, tap-a-word, tap-a-narrator; the preview database dropped; the search index made again where a build drops it (2026-12-14)
- [ ] The chapter introductions, once the database has them (schema 6)
- [ ] P6: internal test builds on Google Play and TestFlight, signed with v1's key, built on the Mac
- [ ] Release on Android and iPhone, once the content is done, if the owner takes this plan

## Files

```
src/app/     the screens (Expo Router: every file is a route, _layout.tsx files are navigators)
src/         the rest of the app: db/ (queries, bookmarks, settings), reader/, search/, components/ (shared views and icons), theme/
assets/      the app's icons, splash image and fonts (Scheherazade New, and Cairo from v1)
.maestro/    the device tests
plugins/     Expo config plugins
```

At the root, next to these: `app.json`, `app.config.js`, `eas.json`, `package.json`, `tsconfig*.json`, `eslint.config.js` and `metro.config.js`, which keeps Metro out of `book_data/` and `v1/`. `.gitignore` has the app's section ("the Expo app").
