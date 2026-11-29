"""Content step 6: transcribe the narrator biographies at the end of Nuzhat al-Muttaqin (docs/narrators.md).

Usage: python tools/narrators.py next [--pages 3]   the next pages to transcribe: the drafts of their entries go to
                                                     content/narrators-inbox.json, with crops of the scan
       python tools/narrators.py done [--checked]   check the inbox and file its entries in content/narrators.json
       python tools/narrators.py check              check every entry filed
       python tools/narrators.py draft PAGE ...     print the OCR text's draft of these pages
       python tools/narrators.py left               how many pages are left to transcribe, of all

The biographies are chapter 373 of the book (p. 1297–1341), after the last hadith and before the indexes. It has four
sections: names (الأسماء), kunyas (الكنى), those known as «ابن فلان», and the compilers of the collections
(تراجم المخرجين). The first two are under letter headings. Each entry is one paragraph: the name in bold, a colon,
and the biography. Most entries of the last three sections only send the reader to the biography under the name.

The OCR text (aljam3) is the draft. On these pages it is rougher than on the commentary's: it breaks some lines into
fragments it prints apart («انه», «حج», «بن»), runs two entries into one line, and misreads the letter headings.
The draft is split where a line (or a sentence) starts with a name and a colon; the round corrects it against crops
of the scan (docs/narrators.md has the rules).
"""

import argparse
import json
import re
from functools import cache

import pymupdf

import matn
from arabic import normalize_word, words
from numbering import page_lines
from sources import CACHE, ROOT, pdf_path

FIRST, LAST = 1297, 1341          # the chapter's pages
KEPT = ROOT / "content" / "narrators.json"
INBOX = ROOT / "content" / "narrators-inbox.json"
CROPS = CACHE / "narrator-crops"
CROP_DPI = 300
CHUNK = 0.3                       # the most of a page's height one crop shows, so the Read tool doesn't scale it down
FIELDS = ("section", "name", "biography", "pages", "corrections", "notes")
KEPT_FIELDS = ("id",) + FIELDS
SECTIONS = {1: "الأسماء", 2: "الكنى", 3: "فيمن عرف بابن فلان", 4: "تراجم المخرجين"}
ALLOWED = re.compile(r"[ء-غف-يً-ْٰٱ٠-٩ﷺ «»()\[\]﴿﴾،؛؟:.\-/!…\"]")
YEAR = re.compile(r"(?<=[٠-٩]) ?هـ")   # «سنة ٥٣ هـ»: the hijri year's sign, with its tail (as in the commentary)
NAMEISH = {"بن", "بنت", "ابن", "ابو", "ابي", "ام"}
JUNK = re.compile(r"[A-Za-zͰ-Ͽ<>=*_|•·∙●۰-۹]+")


# ---------------------------------------------------------------- the OCR draft

def tidy(text: str) -> str:
    text = JUNK.sub(" ", text)
    text = re.sub(r"\s*([،؛:.؟])\s*", r" \1 ", text)   # the book's punctuation, with a space on each side
    text = re.sub(r"\s*([(«])\s*", r" \1 ", text)
    text = re.sub(r"\s*([)»])\s*", r" \1 ", text)
    return " ".join(text.split())


def heading(line: str) -> tuple[str, str] | None:
    """("section", "N"), ("letter", "") or ("chapter", "") if the line is a heading, else None. The letter headings
    aren't kept: they are the alphabet, and each entry's name gives its letter."""
    if "تراجم الرواة" in line:
        return "chapter", ""
    m = re.fullmatch(r"([١-٤1-4])\s*-\s*(.{2,30})", line)
    if m:
        return "section", str("١٢٣٤1234".index(m.group(1)) % 4 + 1)
    if re.fullmatch(r"\(\s*[^\s()]{1,3}\s*\)", line):
        return "letter", ""
    return None


def is_name(part: str, section: int) -> bool:
    """The words before a colon look like an entry's name."""
    ws = part.split()
    if not 1 <= len(ws) <= 16 or not re.match(r"[ء-ي]", part):
        return False
    norm = {normalize_word(w) for w in ws}
    return bool(norm & NAMEISH) or section >= 3 or len(ws) <= 4


def split_line(line: str, section: int) -> list[tuple[bool, str]]:
    """A line as (starts an entry?, text) parts: it starts one where its words before the first colon are a name, and
    a sentence after a full stop starts another where its words before a colon are a name with «بن» or «بنت»."""
    out = []
    head, colon, _ = line.partition(":")
    start = bool(colon) and is_name(head.strip(), section)
    rest = line
    parts = []
    # sentences after a full stop that open with «… بن … :»
    for m in re.finditer(r"\.\s+((?:\S+\s+){1,8}?):", line):
        name = m.group(1).strip()
        if {normalize_word(w) for w in name.split()} & {"بن", "بنت"} and len(name.split()) <= 8:
            parts.append(m.start(1))
    last = 0
    for k in parts:
        out.append((start if last == 0 else True, rest[last:k].strip()))
        last = k
    out.append((start if last == 0 else True, rest[last:].strip()))
    return [p for p in out if p[1]]


@cache
def page_draft(n: int) -> tuple[list[dict], str, dict]:
    """The draft entries that start on page n, the text above its first entry (the end of the entry before), and the
    section in force after the page, from the headings the OCR text has on it and the pages before."""
    section = 1 if n == FIRST else page_draft(n - 1)[2]["section"]
    entries, before = [], []
    lines = page_lines(n)
    for line in lines:
        h = heading(line) if line else None
        if not h and not re.search(r"[ء-ي].*[ء-ي]", line):
            continue                                    # page numbers, bullets and stray marks
        if h:
            kind, value = h
            if kind == "section":
                section = int(value)
            continue
        if re.match(r"\(\s*[1١]\s*\)\s*\S", line) and len(line.split()) > 5:
            continue                                    # the footnote on the chapter's first page
        for starts, text in split_line(line, section):
            if starts:
                name, _, bio = text.partition(":")
                entries.append({"section": section, "name": tidy(name),
                                "biography": tidy(bio), "pages": [n], "corrections": [], "notes": []})
            elif entries:
                entries[-1]["biography"] = (entries[-1]["biography"] + " " + tidy(text)).strip()
            else:
                before.append(tidy(text))
    for e in entries:  # the OCR text of these pages drops most full stops at the end of a paragraph
        if not e["biography"].endswith("."):
            e["biography"] = (e["biography"] + " .").strip()
    return entries, " ".join(before), {"section": section}


# ---------------------------------------------------------------- crops

def crops(n: int, top_only: bool = False) -> list[str]:
    """Page n's text (without its footnotes) cut into crops at the gaps between lines; only the first if top_only."""
    from zoom import Ink
    doc = pymupdf.open(pdf_path())
    CROPS.mkdir(parents=True, exist_ok=True)
    page = doc[n - 1]
    ink = Ink(page)
    lines = matn.page_lines_ink(ink)
    top = max(0.0, (lines[0][0] if lines else 0.0) - 0.005)
    bottom = matn.text_bottom(page, ink, top)
    rows = matn.text_rows(ink)
    cuts = []
    while bottom - top > CHUNK + 0.03:
        y = matn.cut(rows, top + CHUNK - 0.06, top + CHUNK)
        cuts.append((top, y))
        top = y
    cuts.append((top, bottom))
    if top_only:
        cuts = cuts[:1]
    r = page.rect
    paths = []
    for k, (a, b) in enumerate(cuts, 1):
        clip = pymupdf.Rect(r.x0, r.y0 + r.height * a, r.x1, r.y0 + r.height * b)
        path = CROPS / f"p{n:04d}-{k}.png"
        page.get_pixmap(dpi=CROP_DPI, clip=clip, colorspace=pymupdf.csGRAY).save(path)
        paths.append(f"{path.relative_to(ROOT)} (p. {n}, {a:.2f}–{b:.2f})")
    return paths


# ---------------------------------------------------------------- the transcription

def load() -> dict:
    if KEPT.exists():
        return json.loads(KEPT.read_text(encoding="utf-8"))
    return {"chapter": "باب تراجم الرواة من الرجال والنساء", "sections": {str(k): v for k, v in SECTIONS.items()},
            "transcribed_to_page": FIRST - 1, "narrators": []}


def save(path, data: dict) -> None:
    path.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")


def inbox() -> dict | None:
    return json.loads(INBOX.read_text(encoding="utf-8")) if INBOX.exists() else None


def left() -> int:
    return LAST - load()["transcribed_to_page"]


def problems(e: dict, where: str) -> list[str]:
    out = []
    want = KEPT_FIELDS if "id" in e else FIELDS
    if set(e) - set(want) - {"see"} or any(f not in e for f in want):
        return [f"{where}: fields must be {', '.join(want)}"]
    if e["section"] not in SECTIONS:
        out.append(f"{where}: section is 1–4")
    pages = e["pages"]
    if not (isinstance(pages, list) and 1 <= len(pages) <= 2 and all(isinstance(p, int) for p in pages)
            and pages == sorted(pages) and FIRST <= pages[0] <= LAST and pages[-1] <= LAST and len(set(pages)) == len(pages)):
        out.append(f"{where}: pages: [first] or [first, last], the PDF pages it is printed on")
    if not e["name"].strip() or not e["biography"].strip():
        out.append(f"{where}: name and biography are both needed")
    for field in ("name", "biography"):
        t = e[field]
        bad = sorted(set(ALLOWED.sub("", YEAR.sub("", t))))
        if bad:
            out.append(f"{where}.{field}: characters the book doesn't print: {' '.join(f'U+{ord(c):04X}' for c in bad)}")
        if "  " in t or t != t.strip():
            out.append(f"{where}.{field}: extra spaces")
    if e["name"].rstrip().endswith(":"):
        out.append(f"{where}.name: without its colon")
    if not e["biography"].endswith("."):
        out.append(f"{where}.biography: ends with « .»")
    for c in e["corrections"]:
        if set(c) != {"part", "printed", "correction", "reason"}:
            out.append(f"{where}.corrections: each is {{part, printed, correction, reason}}")
            continue
        if c["part"] not in ("name", "biography") or e.get(c["part"], "").count(c["printed"]) != 1:
            out.append(f"{where}.corrections: «{c['printed']}» must occur once in its part, name or biography")
    if not isinstance(e["notes"], list):
        out.append(f"{where}.notes: a list")
    return out


def corrected(e: dict) -> dict:
    """The entry with its corrections applied: the text the app shows."""
    e = dict(e)
    for c in e.get("corrections", []):
        e[c["part"]] = e[c["part"]].replace(c["printed"], c["correction"])
    return e


def missing(box: dict) -> list[tuple[int, str]]:
    """Runs of four or more OCR words of the round's pages that the entries don't have: text the round may have left
    out. A word counts as found where it and the word before or after it are side by side in the entries."""
    a, b = box["pages"]
    ocr = []
    for n in range(a, b + 1):
        entries, before, _ = page_draft(n)
        if n > a and before:
            ocr += [(n, w) for w in words(before)]
        for e in entries:
            ocr += [(n, w) for w in words(e["name"] + " " + e["biography"])]
    if b < LAST:
        ocr += [(b + 1, w) for w in words(page_draft(b + 1)[1])]
    have = []
    for e in box["entries"]:
        have += words(e["name"] + " " + e["biography"]) + [""]
    pairs = set(zip(have, have[1:]))
    found = [((i > 0 and (ocr[i - 1][1], w) in pairs) or (i + 1 < len(ocr) and (w, ocr[i + 1][1]) in pairs))
             for i, (_, w) in enumerate(ocr)]
    out, run = [], []
    for (n, w), ok in zip(ocr + [(0, "")], found + [True]):
        if ok:
            if len(run) >= 4:
                out.append((run[0][0], " ".join(x for _, x in run)))
            run = []
        else:
            run.append((n, w))
    return out


# ---------------------------------------------------------------- commands

def cmd_next(count: int) -> None:
    box = inbox()
    if box:
        print(f"content/narrators-inbox.json already holds p. {box['pages'][0]}–{box['pages'][1]}: finish them, "
              f"then run `done`.")
    else:
        data = load()
        a = data["transcribed_to_page"] + 1
        if a > LAST:
            print("All the biographies are transcribed.")
            return
        b = min(LAST, a + count - 1)
        prev = data["narrators"][-1] if data["narrators"] else None
        entries = []
        for n in range(a, b + 1):
            es, _, _ = page_draft(n)
            entries += [dict(e) for e in es]
        box = {"pages": [a, b], "entries": entries}
        save(INBOX, box)
    a, b = box["pages"]
    print(f"p. {a}–{b}: {len(box['entries'])} entries in the draft (content/narrators-inbox.json)")
    for n in range(a, b + 1):
        for p in crops(n):
            print(f"crop: {p}")
    if b < LAST:
        for p in crops(b + 1, top_only=True):
            print(f"crop: {p}  (the next page's top: only the end of p. {b}'s last entry, if it runs on)")
    print(f"\nPages left after these: {LAST - b}")


def cmd_done(checked: bool) -> None:
    box = inbox()
    if not box:
        raise SystemExit("content/narrators-inbox.json is empty")
    a, b = box["pages"]
    bad = []
    for k, e in enumerate(box["entries"]):
        bad += problems(e, f"entries.{k}")
        if not bad and not a <= e["pages"][0] <= b:
            bad.append(f"entries.{k}: it starts on p. {e['pages'][0]}, outside the round's p. {a}–{b}")
    data = load()
    prev = data["narrators"][-1] if data["narrators"] else None
    order = ([(prev["section"], prev["pages"][0])] if prev else []) + [(e["section"], e["pages"][0]) for e in box["entries"]]
    if order != sorted(order):
        bad.append("entries: in printed order, by section and page")
    for p in bad:
        print(p)
    if bad:
        raise SystemExit("Nothing filed: fix these in content/narrators-inbox.json and run `done` again.")
    gaps = missing(box)
    if gaps and not checked:
        print("The OCR text of these pages has words the entries don't. Find each on the crops: a footnote, a page "
              "number, a heading, or a fragment the OCR read twice can be left out; anything of an entry must be in it.")
        for n, run in gaps:
            print(f"  p. {n}: {run}")
        raise SystemExit("Nothing filed yet: when every one is checked, run `done --checked`.")
    nid = (prev["id"] if prev else 0) + 1
    for e in box["entries"]:
        data["narrators"].append({"id": nid, **{f: e[f] for f in FIELDS}})
        nid += 1
    data["transcribed_to_page"] = b
    save(KEPT, data)
    INBOX.unlink()
    print(f"filed {len(box['entries'])} entries of p. {a}–{b}; pages left: {left()}")


def cmd_check() -> None:
    data = load()
    n = 0
    for k, e in enumerate(data["narrators"]):
        if e["id"] != k + 1:
            print(f"#{e['id']}: ids run 1, 2, 3… in printed order")
        for p in problems(e, f"#{e['id']}"):
            print(p)
            n += 1
    print(f"{len(data['narrators'])} entries, to p. {data['transcribed_to_page']}; {n} problems")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("cmd", choices=["next", "done", "check", "draft", "left"])
    parser.add_argument("pages_", type=int, nargs="*", metavar="PAGE")
    parser.add_argument("--pages", type=int, default=3)
    parser.add_argument("--checked", action="store_true")
    args = parser.parse_args()
    if args.cmd == "next":
        cmd_next(args.pages)
    elif args.cmd == "done":
        cmd_done(args.checked)
    elif args.cmd == "check":
        cmd_check()
    elif args.cmd == "draft":
        for n in args.pages_ or range(FIRST, LAST + 1):
            entries, before, state = page_draft(n)
            print(f"=== p. {n}" + (f" · above the first entry: {before}" if before else ""))
            for e in entries:
                print(f"[{e['section']}] {e['name']} : {e['biography'][:90]}")
    else:
        print(f"{left()} pages left of {LAST - FIRST + 1}")


if __name__ == "__main__":
    main()
