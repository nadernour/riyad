# Riyad al-Salihin v2

- `README.md` is the plan: its status, the owner's decisions with their dates, the app's design and the repository layout. Read it first and keep it current. Decisions can be revisited: when one looks outdated, raise it with the owner rather than follow it blindly.
- **Show the owner Arabic on an artifact page, never in the terminal**, which doesn't render it well. Answers go back through buttons on the page, and a long review is sorted so the items most likely to need the owner first.
- **Commit only when asked.**
- v1 stays on `master` (tag `v1.0.0`, live on Google Play); v2 is on `v2`. v1's signing key `android/riyad_keystore.jks` is committed on purpose: don't suggest removing it.

## The content (`book_data/`)

- `book_data/README.md` has the sources, steps, format and tools; each step's rules and results are in `book_data/docs/`. Run the tools from `book_data/` with `.venv/bin/python tools/...` (`.venv/Scripts/python` on Windows, for the build and the tests only).
- Read words from the scans (`tools/render_pages.py`, `tools/zoom.py`), never from memory. A misprint is never fixed silently: it is stored with the printed words and the reason.
- Compare Arabic through `arabic.normalize_word` and `matn.find`: texts store a letter's marks in different orders, so plain string comparison misses matches.
- Decisions go in git, under `content/` or in `docs/`; `.cache/` holds only what the tools can remake.
- **`database/riyad.db`** is built from `content/` by `tools/build_db.py`, never edited by hand. It is committed and each commit adds its whole size to the repository, so rebuild it when the app needs the latest content, not after every change.
