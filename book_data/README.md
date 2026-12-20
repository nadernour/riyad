# Book data

The content of v2: the text of *Riyad al-Salihin* and *Nuzhat al-Muttaqin*'s word meanings, benefits, narrator biographies and chapter introductions, checked against the printed book, with the tools that checked it and the record of each step. The plan for the whole project is in the [root README](../README.md). The app doesn't read anything here: `tools/build_db.py` builds its database from `content/` into `output/riyad.db` ([its schema and use](docs/database.md)), and the app keeps its own copy of it. Everything below runs from this folder.

The content was checked on the owner's Debian machine, and the tools that check it (Tesseract from Debian packages, the long run) are kept working there only: the owner's decision, 2026-10-25, when the macOS setup was dropped. `tools/build_db.py` and `tests/test_db.py` need only Python 3.10 or newer, and run anywhere (built and tested on Windows, 2026-12-17).

## Content

The printed book is the reference. Every word in the app is either confirmed by independent sources or checked on a zoomed scan of the page. Misprints in the book are never fixed silently: a correction is stored next to the printed text, with its reason. The app shows only the book's text: v1's additions to the commentary are not kept (the owner's decision, 2026-10-16).

### Sources

- **The v1 database** (`sources/riyad_salheen.db`, as v1 ships it): 20 books, 366 chapters, 1,893 hadith. Its matn is a good base; its commentary is an edited version of Nuzhat's, and its numbering drifts up to 5 behind the book's ([docs/audit.md](docs/audit.md)). Its tags in the text: `<p0>` the Prophet's words, `<p1>` other people's, `<p2>` a word Nawawi explains.
- **The scans of *Nuzhat al-Muttaqin*** (Mu'assasat al-Risala, Beirut, 14th edition, 1407 AH / 1987): one PDF of 1,433 pages holding both volumes, its pages matching the printed page numbers.
- **Machine-OCR text of the same PDF** ([aljam3.com](https://aljam3.com/6507/17722/1)), one page per `PAGE_SEPARATOR`: close to the print for the commentary, but it misreads the ﷺ glyph and digits, and its tashkeel on the matn is unreliable. **Tesseract** reads the pages again with each word's position, so a matn can be cropped from the scan.
- **sunnah.com's Riyad al-Salihin**, through [hadith-json](https://github.com/AhmedBaset/hadith-json): a check on the letters only (almost no tashkeel, its own numbering).
- **Riyad al-Salihin in Maher al-Fahl's critical edition** (Dar Ibn Kathir, 2007) and **Shu'ayb al-Arna'ut's** (Mu'assasat al-Risala, 1998), as [al-Maktaba al-Shamila](https://shamela.ws/book/2348) serves them, downloaded a page a second into `.cache/fahl/` and `.cache/editions/risala/`: witnesses of what the print leaves in dispute (rule 8 in [docs/matn.md](docs/matn.md)).
- **Hadith collections with tashkeel** ([hadith-api](https://github.com/fawazahmed0/hadith-api): the six books and the Muwatta): the hadith's sources, for its tashkeel and rule 8.
- **The Qur'an's verified text** ([Tanzil](https://tanzil.net)) gives the words of the verses in the chapter introductions ([docs/introductions.md](docs/introductions.md)).

### Steps

All done. Each step's rules, decisions and the owner's reviews are in its doc; how its rounds were run is in git at commit `f327d67`.

1. Audit 30 v1 hadith against the scans: [docs/audit.md](docs/audit.md)
2. Convert the v1 database into `content/hadith/` (`tools/convert_v1.py`)
3. Number the hadith and chapters as printed: [docs/numbering.md](docs/numbering.md)
4. Check the hadith text against the scan, and the titles and speaker roles: [docs/matn.md](docs/matn.md)
5. Transcribe the word meanings and benefits: [docs/transcription.md](docs/transcription.md)
6. Transcribe the narrator biographies and link them to the hadith: [docs/narrators.md](docs/narrators.md)
7. The chapter introductions: [docs/introductions.md](docs/introductions.md)

### Format

`content/hadith/` holds one JSON file per book (كتاب), so every change can be reviewed in git: the book's `title` and its `chapters`, each with the book's chapter `number`, its `title`, v1's `old_id` and its `hadith`. Each hadith has:

| Field | Content |
|---|---|
| `id` | The hadith number printed in the book. It never changes once released, so content fixes never break bookmarks |
| `old_id` | v1's number for it (none for the 4 v1 lacks), for v1's bookmarks |
| `page` | The PDF page where it starts |
| `title` | The short title shown above it, from v1, as a phrase of the hadith ([docs/matn.md](docs/matn.md), "Short titles") |
| `matn` | The text as pieces, each with a role: `narration`, `prophet` (the Prophet's words), `speech` (other people's words) or `gloss` (a word Nawawi explains) |
| `corrections` | Misprints found in the book: the printed words, the correction and the reason. The text shows the correction |
| `notes` | English notes from the checking |
| `meanings`, `benefits`, `shared_with`, `narrators` | Empty or unused: the commentary is in `content/commentary/`, the narrator links in `content/narrator_links.json` |

The other steps' formats are in their docs. **Search** covers the hadith text only, as in v1 (the owner's decision, 2026-10-17); the app simplifies the query exactly as the build simplifies the text, and `docs/simplify.json` holds the test cases both must pass.

## Layout

```
content/hadith/             the hadith, one JSON file per book (source of truth)
content/numbering.json      step 3: where v1's hadith and chapters differ from the book's
content/matn/               step 4: the decisions from checking each hadith's text against the scan
content/titles.json         step 4: the book and chapter titles, read on the scan and weighed
content/short_titles.json   step 4: the short titles that aren't v1's
content/roles.json          step 4: the speaker roles changed
content/commentary/         step 5: the commentary, one JSON file per book
content/narrators.json      step 6: the narrator biographies, in printed order
content/narrator_links.json step 6: each hadith's isnad linked to the biographies
content/introductions.json  step 7: the chapter introductions
content/audit/              step 1: the book's text for 30 v1 hadith (the test set)
sources/riyad_salheen.db    v1's database, as v1 ships it: a source of steps 1 to 4
docs/                       each step's rules, decisions and results; database.md, the app's database
output/riyad.db             the app's database as built (not in git)
tools/                      the Python scripts
tests/test_db.py            tests of the app's database
.venv/                      the Python environment (not in git)
.cache/                     downloads and what the tools make again (not in git): the scans, OCR, sources, page images
```

## Setting up

On Debian (or Ubuntu), the system Python will do (3.10 or newer). Tesseract can be installed with apt; if it isn't, `tools/ocr.py` unpacks it into `.cache/ocr/` on first use, without installing anything system-wide.

```sh
python3 -m venv .venv && .venv/bin/pip install -r tools/requirements.txt
```

On Windows, for the build and the tests only: `python -m venv .venv && .venv/Scripts/pip install -r tools/requirements.txt`, then `.venv/Scripts/python` wherever this README has `.venv/bin/python`.

The book's scans and OCR text come from the [waqfeya-library dataset](https://huggingface.co/datasets/ieasybooks-org/waqfeya-library) on Hugging Face (MIT license), the files aljam3 serves; the tools download them into `.cache/` on first use (`tools/sources.py` has the folder), and the other sources too. Everything in `.cache/` can be made again.

## Tools

```sh
.venv/bin/python tools/build_db.py                   # build the app's database, output/riyad.db
.venv/bin/python -m pytest tests                     # test it: after each build and before each commit of it
.venv/bin/python tools/render_pages.py 440 442       # page images of the scan, in .cache/pages/
.venv/bin/python tools/zoom.py 441 0.30 0.35         # a closer look at part of a page
.venv/bin/python tools/convert_v1.py --force         # rebuild content/hadith/ from v1 (steps 2 and 3)...
.venv/bin/python tools/matn.py apply --all           # ...then apply step 4's decisions again
.venv/bin/python tools/titles.py weigh N ...         # rule 8 for the titles of chapters N
.venv/bin/python tools/short_titles.py check         # every short title is a phrase of its hadith
.venv/bin/python tools/roles.py check                # the speaker roles against al-Fahl's
.venv/bin/python tools/commentary.py check           # check every commentary entry
.venv/bin/python tools/narrators.py check            # check every biography
.venv/bin/python tools/introductions.py check        # every verse is the Qur'an's words over its span
```

Each tool's other commands are in its docstring. Steps 4–6 ran their rounds with `tools/long_run.sh`, a fresh Claude Code session per round.

`tools/build_db.py` builds `output/riyad.db` from `content/`, checking the search simplification against `docs/simplify.json` first; the same content makes the same file. `output/` is not in git: each app keeps its own copy, committed, so it can be built without these tools, and each commit of that copy adds its whole size to the repository: copy it in again when the app should get the latest content, not after every change.
