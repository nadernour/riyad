# The Android app

To only build the app, follow the [main README](../README.md). For everything else, use `dev.py`.

## dev.py

It needs Python 3.10 or newer, and the Android SDK with its Command-line Tools. Set `ANDROID_HOME` to the SDK's folder, then run it from this folder:

| Command | What it does |
|---|---|
| `python3 tools/dev.py build debug` | Builds the app and prints where the APK is |
| `python3 tools/dev.py run android17 debug` | Builds the app and opens it on a device |
| `python3 tools/dev.py test android17 debug` | Runs the tests on one device |
| `python3 tools/dev.py test all debug` | Runs the tests on all the emulators at once |
| `python3 tools/dev.py test all release` | Tests the release build, as uploaded to Google Play |
| `python3 tools/dev.py screenshots android17` | Saves pictures of the main screens in `build/screenshots/android17/` |

If you leave out the device or the build type, it shows the choices and asks. It starts an emulator that is off; the tests and screenshots stop it again when they finish.

**Build types:** `debug` is for everyday work. `release` is the small, signed one for Google Play; it needs the signing passwords in `local.properties`, which are not in git.

**Devices:** `DEVICES`, near the top of `dev.py`, lists the short names and the emulator each one needs. Create the emulators once in Android Studio's Device Manager, with those names. `pixel` is a real phone connected to adb.

**The tests uninstall the app from the device**, with its bookmarks and settings, so run them on emulators, not on your own phone.

## The tests

- **`test ... debug`** checks the screens, search, bookmarks and settings. It then installs the first release of the app, uses it, and updates it to this build, to check that people keep their settings. The report is in `build/test-reports/`.
- **`test ... release`** goes through the main journeys on the release build. Run it before an upload to Google Play, and after adding or updating a library.

## Changing the book's text

1. Change the content and rebuild the database: see [book_data/](../book_data/README.md).
2. Copy `book_data/output/riyad.db` over `app/src/main/assets/databases/riyad_salheen.db`.
3. Raise `DATABASE_VERSION` in `DatabaseHelper.kt`, so phones replace their copy.

What the database holds is in [database.md](../book_data/docs/database.md).

## The fonts

The fonts in `res/font/` hold only the characters that Arabic needs, to keep the download small. To cut a new version of a Noto font the same way, run `pip install fonttools`, then:

```
pyftsubset FONT.ttf --layout-features='*' --no-recalc-bounds --name-IDs='*' --unicodes=U+0020-007E,U+00A0,U+00AB,U+00BB,U+060C,U+061B,U+061F,U+0621-063A,U+0640-0655,U+0660-066D,U+0670,U+0671,U+06D6-06ED,U+2000-206F,U+25CC,U+FD3E,U+FD3F,U+FDFA,U+FDFD
```

## Later

- Chapter introductions: start each verse on its own line.
- Tap an explained word in the hadith to see its meaning.
- Cross-references as links: "explained at hadith N" opens hadith N (the targets are `see` in `book_data/content/commentary/`).
