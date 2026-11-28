"""Content step 4, the titles pass: the book and chapter titles against the headings on the scan.

Usage: python tools/titles.py compare          every chapter's title against its heading in the OCR text
       python tools/titles.py next [N ...]     the next chapters to read (or these), their headings in one image
       python tools/titles.py books            the book (كتاب) titles, with the pages they start on
       python tools/titles.py weigh [N ...]    rule 8 for the titles: each word where the print's heading and al-Fahl's
                                               differ, put to the other editions of Riyad al-Salihin (v1, al-Risala's;
                                               sunnah.com's for the books), the majority deciding and a tie keeping the
                                               print: .cache/titles-weighed.json
       python tools/titles.py weigh --record   write the titles it gives to content/titles.json ("editions")

v1's chapter titles have typos («الوضو ء») and v1 shortens many of them, the early ones most:
the book prints «باب الإخلاص وإحضار النية في جميع الأعمال والأقوال البارزة والخفية», v1 has
«الإخلاص و إحضار النية». The headings are set in a large display face with hardly any marks, so
only their words are checked, not their marks (docs/matn.md, "Book and chapter titles").

A chapter's heading is found in the OCR text (aljam3) by its number («١٥ - باب …») on the page
of its first hadith or the few before it; where the number was misread, by the «باب» line that
shares most words with v1's title. The heading runs on over the next lines until the chapter's
text starts. Where the OCR heading has v1's words, two independent readings agree, so the title
is accepted (`same`); every other one is read on the scan. Tesseract's words give the heading's
place on the page, so it can be cropped.

The decisions are in content/titles.json, which tools/convert_v1.py applies when it writes
content/hadith/: each chapter's title as printed, and each book's. Where the editions of Riyad al-Salihin
outvote the print's heading (rule 8 as the owner revised it on 2026-11-28, docs/matn.md), `editions` has the
title they give, with the printed heading and the reason, and the chapter or book gets it as a correction.
"""

import argparse
import json
import re
import sys
from pathlib import Path

from arabic import TASHKEEL, words
from chapters import DIGITS
from matn import tesseract_page
from numbering import page_lines
from sources import CACHE

ROOT = Path(__file__).resolve().parent.parent
CONTENT = ROOT / "content" / "hadith"
TITLES = ROOT / "content" / "titles.json"
OUT = CACHE / "titles.json"
NUMBERED = re.compile(r"^[-–ـ۔]?\s*([0-9٠-٩۰-۹ه]{1,3})\s*[-–ـ۔]\s*(باب\b.*)")
BAB = re.compile(r"^[-–ـ۔]?\s*([0-9٠-٩۰-۹ه]{1,3})?\s*[-–ـ۔]?\s*(باب\b.*)")
BEFORE = 8           # how many pages before its first hadith a chapter's heading is looked for
SHARE = 0.5          # share of v1's title words a heading found by its words must have
DPI = 160            # the headings' display face reads well at this resolution
# a line that starts the chapter's text, after its heading: a verse, Nawawi's words, a hadith
BODY_START = re.compile(r"^(قال|وقال|وعن|عن|وَعَنْ|عَنْ|قَالَ|وَقَالَ|«|\(|[0-9٠-٩۰-۹]+\s*$|PAGE_SEPARATOR)")


def chapters() -> list[dict]:
    out = []
    for f in sorted(CONTENT.glob("*.json")):
        b = json.loads(f.read_text(encoding="utf-8"))
        for c in b["chapters"]:
            out.append({"book": int(f.stem), "number": c["number"], "title": c["title"],
                        "page": c["hadith"][0]["page"], "first": c["hadith"][0]["id"]})
    return out


def heading_lines(page: int, i: int) -> list[str]:
    lines = page_lines(page)
    m = BAB.match(lines[i])
    out = [m.group(2)]
    for line in lines[i + 1:i + 4]:
        if not line or BODY_START.match(line) or len(words(line)) > 22:
            break
        out.append(line)
    return out


def find_heading(c: dict) -> dict | None:
    pages = range(c["page"], max(c["page"] - BEFORE, 1) - 1, -1)
    for p in pages:
        for i, line in enumerate(page_lines(p)):
            m = NUMBERED.match(line)
            if m and int(m.group(1).translate(DIGITS)) == c["number"]:
                return {"page": p, "line": i, "how": "number"}
    want = set(words(c["title"])) - {"باب"}
    best = None
    for p in pages:
        for i, line in enumerate(page_lines(p)):
            if not BAB.match(line) or len(line) > 160:
                continue
            got = set(words(" ".join(heading_lines(p, i))))
            share = len(want & got) / max(len(want), 1)
            if share >= SHARE and (best is None or share > best[0]):
                best = (share, {"page": p, "line": i, "how": "words"})
    return best[1] if best else None


def place(page: int, text: str) -> tuple[float, float, int] | None:
    """The heading's top and bottom on the page, from Tesseract's words, and how many of its words
    Tesseract has: the line that shares most words with the heading, and the lines above and below
    it that share words with it too, or open with «باب» (Tesseract often runs the first line of the
    display face together: «باباسحباب» for «باب استحباب»)."""
    ws = tesseract_page(page)
    if not ws:
        return None
    want = set(words(text)) - {"باب"}
    lines: dict[tuple, list[dict]] = {}
    for w in ws:
        lines.setdefault(w["line"], []).append(w)
    rows = sorted(lines.values(), key=lambda l: min(w["box"][1] for w in l))

    def score(row):
        return len({w["n"] for w in row} & want)

    def opens(row):
        return any(w["n"].startswith("باب") for w in row)

    k = max(range(len(rows)), key=lambda k: (score(rows[k]), opens(rows[k])))
    if score(rows[k]) == 0 and not opens(rows[k]):
        return None
    a = b = k
    while a > 0 and k - a < 3 and (score(rows[a - 1]) or (opens(rows[a - 1]) and not opens(rows[a]))):
        a -= 1
        if opens(rows[a]):
            break
    while b + 1 < len(rows) and b - a < 3 and score(rows[b + 1]) >= max(1, len(rows[b + 1]) // 3) \
            and not opens(rows[b + 1]):
        b += 1
    top = min(w["box"][1] for row in rows[a:b + 1] for w in row)
    bottom = max(w["box"][3] for row in rows[a:b + 1] for w in row)
    return top, bottom, sum(score(r) for r in rows[a:b + 1])


def search(c: dict) -> tuple[int, tuple] | None:
    """A heading the OCR text doesn't give: the page near the chapter's first hadith where
    Tesseract's lines share most words with v1's title."""
    best = None
    for p in range(c["page"], max(c["page"] - 3, 1) - 1, -1):
        got = place(p, c["title"])
        if got and got[2] and (best is None or got[2] > best[1][2]):
            best = (p, got)
    return best


def compare() -> list[dict]:
    rows = []
    for c in chapters():
        h = find_heading(c)
        row = {**c, "heading": None, "status": "not found"}
        if h:
            text = " ".join(heading_lines(h["page"], h["line"]))
            row.update(heading=text, heading_page=h["page"], how=h["how"])
            v1, ocr = words(c["title"]), words(text)
            if v1 and v1[0] != "باب":
                v1 = ["باب"] + v1
            row["status"] = "same" if v1 == ocr else "differs"
            row["missing"] = [w for w in ocr if w not in v1]   # in the OCR heading, not in v1's title
            row["extra"] = [w for w in v1 if w not in ocr]     # in v1's title, not in the OCR heading
            row["place"] = place(h["page"], text)
        else:
            found = search(c)
            if found and found[1][2] >= 2:
                row.update(heading_page=found[0], place=found[1], how="tesseract")
            else:  # the nearest page with a centered line: the first hadith's, the one before, after
                for q in (c["page"], c["page"] - 1, c["page"] + 1, c["page"] - 2):
                    if centered(q):
                        row.update(heading_page=q, how="centered")
                        break
        rows.append(row)
    OUT.write_text(json.dumps(rows, ensure_ascii=False, indent=0), encoding="utf-8")
    return rows


def centered(page_number: int) -> list[float]:
    """The tops of the page's centered short lines, as shares of the page: a heading's first line
    is set centered with wide margins, in the display face (p. 32's «٢ - باب التوبة» spans 0.40-0.60
    of the width). A page number is too narrow to count."""
    import pymupdf
    pix = doc()[page_number - 1].get_pixmap(dpi=60, colorspace=pymupdf.csGRAY)
    width, height, stride, data = pix.width, pix.height, pix.stride, pix.samples
    rows = []
    for y in range(height):
        line = data[y * stride:y * stride + width]
        xs = [x for x in range(width) if line[x] < 128]
        rows.append((xs[0] / width, xs[-1] / width) if xs else None)
    out, start = [], None
    for y, r in enumerate(rows + [None]):
        if r and start is None:
            start = y
        elif not r and start is not None:
            seg = [x for x in rows[start:y] if x]
            left, right = min(x[0] for x in seg), max(x[1] for x in seg)
            if (y - start) / height > 0.015 and 0.08 < right - left < 0.6 and left > 0.2 and right < 0.8 \
                    and abs((left + right) / 2 - 0.5) < 0.1:
                out.append(start / height)
            start = None
    return out


def clip(row: dict, others: list[dict]):
    """The heading's place on its page, full width: from the centered lines on the page (the
    k-th of them for the k-th chapter whose heading is on this page), or from Tesseract's place for
    it where it matches several words, with room below for the lines it runs on to; otherwise the
    top third of the page. The edges are moved out to the gaps between lines."""
    import pymupdf
    from zoom import Ink
    page = doc()[row["heading_page"] - 1]
    tops = centered(row["heading_page"])
    here = [o["number"] for o in others if o.get("heading_page") == row["heading_page"]]
    strong = row.get("place") and row["place"][2] >= 2
    if tops:
        if strong and len(tops) > len(here):
            top = min(tops, key=lambda t: abs(t - row["place"][0]))
        else:
            k = sorted(here).index(row["number"]) if row["number"] in here else 0
            top = tops[min(k, len(tops) - 1)]
        bottom = top + 0.17
    elif strong:
        top, bottom = row["place"][:2]
        bottom = max(bottom, top + 0.06)
    else:
        top, bottom = 0.0, 0.35
    ink = Ink(page)
    top, bottom = ink.snap(max(top - 0.05, 0), -1), ink.snap(min(bottom + 0.0, 1), 1)
    r = page.rect
    return page, pymupdf.Rect(r.x0, r.y0 + r.height * top, r.x1, r.y0 + r.height * bottom)


_doc = None


def doc():
    global _doc
    if _doc is None:
        import pymupdf
        from sources import pdf_path
        _doc = pymupdf.open(pdf_path())
    return _doc


def sheet(rows: list[dict], name: str) -> str:
    """The headings of these chapters stacked in one image, each with its chapter number in the
    margin, at DPI: the display face is large, so it reads well at a low resolution, and one image
    for several headings keeps a round short."""
    import pymupdf
    every = json.loads(OUT.read_text(encoding="utf-8"))
    parts = [(r["number"], *clip(r, every)) for r in rows if r.get("heading_page")]
    width = max(c.width for _, _, c in parts) + 40
    height = sum(c.height + 6 for _, _, c in parts)
    out_doc = pymupdf.open()
    page = out_doc.new_page(width=width, height=height)
    y = 0
    for number, src, c in parts:
        page.show_pdf_page(pymupdf.Rect(40, y, 40 + c.width, y + c.height), doc(), src.number, clip=c)
        page.insert_text((4, y + 18), str(number), fontsize=13, color=(0.8, 0, 0))
        y += c.height + 6
        page.draw_line((0, y - 3), (width, y - 3), color=(0.8, 0, 0), width=0.6)
    out = CACHE / "pages" / f"titles-{name}.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    page.get_pixmap(dpi=DPI).save(out)
    return str(out.relative_to(ROOT))


def record(read: dict) -> None:
    """Keep the titles read on the scan, without marks: the headings have hardly any, in a display
    face whose marks are hard to read. {"12": "باب …"} sets chapter 12's, {"book 2": "كتاب …"} a
    book's, {"note 12": "…"} a note on chapter 12 for the owner, {"misprint 12": [printed, correction,
    reason]} (or "misprint book 3") a misprint in a heading: the title has the correction."""
    kept = json.loads(TITLES.read_text(encoding="utf-8")) if TITLES.exists() else {}
    for key in ("books", "chapters", "notes", "misprints"):
        kept.setdefault(key, {})
    for k, v in read.items():
        if k.startswith("book "):
            kept["books"][k[5:]] = v
        elif k.startswith("note "):
            kept["notes"][k[5:]] = v
        elif k.startswith("misprint "):  # "misprint 12" or "misprint book 3": [printed, correction, reason]
            if len(v) != 3:
                raise ValueError(f"a misprint is [printed, correction, reason]: {v}")
            kept["misprints"][k[9:]] = v
        else:
            int(k)
            kept["chapters"][k] = " ".join(TASHKEEL.sub("", v).split())
    for key in ("books", "chapters", "notes", "misprints"):
        kept[key] = dict(sorted(kept[key].items(), key=lambda kv: (kv[0].startswith("book"), int(kv[0].split()[-1]))))
    TITLES.write_text(json.dumps(kept, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"chapters read: {len(kept['chapters'])}, books: {len(kept['books'])}, notes: {len(kept['notes'])},"
          f" misprints: {len(kept['misprints'])}")


def apply(books: dict[int, dict]) -> None:
    """Give the books and chapters built by tools/convert_v1.py (keyed by v1's book id) the titles
    read on the scan, with the misprints and notes kept beside them. A book the print gives no
    heading has the title None (see build_db.py for how the app gets it)."""
    if not TITLES.exists():
        return
    kept = json.loads(TITLES.read_text(encoding="utf-8"))
    for book_id, book in books.items():
        key = str(book_id)
        if key in kept["books"]:
            book["title"] = kept["books"][key]
        if f"book {key}" in kept["misprints"]:
            printed, correction, reason = kept["misprints"][f"book {key}"]
            book["corrections"] = [{"part": "title", "printed": printed, "correction": correction, "reason": reason}]
        if f"book {key}" in kept.get("editions", {}):
            printed, title, reason = kept["editions"][f"book {key}"]
            book["title"] = title
            book.setdefault("corrections", []).append({"part": "title", "printed": printed, "correction": title, "reason": reason})
        for c in book["chapters"]:
            n = str(c["number"])
            if n in kept["chapters"]:
                c["title"] = kept["chapters"][n]
            if n in kept["misprints"]:
                printed, correction, reason = kept["misprints"][n]
                c["corrections"] = [{"part": "title", "printed": printed, "correction": correction, "reason": reason}]
            if n in kept.get("editions", {}):
                printed, title, reason = kept["editions"][n]
                c["title"] = title
                c.setdefault("corrections", []).append({"part": "title", "printed": printed, "correction": title, "reason": reason})
            if n in kept["notes"]:
                c["notes"] = c.get("notes", []) + [kept["notes"][n]]


WEIGHED = CACHE / "titles-weighed.json"
# a paragraph after a heading that isn't the heading run on: a hadith's number, a verse, Nawawi's words or notes
NOT_HEADING = re.compile(r"^(\[?\s*[٠-٩]+|[{«]|و?قال|فيه|في الباب|تقدم|قد سبق|هذا الباب|اعلم|ق?ال)")


def edition_headings(pages: list[str]) -> tuple[dict[int, tuple[str, str]], list[str]]:
    """An edition's chapter headings as al-Maktaba al-Shamila serves it: {number: (heading, the paragraph after
    it, cut before a verse)}, and its book (كتاب) headings in order. A long heading can run on into the next
    paragraph (al-Fahl's chapter 109's «واستحباب لعق القصعة …»), so the comparison takes as much of that
    paragraph as matches (`heading`)."""
    import html
    from riyad import clean
    paras = []
    for page in pages:
        m = re.search(r'class="nass[^"]*"[^>]*>(.*?)(?:<hr><p class="hamesh">|</div>)', page, re.S)
        for p in re.findall(r"<p>(.*?)</p>", m.group(1), re.S) if m else []:
            p = re.sub(r'<span class="c2">\s*\([٠-٩]+\)\s*</span>', "", p)
            paras.append(re.sub(r"\s+", " ", clean(html.unescape(re.sub(r"<[^>]+>", "", p)))).strip())
    heads, books = {}, []
    for i, t in enumerate(paras):
        bare = TASHKEEL.sub("", t)
        m = re.match(r"^\[?\s*([٠-٩]+)\s*[-–]?\s*(باب\b.*?)\]?$", bare)
        if m:
            nxt = paras[i + 1] if i + 1 < len(paras) else ""
            nxt = "" if NOT_HEADING.match(TASHKEEL.sub("", nxt)) else re.split(r"\s*قَ?الَ?\s+اللهُ?\s+تَ?عَ?الَى", nxt)[0]
            n = int(m.group(1).translate(DIGITS))
            if n in heads:      # a number already seen, misprinted: al-Fahl's «٢٢٧» for chapter 277 (al-Risala's
                n = max(heads) + 1  # pages on Shamela run out of order, chapters 64-83 before 49-63, so not "below")
            heads[n] = (re.sub(r"^\[?\s*[٠-٩]+\s*[-–]?\s*|\]$", "", t), nxt)
        elif re.match(r"^\[?\s*(\(?[٠-٩]*\)?\s*-\s*)?كتاب\s", bare) and len(bare.split()) < 25:
            books.append(re.sub(r"^\[?\s*(\(?[٠-٩]*\)?\s*-\s*)?|\s*\([٠-٩]+\)|[\].\s]+$", "", t))
    return heads, books


def norm(s: str) -> list[str]:
    from arabic import normalize_word
    return [w for w in (normalize_word(x) for x in s.split()) if w]


def heading(printed: list[str], found: tuple[str, str]) -> tuple[list[str], str]:
    """An edition's heading as compared with the print's: its heading paragraph, and as much of the next as
    matches the print's best (none of it if that adds nothing)."""
    import difflib
    head, nxt = found
    a, more = norm(head), nxt.split()
    best, take = difflib.SequenceMatcher(None, printed, a, autojunk=False).ratio(), 0
    for k in range(1, len(more) + 1):
        r = difflib.SequenceMatcher(None, printed, a + norm(" ".join(more[:k])), autojunk=False).ratio()
        if r > best:
            best, take = r, k
    return a + norm(" ".join(more[:take])), " ".join([head] + more[:take])


WHOLE = 0.6         # below this share of words in common, a title is weighed whole, not word by word
MARGIN = 0.2        # how much nearer one heading an edition's must be to count for it


def plain_words(s: str) -> tuple[list[str], list[int]]:
    """A heading's words as a title keeps them, without marks or punctuation (ﷺ kept), and where the words
    `norm` compares are among them."""
    from arabic import normalize_word
    ws = [w for w in (re.sub(r"[،؛,.:()\[\]«»]", "", TASHKEEL.sub("", x)) for x in s.split()) if w]
    return ws, [k for k, w in enumerate(ws) if normalize_word(w)]


def build(title: str | None, ftext: str, places: list[dict]) -> str | None:
    """The title the places give: the print's words, with al-Fahl's (without marks) where the editions take them."""
    if places[0].get("whole"):
        return " ".join(plain_words(ftext)[0]) if places[0]["reading"] == "fahl" else title
    (pw, pi), (fw, fi) = plain_words(title), plain_words(ftext)
    span = lambda idx, ws, lo, hi: (idx[lo] if lo < len(idx) else len(ws), idx[hi - 1] + 1 if hi > lo else (idx[lo] if lo < len(idx) else len(ws)))
    out, k = [], 0
    for p in places:
        i1, i2, j1, j2 = p["at"]
        a0, a1 = span(pi, pw, i1, i2)
        out += pw[k:a0]
        if p["reading"] == "fahl":
            out += fw[slice(*span(fi, fw, j1, j2))]
        else:
            out += pw[a0:a1]
        k = a1
    return " ".join(out + pw[k:])


def same(x: list[str], y: list[str], raw: str) -> bool:
    """A difference rule 8 leaves alone in a title: riyad.left_alone's, except an alif more or less, which in a
    heading hides other words (chapter 258's «ونحوها» / «ونحوه», book 3's «آداب» / «أدب»)."""
    from riyad import left_alone
    if len(x) == len(y) and any(u != v and u.replace("ا", "") == v.replace("ا", "") for u, v in zip(x, y)):
        return False
    return left_alone(x, y, raw)


def says(seq: list[str], lo: int, hi: int, m: dict[int, int], w: list[str], other: list[str]) -> bool | None:
    """riyad.has, but a witness lacks words only where it has the words on both sides: v1 cuts many titles short
    (chapter 17's ends at «لحكم الله») and drops «باب» from the first 81, and a title that stops or starts there
    says nothing of the words beyond it."""
    from riyad import has
    r = has(seq, lo, hi, m, w, other)
    if (r is False or hi == lo) and not (lo - 1 in m and hi in m):
        return None
    return r


def weigh(numbers: list[int]) -> list[dict]:
    """Rule 8 for the book and chapter titles (docs/matn.md): every word where the print's heading and al-Fahl's
    differ, beyond spelling, with each other edition's reading there (v1, al-Risala's; sunnah.com's for the
    books, its data having no chapter headings), and the reading the majority gives, a tie keeping the print.
    They are Nawawi's own words, so the collections don't speak to them."""
    import difflib
    from riyad import has, mapping, side
    from sources import edition_pages, fahl_pages, sunnah_riyad, v1_hadiths, SUNNAH_PATH
    kept = json.loads(TITLES.read_text(encoding="utf-8"))
    fahl, fahl_books = edition_headings(fahl_pages())
    risala, risala_books = edition_headings(edition_pages("risala"))
    v1 = v1_hadiths()
    doors = {h["door_id"]: h["door"] for h in v1.values()}
    v1_books = {h["book_id"]: h["book"] for h in v1.values()}
    sunnah_riyad()
    sunnah_books = [c["arabic"] for c in json.loads(SUNNAH_PATH.read_text(encoding="utf-8"))["chapters"]]
    olds = {c["number"]: c["old_id"] for f in sorted(CONTENT.glob("*.json"))
            for c in json.loads(f.read_text(encoding="utf-8"))["chapters"]}
    items = []      # (key, the print's heading, al-Fahl's (words, text), {witness: words})
    for n, title in sorted(kept["chapters"].items(), key=lambda kv: int(kv[0])):
        if (numbers and int(n) not in numbers) or int(n) not in fahl:
            continue
        p = norm(title)
        wits = {"v1": norm(re.sub(r"<[^>]+>", "", doors.get(olds.get(int(n)), "") or ""))}
        if int(n) in risala:
            wits["al-Risala"] = heading(p, risala[int(n)])[0]
        items.append((n, title, heading(p, fahl[int(n)]) + (norm(" ".join(fahl[int(n)])),), wits))
    if not numbers:
        def best(p: list[str], options: list[str]) -> str:
            """The edition's book heading that begins most like the print's (book 5's «كتاب آداب النوم» is al-Fahl's
            «كتاب آداب النوم والاضطجاع …», not «كتاب آداب السفر»), or "" if none comes near: that edition has no
            such heading (al-Risala's has no «كتاب الاستغفار»)."""
            score = lambda o: (difflib.SequenceMatcher(None, p, norm(o)[:len(p)], autojunk=False).ratio(),
                               difflib.SequenceMatcher(None, p, norm(o), autojunk=False).ratio())
            top = max(options, key=score, default="")
            return top if top and score(top)[0] >= 0.6 else ""
        for key, title in kept["books"].items():
            if key == "1":      # chapters 1-83 have no كتاب heading in any edition; «المقدمات» is the owner's choice
                continue
            p = norm(title or v1_books.get(int(key), ""))     # a book the print gives no heading: found by v1's
            f = best(p, fahl_books)
            if not f:
                continue
            wits = {"v1": norm(v1_books.get(int(key), "")), "al-Risala": norm(best(p, risala_books)),
                    "sunnah.com": norm(best(p, sunnah_books))}
            items.append((f"book {key}", title, (norm(f), f, norm(f)), wits))
    rows = []
    ratio = lambda u, v: difflib.SequenceMatcher(None, u, v, autojunk=False).ratio() if u and v else 0.0
    run = lambda seq, sub: len(sub) >= 2 and any(seq[k:k + len(sub)] == sub for k in range(len(seq) - len(sub) + 1))
    for key, title, (b, ftext, full), wits in items:
        a = norm(title or "")
        if ratio(a, b) < WHOLE:
            # a heading of other words altogether (chapter 232's «باب فضل الاعتكاف», al-Fahl's «باب الاعتكاف في
            # رمضان»), or none in the print (book 20): each edition is with the heading it is nearer to, by a margin
            place = {"print": title or "", "fahl": ftext, "whole": True}
            for name, w in wits.items():
                rp, rf = ratio(a, w), ratio(b, w)
                place[name] = "text" if rp - rf >= MARGIN else "fahl" if rf - rp >= MARGIN else None
                if not a and not w:     # no heading here, as in the print
                    place[name] = "text"
            places = [place]
        else:
            places = []
            for tag, i1, i2, j1, j2 in difflib.SequenceMatcher(None, a, b, autojunk=False).get_opcodes():
                x, y = a[i1:i2], b[j1:j2]
                if tag == "equal" or same(x, y, title + " " + ftext):
                    continue
                if (x and not y and run(full, x)) or (y and not x and run(a, y)):
                    continue        # word order: the same words elsewhere (chapter 168's last clause)
                place = {"print": " ".join(x), "fahl": " ".join(y), "at": [i1, i2, j1, j2]}
                for name, w in wits.items():
                    ma, mb = mapping(a, w), mapping(b, w)
                    test = says if name == "v1" else has     # only v1 cuts its titles short
                    place[name] = side((test(a, i1, i2, ma, w, y), test(b, j1, j2, mb, w, x)))
                places.append(place)
        for place in places:
            t = 1 + sum(place[n] == "text" for n in wits)      # the print's reading, a heading or none
            f = 1 + sum(place[n] == "fahl" for n in wits)
            place["reading"] = "fahl" if f > t else "print"
            place["votes"] = [t, f]
        if places:
            row = {"key": key, "print": title, "fahl": ftext, "places": places, "title": build(title, ftext, places),
                   "witnesses": {n: " ".join(w) for n, w in wits.items()}}
            # a title the places give that no edition has (chapter 14's «باب في الاقتصاد في الطاعة», al-Fahl's and
            # al-Risala's «في» with the print's and v1's «الطاعة») isn't Nawawi's in any witness: the print's stays
            bare = lambda ws: ws[1:] if ws[:1] == ["باب"] else ws       # v1 drops «باب» from the first 81
            heard = [bare(b)] + [bare(w) for w in wits.values()]
            if row["title"] != title and row["title"] and bare(norm(row["title"])) not in heard:
                row["mixed"], row["title"] = row["title"], title
            rows.append(row)
    WEIGHED.write_text(json.dumps(rows, ensure_ascii=False, indent=1), encoding="utf-8")
    return rows


def reason(row: dict, misprint: str | None = None) -> str:
    """Why a title takes the editions' words, for its correction record (`misprint`: the print's words, where
    they were a misprint corrected before)."""
    names = lambda ns: (", ".join(ns[:-1]) + " and " + ns[-1]) if len(ns) > 1 else ns[0]
    call = {"v1": "v1", "al-Risala": "al-Risala's edition", "sunnah.com": "sunnah.com"}
    out = [f"The print's «{misprint}» is a misprint." if misprint else ""]
    for p in row["places"]:
        if p["reading"] != "fahl":
            continue
        who = ["al-Fahl's edition"] + [call[n] for n in row["witnesses"] if p[n] == "fahl"]
        against = [call[n] for n in row["witnesses"] if p[n] == "text"]
        verb = "has" if len(who) == 1 else "have"
        if p.get("whole"):
            what = f"head it «{row['title']}»" if row["print"] else f"head these chapters «{row['title']}»"
        else:
            i1, i2, j1, j2 = p["at"]
            (pw, pi), (fw, fi) = plain_words(row["print"]), plain_words(row["fahl"])
            x = " ".join(pw[pi[i1]:pi[i2 - 1] + 1]) if i2 > i1 else ""
            y = " ".join(fw[fi[j1]:fi[j2 - 1] + 1]) if j2 > j1 else ""
            what = (f"{verb} «{y}»" if misprint else f"{verb} «{y}» for «{x}»") if x and y else f"{verb} «{y}»" if y else f"{verb} no «{x}»"
        rest = ""
        if against:
            v = "has" if len(against) == 1 else "have"
            rest = f"; {names(against)} {v} the print's" if row["print"] else f"; {names(against)} {v} no heading here, as the print has none"
        out.append(f"{names(who)} {what}{rest}.")
    return (" ".join(x for x in out if x) + " Where the print's heading and al-Fahl's differ, the editions of Riyad"
            " al-Salihin decide by majority (the print, v1, al-Risala's and al-Fahl's, and sunnah.com's for the books),"
            " a tie keeping the print (rule 8, as the owner revised it on 2026-11-28).")


def record_weighed(rows: list[dict]) -> int:
    """Write the titles `weigh` gives, where they aren't the print's, to content/titles.json ("editions")."""
    kept = json.loads(TITLES.read_text(encoding="utf-8"))
    editions = dict(kept.get("editions", {}))
    for r in rows:
        if r["title"] == r["print"]:
            continue
        if r["key"] in kept["misprints"]:
            # a misprint corrected: the editions give the correction (book 3's «آدب»: «أدب», not «آداب»)
            printed = kept["misprints"][r["key"]][0]
            kept["misprints"][r["key"]] = [printed, r["title"], reason(r, printed)]
            store, k = (kept["books"], r["key"].split()[1]) if r["key"].startswith("book") else (kept["chapters"], r["key"])
            store[k] = r["title"]
        else:
            editions[r["key"]] = [r["print"] or "", r["title"], reason(r)]
    kept["editions"] = dict(sorted(editions.items(), key=lambda kv: (kv[0].startswith("book"), int(kv[0].split()[-1]))))
    TITLES.write_text(json.dumps(kept, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    return len(editions)


def main() -> None:
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="cmd", required=True)
    sub.add_parser("compare")
    sub.add_parser("books")
    w = sub.add_parser("weigh")
    w.add_argument("numbers", type=int, nargs="*")
    w.add_argument("--record", action="store_true")
    sub.add_parser("record", help="merge {number: title as printed} from stdin into content/titles.json")
    n = sub.add_parser("next")
    n.add_argument("numbers", type=int, nargs="*")
    n.add_argument("--count", type=int, default=8)
    args = parser.parse_args()
    if args.cmd == "compare":
        rows = compare()
        for s in ("same", "differs", "not found"):
            print(f"{s}: {sum(r['status'] == s for r in rows)}")
        return
    if args.cmd == "record":
        record(json.load(sys.stdin))
        return
    if args.cmd == "weigh":
        rows = weigh(args.numbers)
        for r in rows:
            print(f"{r['key']}: " + "; ".join(f"«{p['print']}» / al-Fahl «{p['fahl']}»: {p['reading']} "
                                             f"({', '.join(f'{n} {p[n] or "-"}' for n in r['witnesses'])})" for p in r["places"]))
        n = sum(len(r["places"]) for r in rows)
        f = sum(p["reading"] == "fahl" for r in rows for p in r["places"])
        print(f"{n} places in {len(rows)} titles: the print's reading {n - f}, al-Fahl's {f} → {WEIGHED}")
        if args.record:
            print(f"{record_weighed(rows)} titles take the editions' words → {TITLES.relative_to(ROOT)}")
        return
    rows = {r["number"]: r for r in json.loads(OUT.read_text(encoding="utf-8"))}
    if args.cmd == "books":
        for f in sorted(CONTENT.glob("*.json")):
            b = json.loads(f.read_text(encoding="utf-8"))
            print(f.stem, b["chapters"][0]["number"], b["chapters"][0]["hadith"][0]["page"], b["title"])
        return
    done = json.loads(TITLES.read_text(encoding="utf-8")).get("chapters", {}) if TITLES.exists() else {}
    ids = args.numbers or [k for k in rows if str(k) not in done][:args.count]
    if not ids:
        print(f"all {len(rows)} chapters' headings are read (content/titles.json)")
        return
    for k in ids:
        r = rows[k]
        print(f"{k} p{r.get('heading_page')} v1: {r['title']}")
        if r["status"] != "same":
            print(f"    OCR: {r['heading']}")
    print(sheet([rows[k] for k in ids], f"{ids[0]:03d}-{ids[-1]:03d}"))


if __name__ == "__main__":
    sys.exit(main())
