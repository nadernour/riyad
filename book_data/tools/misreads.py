"""Find and fix the commentary's words the rounds misread from two shapes of this print (docs/transcription.md, "Misprints").
Usage: python tools/misreads.py ligature        list every «ـها» after a joining letter where a dual is near: .cache/misreads/ligature.json
       python tools/misreads.py sin             list every word where the print's toothless «سـ» may have been read «م» or «ص»:
                                                .cache/misreads/sin.json
       python tools/misreads.py show KIND [N]   print the candidates of a list compactly, to decide them (N: from that one on)
       python tools/misreads.py apply           apply content/commentary/misreads.json to the commentary's text
       python tools/misreads.py crops           crop each decided word from the scan, for the owner's review page

Neither shape can be read off the scan by its outline: the tight «هما» ligature looks like «ها», and the toothless «سـ» like
«مـ» or «صـ». So a candidate is decided by the sense of its sentence, and the decisions are kept, with their reasons, in
content/commentary/misreads.json, as a list of
  {"key": "1022:meanings.1.meaning:3", "id": 1022, "part": "meanings.1.meaning", "nth": 3,
   "kind": "ligature" | "sin", "read": "منها", "text": "منهما", "reason": "…", "priority": 1-3}
`nth` counts the words of the part (from 0) when the candidate was listed; `read` is the word as the round wrote it, `text`
the word as meant (the same word where the round's reading stands). `apply` changes every word whose `text` differs from
`read`, and adds a note to the hadith; it can be run again, since a word already changed is left alone.
"""

import json
import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "tools"))

COMMENTARY = ROOT / "content" / "commentary"
HADITH = ROOT / "content" / "hadith"
DECISIONS = COMMENTARY / "misreads.json"
OUT = ROOT / ".cache" / "misreads"

MARKS = re.compile(r"[ً-ْٰـ]")
PUNCT = "«»():،.؛؟,!…"
NON_JOINING = set("اأإآدذرزوؤءة")
DUAL_WORDS = set("كلا كلتا كليهما كلاهما اثنين اثنان الاثنين اثنتين اثنتان".split())
NOT_DUAL = set("كان أن إن بين حين الذين الدين يكون تكون لكن الإيمان بيان الإنسان الرحمن المسلمين المؤمنين الصالحين "
               "النبيين العالمين سنين المشركين الآخرين الناس".split())


def bare(word: str) -> str:
    return MARKS.sub("", word).strip(PUNCT)


def load_commentary() -> dict[int, dict]:
    out = {}
    for path in sorted(COMMENTARY.glob("[0-9][0-9].json")):
        out.update({int(k): v for k, v in json.loads(path.read_text(encoding="utf-8")).items()})
    return out


def load_matn() -> dict[int, str]:
    out = {}
    for path in sorted(HADITH.glob("[0-9][0-9].json")):
        for chapter in json.loads(path.read_text(encoding="utf-8"))["chapters"]:
            for h in chapter["hadith"]:
                out[h["id"]] = "".join(p["text"] for p in h["matn"])
    return out


def parts(e: dict):
    """(part, text) for every text of an entry, in its order."""
    if e["see"]:
        yield "see", e["see"]
    for i, m in enumerate(e["meanings"]):
        yield f"meanings.{i}.term", m["term"]
        yield f"meanings.{i}.meaning", m["meaning"]
    for i, b in enumerate(e["benefits"]):
        yield f"benefits.{i}", b


def get(e: dict, part: str) -> str:
    a = part.split(".")
    if a[0] == "see":
        return e["see"]
    if a[0] == "benefits":
        return e["benefits"][int(a[1])]
    return e["meanings"][int(a[1])][a[2]]


def put(e: dict, part: str, text: str) -> None:
    a = part.split(".")
    if a[0] == "see":
        e["see"] = text
    elif a[0] == "benefits":
        e["benefits"][int(a[1])] = text
    else:
        e["meanings"][int(a[1])][a[2]] = text


def corpus(entries: dict[int, dict], matn: dict[int, str]) -> Counter:
    words = Counter()
    for e in entries.values():
        for _, text in parts(e):
            words.update(bare(w) for w in text.split())
    for text in matn.values():
        words.update(bare(w) for w in text.split())
    return words


def dual_words(text: str, words: Counter) -> list[str]:
    """The words of a text that may be duals: «هما», «ـكما» (not «كما» itself), «كلا», a word in -تان/-تين, or one in -ان/-ين
    whose stem is a word."""
    out = []
    for w in map(bare, text.split()):
        if w in DUAL_WORDS or w.endswith(("هما", "تان", "تين")) or (w.endswith("كما") and len(w) > 4):
            out.append(w)
        elif w.endswith(("ان", "ين")) and w not in NOT_DUAL and len(w) > 4 and not w[:-2].endswith("ي"):
            stem = w[:-2]
            if words.get(stem, 0) + words.get(stem + "ة", 0) >= 2:
                out.append(w)
    return out


def ligature() -> list[dict]:
    entries, matn = load_commentary(), load_matn()
    words = corpus(entries, matn)
    matn_words = {i: {bare(w) for w in t.split()} for i, t in matn.items()}
    out = []
    for i, e in sorted(entries.items()):
        for part, text in parts(e):
            near = dual_words(text, words)
            if part.endswith(".meaning"):
                near += dual_words(get(e, part[: -len("meaning")] + "term"), words)
            for n, w in enumerate(text.split()):
                b = bare(w)
                if len(b) < 3 or not b.endswith("ها") or b[-3] in NON_JOINING:
                    continue
                dual = b[:-2] + "هما"
                in_matn = any(w in matn_words.get(i, set()) for w in (dual, dual[1:] if dual[0] in "وفبلك" else dual))
                if near or in_matn:
                    out.append({"key": f"{i}:{part}:{n}", "id": i, "part": part, "nth": n, "read": b,
                                "duals": sorted(set(near)), "matn_has_dual": in_matn})
    return out


def sin() -> list[dict]:
    """Every word with «م» or «ص» before its last letter where «س» in its place gives another word of the book, and
    Tesseract's reading of the scan at that word is nearer the «س» word than the transcribed one. Tesseract reads the
    print's toothless «سـ» better than the OCR text did (p. 658: «الأسر»), though not always (p. 937)."""
    import difflib

    from arabic import normalize_word

    entries, matn = load_commentary(), load_matn()
    words = corpus(entries, matn)
    cache, out = {}, []
    for i, e in sorted(entries.items()):
        for part, text in parts(e):
            ws = text.split()
            for n, w in enumerate(ws):
                b = bare(w)
                swaps = {b[:k] + "س" + b[k + 1:] for k, ch in enumerate(b[:-1]) if ch in "مص"}
                swaps = {v for v in swaps if words.get(v, 0) and v != b}
                if not swaps:
                    continue
                hit = locate(e, text, n, cache)
                if not hit:
                    continue
                page, box, score = hit
                tess = next((normalize_word(t["text"]) for t in cache[page][0] if t["box"] == box), "")
                near = lambda a: difflib.SequenceMatcher(None, tess, normalize_word(a)).ratio()
                best = max(swaps, key=near)
                if score >= 0.5 and near(best) > near(b):
                    out.append({"key": f"{i}:{part}:{n}", "id": i, "part": part, "nth": n, "read": b, "sin": best,
                                "tesseract": tess, "page": page, "found": round(score, 2)})
    return out


def context(text: str, n: int, span: int = 12) -> str:
    ws = text.split()
    ws[n] = f"[{ws[n]}]"
    a, b = max(0, n - span), min(len(ws), n + span + 1)
    return ("… " if a else "") + " ".join(ws[a:b]) + (" …" if b < len(ws) else "")


def show(kind: str, start: int = 0) -> None:
    items = json.loads((OUT / f"{kind}.json").read_text(encoding="utf-8"))
    entries = load_commentary()
    for k, c in enumerate(items[start:], start):
        e = entries[c["id"]]
        extra = ""
        if c["part"].endswith(".meaning"):
            extra = f"  term «{get(e, c['part'][:-len('meaning')] + 'term')}»"
        dual = " matn-dual" if c.get("matn_has_dual") else ""
        print(f"{k} {c['key']}{dual}{extra}: {context(get(e, c['part']), c['nth'])}")


def apply() -> None:
    decisions = json.loads(DECISIONS.read_text(encoding="utf-8"))
    files = {p: json.loads(p.read_text(encoding="utf-8")) for p in sorted(COMMENTARY.glob("[0-9][0-9].json"))}
    where = {int(k): p for p, d in files.items() for k in d}
    changed = 0
    for d in decisions:
        if d["text"] == d["read"]:
            continue
        e = files[where[d["id"]]][str(d["id"])]
        ws = get(e, d["part"]).split()
        w = ws[d["nth"]]
        if bare(w) == d["text"]:
            continue
        if bare(w) != d["read"]:
            raise SystemExit(f"{d['key']}: the word is «{w}» now, not «{d['read']}»")
        ws[d["nth"]] = w.replace(d["read"], d["text"]) if d["read"] in w else d["text"]
        put(e, d["part"], " ".join(ws))
        what = "tight «هما» ligature, which the round read as «ها»" if d["kind"] == "ligature" else \
            "toothless «سـ», which the round read as «م» or «ص»"
        e["notes"].append(f"«{d['text']}» ({d['part']}) is printed with the print's {what}; "
                          f"corrected by the sense, with no misprint recorded: {d['reason']} (misreads.json)")
        changed += 1
    for path, data in files.items():
        path.write_text(json.dumps({str(k): v for k, v in sorted((int(k), v) for k, v in data.items())},
                                   ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(f"{changed} words changed")


def locate(entry: dict, part_text: str, nth: int, cache: dict) -> tuple[int, tuple, float] | None:
    """The page and Tesseract box of the nth word of a text of this entry, found by the words around it, and how well
    they matched (0-1). Tesseract reads the commentary's font well enough to place a word, not to read it."""
    import difflib

    import ocr
    from arabic import normalize_word

    target = [normalize_word(w) for w in part_text.split()]
    want = " ".join(w for w in target[max(0, nth - 3): nth + 4] if w)
    best = None
    first, last = entry["pages"][0], entry["pages"][-1]
    # the entry's own pages first; the pages either side only if the word isn't found well there (commentary.py next
    # sometimes recorded a page wrongly)
    for page in [*range(first, last + 1), first - 1, last + 1]:
        if page < first or page > last:
            if best is not None and best[2] >= 0.6:
                break
        if page not in cache:
            ws = ocr.words(page)
            cache[page] = (ws, [normalize_word(w["text"]) for w in ws])
        ws, norm = cache[page]
        for j in range(len(ws)):
            # the window as a string, so a word Tesseract splits or joins costs little
            have = " ".join(w for w in norm[max(0, j - 3): j + 4] if w)
            window = difflib.SequenceMatcher(None, have, want, autojunk=False).ratio()
            if best is not None and window < best[2] - 0.15:
                continue
            # the word itself: the best of the three Tesseract words around the window's centre
            k = max((i for i in (j - 1, j, j + 1) if 0 <= i < len(ws)),
                    key=lambda i: difflib.SequenceMatcher(None, norm[i], target[nth]).ratio())
            word = difflib.SequenceMatcher(None, norm[k], target[nth]).ratio()
            score = 0.6 * window + 0.4 * word
            if best is None or score > best[2]:
                best = (page, ws[k]["box"], score)
    return best


def crops() -> None:
    """Crop each decided word's line from the scan, the word boxed in red: .cache/misreads/crops/KEY.png, and
    .cache/misreads/crops.json with the page and how well the word was found."""
    import pymupdf

    from sources import pdf_path

    decisions = json.loads(DECISIONS.read_text(encoding="utf-8"))
    entries = load_commentary()
    doc = pymupdf.open(pdf_path())
    out_dir = OUT / "crops"
    out_dir.mkdir(parents=True, exist_ok=True)
    cache, found = {}, {}
    for d in decisions:
        e = entries[d["id"]]
        hit = locate(e, get(e, d["part"]), d["nth"], cache)
        if not hit:
            continue
        page_no, (x0, y0, x1, y1), score = hit
        page = doc[page_no - 1]
        r = page.rect
        h = y1 - y0
        left, right = max(0.04, x0 - 0.2), min(0.96, x1 + 0.2)
        top, bottom = max(0.0, y0 - 0.9 * h), min(1.0, y1 + 0.9 * h)
        clip = pymupdf.Rect(r.x0 + r.width * left, r.y0 + r.height * top, r.x0 + r.width * right, r.y0 + r.height * bottom)
        pix = page.get_pixmap(dpi=200, clip=clip, colorspace=pymupdf.csRGB)
        sx, sy = pix.width / (right - left), pix.height / (bottom - top)
        bx0, by0 = int((x0 - left) * sx) - 4, int((y0 - top) * sy) - 4
        bx1, by1 = int((x1 - left) * sx) + 4, int((y1 - top) * sy) + 4
        for rect in ((bx0, by0, bx1, by0 + 2), (bx0, by1 - 2, bx1, by1), (bx0, by0, bx0 + 2, by1), (bx1 - 2, by0, bx1, by1)):
            # a clipped pixmap's coordinates start at the clip's corner, not at 0
            rx0, ry0, rx1, ry1 = rect
            pix.set_rect(pymupdf.IRect(rx0 + pix.x, ry0 + pix.y, rx1 + pix.x, ry1 + pix.y) & pix.irect, (200, 30, 30))
        name = d["key"].replace(":", "_").replace(".", "-") + ".png"
        pix.save(out_dir / name)
        found[d["key"]] = {"file": name, "page": page_no, "score": round(score, 2)}
    (OUT / "crops.json").write_text(json.dumps(found, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    weak = [k for k, v in found.items() if v["score"] < 0.6]
    print(f"{len(found)} of {len(decisions)} cropped; {len(weak)} found weakly (under 0.6): {' '.join(weak[:20])}")


def main() -> None:
    if len(sys.argv) < 2:
        raise SystemExit(__doc__)
    cmd = sys.argv[1]
    if cmd in ("ligature", "sin"):
        items = ligature() if cmd == "ligature" else sin()
        OUT.mkdir(parents=True, exist_ok=True)
        (OUT / f"{cmd}.json").write_text(json.dumps(items, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
        print(f"{len(items)} candidates in {len({(c['id'], c['part']) for c in items})} texts: "
              f"{(OUT / f'{cmd}.json').relative_to(ROOT)}")
    elif cmd == "show":
        show(sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 0)
    elif cmd == "apply":
        apply()
    elif cmd == "crops":
        crops()
    else:
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main()
