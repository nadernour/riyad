# The Android app

v1's project, being upgraded into v2 ([the plan](../README.md)). `tools/dev.py` builds, runs, screenshots and tests it; its docstring lists the commands and devices. The app reads `app/src/main/assets/databases/riyad_salheen.db`: `book_data/output/riyad.db` ([its schema and use](../book_data/docs/database.md)), copied under v1's name. To give the app new content: rebuild it (`book_data/README.md`), copy it over that file, and raise `DATABASE_VERSION` in `data/DatabaseHelper.kt`, so phones replace their copy. v1's database, a source of the content, is in `book_data/sources/`.

**The fonts** (`res/font/`) hold only the letters, marks and digits that Arabic uses, to keep the download small; anything else is drawn in the phone's own font. To cut a new version of Noto the same way (`pip install fonttools`), for each file:

    pyftsubset FONT.ttf --layout-features='*' --no-recalc-bounds --name-IDs='*' --unicodes=U+0020-007E,U+00A0,U+00AB,U+00BB,U+060C,U+061B,U+061F,U+0621-063A,U+0640-0655,U+0660-066D,U+0670,U+0671,U+06D6-06ED,U+2000-206F,U+25CC,U+FD3E,U+FD3F,U+FDFA,U+FDFD

## The tests

**v2 targets.** What v1 gets wrong and v2 must fix is tested and marked `@V2Target`: reported as not met yet rather than failed, so a new failure shows. Once v2 passes one, remove its mark.

**The upgrade test** (`dev.py test`): v1 installed and used (`tools/upgrade/V1UseTest.kt`), this build installed over it as Play updates, then v1's settings checked (`UpgradeFromV1Test`). v1 is built once from commit `6e0b63b`, whose app is still exactly v1's, into `.cache/`. Its numbers are v1's ids: when v2 shows the book's numbers, 153 becomes 154.

**The release run** (`dev.py test all release`): the release APK, as uploaded to Play, driven from outside the app by UI Automator (`releasetest/`). Run it before an upload and after adding or upgrading a library.

**v1 baseline:** v1's screens before any change, on the three emulators in light and dark: [v1 baseline](https://claude.ai/artifact/RpPpDMZWZrTtVx4PDC4izu) (2026-12-17). `dev.py screenshots` takes the same screenshots of a v2 build, to compare.
