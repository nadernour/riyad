# Book data

The content of v2: the text of *Riyad al-Salihin* and *Nuzhat al-Muttaqin*'s word meanings and benefits, checked against the printed book, with the tools that check it and the record of each step. The plan for the whole project is in the [root README](../README.md).

This folder is the owner's. The content was checked on the owner's Debian machine, and the tools that check it (Tesseract from Debian packages, the long run) are kept working there only: the owner's decision, 2026-10-25, when the macOS setup was dropped. `tools/build_db.py` and `tests/test_db.py` need only Python 3.10 or newer, and run anywhere (built and tested on Windows, 2026-12-17). The app doesn't read anything here: it reads `../database/riyad.db`, which `tools/build_db.py` builds from `content/` (see [its README](../database/README.md)). Everything below runs from this folder.

## Content

The printed book is the reference. Every word in the app is either confirmed by independent sources or checked on a zoomed scan of the page. Misprints in the book are never fixed silently: a correction is stored next to the printed text, with its reason.

The app shows only the book's text. v1's additions to the commentary (extra word meanings and benefits, grading notes) are not kept (the owner's decision, 2026-10-16).

### Sources

- **The v1 database** (`../android/app/src/main/assets/databases/riyad_salheen.db`) has 20 books, 366 chapters and 1,893 hadith. The hadith text is vocalized, though about one word in eight has no mark at all, and the commentary is one text field per hadith. Its tags come from the colors of the HTML the text was stored as:

  | Tag | In the hadith text | In the commentary |
  |---|---|---|
  | `<p0>` | the Prophet's words | the headings لغة الحديث and أفاد الحديث |
  | `<p1>` | other people's words, such as the Companion's account | the word being explained |
  | `<p2>` | a word Nawawi explains after the hadith, e.g. «ذروة الجبل» in hadith 30 | a few stray uses |
  | `<bullet>` | | a list item |

  The audit (step 1) showed two problems:
  - **The commentary is not the book's.** Its matn has few mistakes, but its commentary is an edited version of Nuzhat's: reworded, extended, cut, and in places changed in meaning.
  - **Its numbering drifts.** By the end of the book, v1 is 5 behind the book's numbers.

- **The scans of *Nuzhat al-Muttaqin*** (Mu'assasat al-Risala, Beirut, 14th edition, 1407 AH / 1987): one PDF of 1,433 scanned pages holding both volumes. About 1,270 of them are hadith and commentary, followed by the narrator biographies and indexes.
- **Machine-OCR text of the same PDF**, one page per `PAGE_SEPARATOR`, so text page *n* is PDF page *n*. It is a second, independent reading. For the commentary it is close to the print, but it misreads the ﷺ glyph and digits, and its tashkeel on the matn is unreliable. [aljam3.com](https://aljam3.com/6507/17722/1) shows each page with this text.
- **sunnah.com's Riyad al-Salihin**, through [hadith-json](https://github.com/AhmedBaset/hadith-json), is a check on the letters only. It has almost no tashkeel, and that dataset's numbering doesn't follow the book's.
- **Riyad al-Salihin itself, in Maher al-Fahl's critical edition** (Dar Ibn Kathir, Damascus, 2007), as [al-Maktaba al-Shamila](https://shamela.ws/book/2348) serves it: 2,107 web pages, downloaded once into `.cache/fahl/` (`sources.fahl_pages`, a page a second). It vocalizes less than the print, and numbers 1,896 hadith, since it doesn't number the book's two cross-references (h. 153, 172). It is one witness of what the print leaves in dispute, beside v1, sunnah.com and the collections, since its web text has slips of its own (`tools/riyad.py`; rule 8 in [docs/matn.md](docs/matn.md)).
- **Riyad al-Salihin in Shu'ayb al-Arna'ut's edition** (Mu'assasat al-Risala, 3rd ed., 1998), as [al-Maktaba al-Shamila](https://shamela.ws/book/12014) serves it: 810 web pages, downloaded once into `.cache/editions/risala/` (`sources.edition_pages`). A witness for the book and chapter titles, which sunnah.com's data doesn't have (`tools/titles.py weigh`; rule 8 in [docs/matn.md](docs/matn.md)).
- **Hadith collections with tashkeel** ([hadith-api](https://github.com/fawazahmed0/hadith-api): the six books and the Muwatta) check the hadith text's tashkeel wherever the wording matches.
- **A verified text of the Qur'an** (Hafs; Tanzil's, or the King Fahd Complex's) gives the words of the verses Nawawi opens a chapter with (step 7, [docs/introductions.md](docs/introductions.md)). The scan only settles which words he quotes.
- **Tesseract** reads the pages again, keeping each word's position. It reads the vocalized matn poorly, but it finds where each matn is printed, so it can be cropped from the scan.

### Steps

All done. Each step's rules, results and the owner's reviews are in its doc:

1. Audit 30 v1 hadith against the scans: [docs/audit.md](docs/audit.md)
2. Convert the v1 database into `content/hadith/` (`tools/convert_v1.py`)
3. Number the hadith and chapters as printed: [docs/numbering.md](docs/numbering.md)
4. Check the hadith text against the scan: [docs/matn.md](docs/matn.md), [docs/matn-review.md](docs/matn-review.md)
5. Transcribe the word meanings and benefits: [docs/transcription.md](docs/transcription.md)
6. Transcribe the narrator biographies and link them to the hadith: [docs/narrators.md](docs/narrators.md)
7. The chapter introductions: [docs/introductions.md](docs/introductions.md)
8. The owner's review: each step put its open questions to the owner on its own review page

### Format

The source of truth is JSON in `content/hadith/`, one file per book (كتاب), so every change can be reviewed in git. Each file holds the book's `title` and its `chapters`. Each chapter has the book's chapter `number`, its `title`, v1's `old_id`, and its `hadith`. `tools/build_db.py` turns it into the SQLite database the app reads ([../database/README.md](../database/README.md)).

Each hadith has these fields:

| Field | Content |
|---|---|
| `id` | The hadith number printed in the book. It never changes once released, so content fixes never break users' bookmarks |
| `old_id` | v1's number for this hadith (none for the 4 v1 lacks). The tools use it to rebuild `content/hadith/` from v1; the app doesn't get it |
| `book`, `chapter` | The book (كتاب) and chapter (باب) it belongs to |
| `page` | The PDF page where it starts. The PDF holds both volumes, and its pages match the printed page numbers |
| `title` | The short title shown above it, from v1 (paired again in step 3; the book has none). The app shows it as a phrase of the hadith: `tools/build_db.py` takes its words from the hadith's text. Titles written in step 3 say so in `notes`, and the ones that aren't a phrase of their hadith are replaced after step 4 ([docs/matn.md](docs/matn.md)) |
| `matn` | The hadith text as a list of pieces, each with a role: `narration`, `prophet` (the Prophet's words), `speech` (other people's words) or `gloss` (a word Nawawi explains) |
| `meanings` | Empty: the word meanings are in `content/commentary/` ([docs/transcription.md](docs/transcription.md), "The entry"). `tools/commentary.py` links each term to its words in the hadith, for the tap-a-word feature on the wishlist |
| `narrators` | Not used: the links from each hadith's isnad to the biographies are in `content/narrator_links.json` ([docs/narrators.md](docs/narrators.md), "Linking") |
| `benefits` | Empty: the benefits are in `content/commentary/` |
| `shared_with` | Empty: where one list of benefits is printed for several hadith (e.g. «أفاد الحديثان»), `content/commentary/` has the hadith it covers |
| `corrections` | Misprints found in the book: the printed words, the correction and the reason. The text shows the correction, and the printed words are kept here |
| `notes` | English notes from the checking |

The narrator biographies are in `content/narrators.json`, in printed order. Each has an `id`, its `section`, the `name` as printed in bold (with the kunya, if the book prints it there), the `biography` as printed, its `pages`, a cross-reference's `see` (the biography it sends the reader to), and any `corrections` and `notes` ([docs/narrators.md](docs/narrators.md), "The entry"). `content/narrator_links.json` links each hadith's isnad to them: by hadith, the linked words as the text writes them, which occurrence, the biography's `id`, and how the link was settled.

**Search** covers the hadith text only, as in v1: not the word meanings, benefits or titles (the owner's decision, 2026-10-17). The database has a simplified copy of the text for it (tashkeel removed, أ/إ/آ → ا, ة → ه, ى → ي). The app must simplify the search query exactly as the build script does, and shared test cases keep the two in step (`../database/simplify.json`).

## Layout

```
content/hadith/        the content, one JSON file per book (source of truth)
content/numbering.json where v1's hadith and chapters differ from the book's (step 3)
content/matn/          step 4: the decisions from checking each hadith's text against the scan
content/titles.json    step 4: the book and chapter titles as printed, read on the scan
content/short_titles.json  step 4: the short titles that aren't v1's (a phrase of each hadith)
content/roles.json     step 4: the speaker roles changed, as [phrase, role, n] per hadith
content/commentary/    step 5: the commentary transcribed, one JSON file per book, by hadith number (docs/transcription.md)
content/narrators.json step 6: the narrator biographies transcribed, in printed order (docs/narrators.md)
content/narrator_links.json  step 6: each hadith's isnad linked to the biographies, with the links decided by hand
content/introductions.json  step 7: each chapter's introduction, Nawawi's text before its first hadith (docs/introductions.md)
content/audit/         the v1 audit: the book's text for 30 v1 hadith and how v1 differs (the test set)
docs/audit.md          step 1: the audit's findings
docs/numbering.md      step 3: numbering, pages, chapters and titles
docs/matn.md           step 4: how the hadith text is checked, and the rules for the review rounds
docs/matn-review.md    step 4: the second reading, which judges the rounds' decisions against the scan
docs/transcription.md  step 5: the rules for transcribing the commentary, and how a round works
docs/narrators.md      step 6: the rules for transcribing the narrator biographies, how a round works, the linking, and the results
docs/introductions.md  step 7: the chapter introductions: what is taken, where the verses' text comes from, the format and the pilot
tools/                 the Python scripts (setup below)
tests/test_db.py       tests of the app's database, ../database/riyad.db
.venv/                 their Python environment (not in git)
.cache/                downloads and files the tools make again (not in git); nothing that can't be remade
.cache/book/nuzhat.pdf    the book's scans
.cache/aljam3/nuzhat.txt  the OCR text of the scans
.cache/sunnah/, .cache/hadith-api/   sunnah.com's Riyad al-Salihin and the collections, downloaded by the tools
.cache/fahl/              al-Fahl's edition of Riyad al-Salihin (Shamela's pages), and tools/riyad.py's comparisons
.cache/editions/risala/   al-Arna'ut's edition of Riyad al-Salihin (Shamela's pages), a witness for the titles
.cache/ocr/               Tesseract and its reading of the pages
```

## Getting the book

Both files come from the [waqfeya-library dataset](https://huggingface.co/datasets/ieasybooks-org/waqfeya-library) on Hugging Face (MIT license), the same files aljam3 serves. The book is in the folder `2ـ 213.6 (230) المسانيد الأخرى والجوامع/01433ـ نزهة المتقين شرح رياض الصالحين --- مصطفى سعيد الخن، مصطفى البغا، محي الدين مستو، علي الشربجي، محمد أمين لطفي.PDF/`. Download `الكتاب.pdf` from that folder under `pdf/` to `.cache/book/nuzhat.pdf`, and `الكتاب.txt` from the same folder under `txt/` to `.cache/aljam3/nuzhat.txt`. You can also use the download buttons on the [aljam3 page](https://aljam3.com/6507/17722/1). The tools download both on first use, and the cross-check sources too. `tools/ocr.py` fetches Tesseract into `.cache/ocr/` with `tools/fetch_ocr.sh` (Debian packages, nothing installed system-wide).

## Setting up

On Debian (or Ubuntu), the system Python will do (3.10 or newer). Tesseract can be installed with apt; if it isn't, `tools/ocr.py` unpacks it into `.cache/ocr/` on first use, without installing anything system-wide. The matn check's long run also needs Claude Code, logged in to the owner's Claude subscription.

On Windows, for the build and the tests only: `python -m venv .venv && .venv/Scripts/pip install -r tools/requirements.txt`, then `.venv/Scripts/python` wherever this README has `.venv/bin/python`.

```sh
python3 -m venv .venv && .venv/bin/pip install -r tools/requirements.txt
.venv/bin/python tools/matn.py compare   # first run: downloads the book and the sources, and reads every page with Tesseract
```

The first `compare` takes a while, because Tesseract reads the 1,278 hadith pages (10 minutes on the owner's 18 cores). After that it takes about two minutes, and the tools make it again whenever `tools/matn.py` or `tools/numbering.py` has changed, e.g. after a pull. Everything it downloads or makes goes to `.cache/`, and every tool makes again what it needs if `.cache/` is empty.

## Content tools

```sh
.venv/bin/python tools/locate.py 500                # the PDF pages where v1 hadith 500 is printed
.venv/bin/python tools/render_pages.py 440 442      # page images, in .cache/pages/
.venv/bin/python tools/zoom.py 441 0.30 0.35        # a closer look at part of a page
.venv/bin/python tools/audit.py show 500            # v1's text against the OCR text of its pages
.venv/bin/python tools/audit.py summary             # the audit's totals
.venv/bin/python tools/numbering.py --check          # the hadith numbering against the numbers the OCR kept
.venv/bin/python tools/chapters.py                   # v1's chapters against the book's chapter headings
.venv/bin/python tools/convert_v1.py --force         # rebuild content/hadith/ from v1 (steps 2 and 3)...
.venv/bin/python tools/matn.py apply --all           # ...then apply step 4's decisions again
.venv/bin/python tools/ocr.py                        # Tesseract's reading of the hadith pages, with positions
.venv/bin/python tools/matn.py compare               # step 4: list the words in doubt in every matn not yet checked
.venv/bin/python tools/matn.py next                  # the next round's hadith (up to 12), with crops of the scan
.venv/bin/python tools/matn.py apply                 # apply content/matn/inbox.json
.venv/bin/python tools/review.py next                # step 4's second reading: the next hadith to read again (docs/matn-review.md)
.venv/bin/python tools/review.py status              # how many are read again, and the changes so far
.venv/bin/python tools/riyad.py show ID ...          # a hadith's text beside Riyad al-Salihin's (al-Fahl's edition), word by word
.venv/bin/python tools/riyad.py judge                # every change and misprint of the second reading, weighed against al-Fahl's text
.venv/bin/python tools/riyad.py alone                # where the print stands alone against al-Fahl and v1 or sunnah.com, with a fix for each
.venv/bin/python tools/riyad.py weigh                # where the text's words and al-Fahl's differ: each witness's reading, and rule 8's
.venv/bin/python tools/short_titles.py check         # every short title is a phrase of its hadith
.venv/bin/python tools/roles.py check                # the speaker roles against al-Fahl's «»: what still disagrees
.venv/bin/python tools/roles.py show ID ...          # a hadith's pieces with their roles
.venv/bin/python tools/titles.py compare             # step 4's titles: each chapter's title against its heading in the OCR text
.venv/bin/python tools/titles.py next                # the next headings to read, cropped from the scan into one image
.venv/bin/python tools/titles.py weigh               # rule 8 for the titles: where the print's heading and al-Fahl's differ, the editions' votes
.venv/bin/python tools/titles.py weigh --record      # ...and the titles they give, kept in content/titles.json ("editions")
.venv/bin/python tools/commentary.py draft ID ...     # step 5: a hadith's commentary as the OCR text has it, split into meanings and benefits
.venv/bin/python tools/commentary.py next            # the next round's hadith (up to 6, or 4 pages): drafts in content/commentary/inbox.json, crops of the scan
.venv/bin/python tools/commentary.py done            # check the inbox and file it in content/commentary/NN.json
.venv/bin/python tools/commentary.py check           # check every transcribed hadith
.venv/bin/python tools/commentary.py score           # the pilot: the transcription against the audit's text, word by word
.venv/bin/python tools/misreads.py ligature|sin      # step 5's follow-ups: the words the rounds may have misread from the «هما» ligature or the toothless «سـ»
.venv/bin/python tools/misreads.py apply             # apply content/commentary/misreads.json, the decisions on them
.venv/bin/python tools/misreads.py crops             # crop each decided word from the scan, for the owner's review page
.venv/bin/python tools/narrators.py next             # step 6: the next 3 pages of biographies: drafts in content/narrators-inbox.json, crops of the scan
.venv/bin/python tools/narrators.py done             # check the inbox and file it in content/narrators.json (then `done --checked`)
.venv/bin/python tools/narrators.py check            # check every biography transcribed
.venv/bin/python tools/narrator_links.py propose     # link every hadith's isnad to the biographies (keeps the hand links) and list the names left open
.venv/bin/python tools/narrator_review.py            # the owner's review: .cache/narrator-review/items.json and crops of the scan
.venv/bin/python tools/introductions.py show 3       # step 7: a chapter's introduction in both editions, the print's OCR, and each quotation matched to the Qur'an
.venv/bin/python tools/introductions.py check        # every verse in content/introductions.json is the Qur'an's words over its span
.venv/bin/python tools/build_db.py                   # build the app's database, ../database/riyad.db
.venv/bin/python -m pytest tests                     # test it
```

## The rounds' long run

Steps 4–6 ran their rounds with `tools/long_run.sh`, a fresh Claude Code session per round that waits out the usage limits (`REVIEW=1`, `COMMENTARY=1` or `NARRATORS=1` picks the step). How each step used it is in its doc.

## Building the app's database

`tools/build_db.py` builds `../database/riyad.db` from `content/`, and checks the search simplification against `../database/simplify.json` first. The same content makes the same file. It is committed, so that the app can be built without these tools, and each commit of it adds its whole size to the repository: build it again when the app should get the latest content, not after every change. `tests/test_db.py` then tests the finished file against its plan and `content/` (`.venv/bin/python -m pytest tests`): run it after each build and before each commit of the file. [../database/README.md](../database/README.md) describes its tables and what the build and the tests check.
