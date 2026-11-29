"""Step 7: the chapter introductions (docs/introductions.md).

Usage: python tools/introductions.py show CHAPTER [CHAPTER ...]   the editions' introductions, the print's OCR, and each quotation matched to the Qur'an
       python tools/introductions.py find WORDS ...                where in the Qur'an some words are (e.g. a quotation read on the scan)
       python tools/introductions.py check                         every verse in content/introductions.json is the Qur'an's words over its span
       python tools/introductions.py review                        the owner's review page's items and scan crops, in .cache/introductions-review/

A chapter's introduction is Nawawi's text between its heading and its first hadith. Its verses' words come from
Tanzil's verified Qur'an text (downloaded once into .cache/quran/), never from the scan: the scan, the OCR and
the editions settle only which words Nawawi quotes. Witnesses for his own words and the quotations' extent are
the print, al-Fahl's edition and al-Arna'ut's (sunnah.com's data has no introductions).
"""

import argparse
import difflib
import html
import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ET

from arabic import NON_LETTERS, TASHKEEL, normalize_word
from sources import CACHE, ROOT, edition_pages, fahl_pages, ocr_pages

QURAN = CACHE / "quran"
CONTENT = ROOT / "content" / "introductions.json"
HADITH = ROOT / "content" / "hadith"
TANZIL = ("https://tanzil.net/pub/download/index.php?marks=true&sajdah=true&rub=false&tatweel=true"
          "&quranType={kind}&outType=txt-2&agree=true")
META = "https://tanzil.net/res/text/metadata/quran-data.xml"
BASMALA = "بِسْمِ اللَّهِ الرَّحْمَـٰنِ الرَّحِيمِ "
DIGITS = str.maketrans("٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹", "01234567890123456789")


def _get(path, url):
    if not path.exists():
        QURAN.mkdir(parents=True, exist_ok=True)
        print(f"Downloading {path.name} from tanzil.net to {path.relative_to(ROOT)}", file=sys.stderr)
        with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0"}), timeout=60) as r:
            path.write_bytes(r.read())
    return path.read_text(encoding="utf-8")


_cache: dict = {}


def quran(kind: str = "simple") -> dict[tuple[int, int], list[str]]:
    """Tanzil's text ("simple": the dictation script with full marks; "uthmani"), {(surah, verse): words}.
    Tanzil writes the basmala at the head of verse 1 of each surah but al-Fatiha and al-Tawba; it isn't the
    verse's, so it is taken off."""
    if kind not in _cache:
        out = {}
        for line in _get(QURAN / f"{kind}.txt", TANZIL.format(kind=kind)).splitlines():
            if not line or line.startswith("#"):
                continue
            s, a, text = line.split("|", 2)
            s, a = int(s), int(a)
            if a == 1 and s not in (1, 9):
                bare = TASHKEEL.sub("", text)
                assert bare.startswith("بسم الله الرحمن الرحيم") or bare.startswith("بسم ٱلله ٱلرحمن ٱلرحيم"), (s, text)
                text = text.split(" ", 4)[4]
            ws = []
            for w in text.split():
                if w == "۞":            # the hizb sign at a verse's head: a division of the mushaf, not a word
                    continue
                if not re.search(r"[ء-ي]", w) and ws:
                    ws[-1] += " " + w   # a pause mark («ۚ», «ۖ») goes with the word before it
                else:
                    ws.append(w)
            out[s, a] = ws
        _cache[kind] = out
    return _cache[kind]


def suras() -> dict[int, str]:
    root = ET.fromstring(_get(QURAN / "quran-data.xml", META))
    return {int(s.get("index")): s.get("name") for s in root.iter("sura")}


def sura_number(name: str) -> int | None:
    """A surah's number from its name as an edition or the print writes it («آل عمران», «الاسراء»)."""
    want = "".join(normalize_word(w) for w in name.split())
    want = {"القتال": "محمد", "بنياسراييل": "الاسراء", "المومن": "غافر", "حمالسجده": "فصلت", "السجده": "السجده"}.get(want, want)
    for n, s in suras().items():
        if "".join(normalize_word(w) for w in s.split()) == want:
            return n
    return None


def _flat():
    if "flat" not in _cache:
        flat = []
        for (s, a), ws in quran().items():
            for k, w in enumerate(ws, 1):
                n = normalize_word(w.split()[0])
                if n:
                    flat.append((n, s, a, k))
        _cache["flat"] = flat
    return _cache["flat"]


def find(text: str, ref: list | None = None) -> dict | None:
    """Where a quotation is in the Qur'an: {surah, from: [verse, word], to: [verse, word], ratio}, the span of
    words that matches its letters best (1.0: every word the same). Words are compared without marks
    (arabic.normalize_word). Some words recur (Hud's «استغفروا ربكم ثم توبوا إليه», verses 3, 52, 90), so
    with a reference [surah, verse, …] a span as good that takes in one of its verses wins."""
    q = [w for w in (normalize_word(x) for x in text.split()) if w]
    if not q:
        return None
    flat = _flat()
    words = [f[0] for f in flat]
    starts = set()
    grams = {(q[j], q[j + 1]): j for j in range(len(q) - 1)} if len(q) > 1 else {}
    for i in range(len(words) - 1):
        j = grams.get((words[i], words[i + 1]))
        if j is not None:
            starts.add(max(0, i - j))
        elif len(q) == 1 and words[i] == q[0]:
            starts.add(i)
    best = None
    for c in starts:
        lo, hi = max(0, c - 3), min(len(words), c + len(q) + 3)
        sm = difflib.SequenceMatcher(None, q, words[lo:hi], autojunk=False)
        blocks = [b for b in sm.get_matching_blocks() if b.size]
        if not blocks:
            continue
        a, b = lo + blocks[0].b, lo + blocks[-1].b + blocks[-1].size
        ratio = difflib.SequenceMatcher(None, q, words[a:b], autojunk=False).ratio()
        near = bool(ref) and flat[a][1] == ref[0] and any(flat[a][2] <= v <= flat[b - 1][2] for v in ref[1:])
        key = (ratio, near)
        if flat[a][1] == flat[b - 1][1] and (best is None or key > best[0]):
            best = (key, a, b)
    if not best:
        return None
    (ratio, _), a, b = best
    return {"surah": flat[a][1], "from": [flat[a][2], flat[a][3]], "to": [flat[b - 1][2], flat[b - 1][3]],
            "ratio": round(ratio, 3)}


def span_words(v: dict, kind: str = "simple") -> list[str]:
    """The Qur'an's words over a span {surah, from, to} (verse, word), in Tanzil's simple text."""
    q, s = quran(kind), v["surah"]
    out = []
    for a in range(v["from"][0], v["to"][0] + 1):
        ws = q[s, a]
        lo = v["from"][1] if a == v["from"][0] else 1
        hi = v["to"][1] if a == v["to"][0] else len(ws)
        out += ws[lo - 1:hi]
    if out:
        out[-1] = out[-1].split()[0]    # a pause mark after the quotation's last word marks nothing in it
    return out


def _skeleton(w: str) -> str:
    """A word's letters as both scripts share them: without marks, long vowels or hamza seats."""
    return re.sub(r"[اويى]", "", normalize_word(w.split()[0]))


def uthmani_words(v: dict) -> list[str]:
    """The same span in Tanzil's Uthmani text. The two texts don't split words alike («يَا أَيُّهَا» is one word
    in the Uthmani), so the span's letters are matched across them, verse by verse."""
    simple, uth, s = quran("simple"), quran("uthmani"), v["surah"]
    out = []
    for a in range(v["from"][0], v["to"][0] + 1):
        sw, uw = simple[s, a], uth[s, a]
        lo = v["from"][1] if a == v["from"][0] else 1
        hi = v["to"][1] if a == v["to"][0] else len(sw)
        pos, k = [], 0                   # each simple word's letter offsets in the verse's skeleton
        for w in sw:
            pos.append((k, k + len(_skeleton(w))))
            k += len(_skeleton(w))
        ss, us = "".join(_skeleton(w) for w in sw), "".join(_skeleton(w) for w in uw)
        sm = difflib.SequenceMatcher(None, ss, us, autojunk=False)

        def to_u(i):                    # an offset in the simple skeleton → the Uthmani's
            for blk in sm.get_matching_blocks():
                if blk.a <= i < blk.a + blk.size or (blk.size and i == blk.a + blk.size):
                    return blk.b + (i - blk.a)
            return min(len(us), i)
        a0, a1 = to_u(pos[lo - 1][0]), to_u(pos[hi - 1][1])
        k, picked = 0, []
        for w in uw:
            n = len(_skeleton(w))
            if k + n > a0 and k < a1 or (n == 0 and a0 <= k < a1):
                picked.append(w)
            k += n
        out += picked
    if out:
        out[-1] = out[-1].split()[0]
    return out


# ---- the editions' introductions

HEAD = re.compile(r"^\[?\s*([٠-٩]+)\s*[-–]\s*باب")
HADITH_START = re.compile(r"^\[?\s*[٠-٩]+\s*(/\s*[٠-٩]+\s*)?[-–]")
BOOK = re.compile(r"^\[?\s*(\(?[٠-٩]*\)?\s*-\s*)?كتاب\s")


def paragraphs(pages: list[str]) -> list[tuple[int, str]]:
    from riyad import clean
    out = []
    for k, page in enumerate(pages, 1):
        m = re.search(r'class="nass[^"]*"[^>]*>(.*?)(?:<hr><p class="hamesh">|</div>)', page, re.S)
        for p in re.findall(r"<p>(.*?)</p>", m.group(1), re.S) if m else []:
            p = re.sub(r'<span class="c2">\s*\([٠-٩]+\)\s*</span>', "", p)
            p = re.sub(r"⦗[٠-٩]+⦘", "", html.unescape(re.sub(r"<[^>]+>", "", p)))
            t = re.sub(r"\s+", " ", clean(p)).strip()
            if t:
                out.append((k, t))
    return out


def edition_intros(name: str) -> dict[int, dict]:
    """{chapter: {page (Shamela's), heading, text}}: an edition's paragraphs from a chapter's heading to its
    first hadith (or the next heading). A heading that runs on into the next paragraph comes along in `text`."""
    if name in _cache:
        return _cache[name]
    pages = fahl_pages() if name == "fahl" else edition_pages(name)
    out, cur = {}, None
    for page, t in paragraphs(pages):
        bare = TASHKEEL.sub("", t)
        m = HEAD.match(bare)
        if m:
            n = int(m.group(1).translate(DIGITS))
            if n in out:
                n = max(out) + 1
            cur = out[n] = {"page": page, "heading": t, "text": []}
        elif HADITH_START.match(bare) or BOOK.match(bare):
            cur = None
        elif cur is not None:
            cur["text"].append(t)
    for v in out.values():
        v["text"] = "\n".join(v["text"])
    _cache[name] = out
    return out


VERSE = re.compile(r"\{([^{}]+)\}\s*((?:ال)?آي(?:ة|ات|َةَ)\s*)?(?:[\[\]]\s*([^\[\]:{}]+?)\s*:\s*([٠-٩0-9\s\-–،,]+?)\s*[\]\[}])?")


def pieces(text: str) -> list[dict]:
    """An edition's introduction as pieces: {"lead": text} and {"quote": text, "ref": [surah, first verse, last]}."""
    out, k = [], 0
    for m in VERSE.finditer(text):
        lead = text[k:m.start()].strip(" ،,")
        if lead:
            out.append({"lead": lead})
        ref = None
        if m.group(3):
            nums = [int(x) for x in re.findall(r"\d+", m.group(4).translate(DIGITS))]
            ref = [sura_number(m.group(3)), nums[0], nums[-1]] if nums else None
        out.append({"quote": m.group(1).strip(), "ref": ref})
        if m.group(2):                  # «الآية» after a quotation: "to the end of the verse", Nawawi's word
            out.append({"lead": m.group(2).strip()})
        k = m.end()
    tail = text[k:].strip(" ،,")
    if tail:
        out.append({"lead": tail})
    return out


# ---- the print

def chapters() -> dict[int, dict]:
    out = {}
    for f in sorted(HADITH.glob("*.json")):
        for c in json.loads(f.read_text(encoding="utf-8"))["chapters"]:
            out[c["number"]] = {"title": c["title"], "first": c["hadith"][0]["id"], "page": c["hadith"][0]["page"]}
    return out


def print_ocr(n: int) -> tuple[int, str]:
    """The OCR text of the print from the chapter's heading («N- باب …») to its first hadith's number: the page
    the heading is on, and the text (a draft to read the scan by, never the verses' words)."""
    cs = chapters()
    nxt = cs.get(n) or cs[min(k for k in cs if k > n)]
    pages = ocr_pages()
    first = nxt["page"]
    digits = lambda x: "|".join(re.escape(str(x).translate(str.maketrans("0123456789", d)))
                                for d in ("٠١٢٣٤٥٦٧٨٩", "۰۱۲۳۴۵۶۷۸۹", "0123456789"))
    for p in range(first, max(first - 8, 1) - 1, -1):
        text = pages[p - 1]
        m = re.search(rf"(^|\n)\s*({digits(n)})\s*[-ـ]?\s*باب", text)
        if m:
            body = "\n".join(pages[q - 1] for q in range(p, first + 1))
            body = body[m.start():]
            alts = digits(nxt["first"])
            h = re.search(rf"\n\s*({alts})\s*\n", body) if n in cs else None
            return p, body[:h.start()] if h else body[:6000]
    return first, ""


def show(ns: list[int]) -> None:
    names = suras()
    for n in ns:
        print(f"\n######## chapter {n}")
        for ed in ("fahl", "risala"):
            intro = edition_intros(ed).get(n)
            print(f"--- {ed}" + (f" (shamela page {intro['page']}): {intro['heading']}" if intro else ": not found"))
            for p in pieces(intro["text"]) if intro else []:
                if "lead" in p:
                    print("  LEAD:", p["lead"])
                    continue
                f = find(p["quote"], p["ref"])
                where = f"{names[f['surah']]} {f['from'][0]}:{f['from'][1]}–{f['to'][0]}:{f['to'][1]} ({f['ratio']})" if f else "not found"
                print(f"  QUOTE: {p['quote']}\n     ref {p['ref']}  found {f and [f['surah'], f['from'], f['to']]}  {where}")
                if f and f["ratio"] < 1:
                    print("     the Qur'an's:", " ".join(span_words(f)))
        page, text = print_ocr(n)
        print(f"--- the print's OCR, from p. {page}:\n{text}")


# ---- a round's draft: the editions' pieces as content, their differences, and the print's words to check

FORMULAS = {"قالاللهتعالي": "قَالَ اللهُ تَعَالَى:", "وقالتعالي": "وَقَالَ تَعَالَى:", "قالتعالي": "قَالَ تَعَالَى:",
            "وقالاللهتعالي": "وَقَالَ اللهُ تَعَالَى:", "واماالاحاديث": "وَأَمَّا الْأَحَادِيثُ:"}


def _key(text: str) -> str:
    return NON_LETTERS.sub("", "".join(normalize_word(w) for w in text.split()))


def _draft_pieces(text: str) -> list[dict]:
    out = []
    for p in pieces(text):
        if "lead" in p:
            for line in p["lead"].split("\n"):
                line = line.strip(" .،,-")
                if not line:
                    continue
                k = _key(line)
                out.append({"lead": FORMULAS.get(k, line)} if k in FORMULAS else {"lead": line, "check": True})
            continue
        f = find(p["quote"], p["ref"])
        if not f:
            out.append({"lead": p["quote"], "check": "verse not found"})
            continue
        span = {"surah": f["surah"], "from": f["from"], "to": f["to"]}
        piece = {"verse": span, "text": " ".join(span_words(span))}
        if f["ratio"] < 1:
            piece["check"] = f"ratio {f['ratio']}"
        if p["ref"] and p["ref"][0] and not (p["ref"][1] <= f["to"][0] and f["from"][0] <= p["ref"][2]) or p["ref"] and p["ref"][0] not in (None, f["surah"]):
            piece["check"] = f"edition ref {p['ref']}"
        out.append(piece)
    return out


def _sig(ps: list[dict]) -> list:
    return [("v", p["verse"]["surah"], tuple(p["verse"]["from"]), tuple(p["verse"]["to"])) if "verse" in p else ("l", _key(p["lead"]))
            for p in ps]


REF = re.compile(r"\(\s*[0-9٠-٩۰-۹]+\s*\)\s*([^/()0-9٠-٩۰-۹|]{2,20}?)\s*[/|]\s*([0-9٠-٩۰-۹]+)(?:\s*[-–]\s*([0-9٠-٩۰-۹]+))?")


def draft(ns: list[int]) -> None:
    """For each chapter: al-Fahl's pieces as a draft entry (verses by their span in the Qur'an), where al-Arna'ut's
    differ, the print's footnote references that name no verse of the draft, and the words of the print's OCR
    that the draft lacks (OCR noise among them): what to read on the scan."""
    out = {}
    for n in ns:
        fa, ar = edition_intros("fahl").get(n), edition_intros("risala").get(n)
        page, ocr = print_ocr(n)
        d = _draft_pieces(fa["text"]) if fa else []
        a = _draft_pieces(ar["text"]) if ar else []
        print(f"\n######## {n}  print p. {page}  ({'fahl' if fa else 'no fahl'}, {'arnaut' if ar else 'no arnaut'})")
        sd, sa = _sig(d), _sig(a)
        if ar and sd != sa:
            sm = difflib.SequenceMatcher(None, sd, sa, autojunk=False)
            for op, i1, i2, j1, j2 in sm.get_opcodes():
                if op != "equal":
                    show_ = lambda ps: " | ".join(p.get("lead") or f"{p['verse']['surah']}:{p['verse']['from']}-{p['verse']['to']}" for p in ps)
                    print(f"  ARNAUT {op}: fahl [{show_(d[i1:i2])}]  arnaut [{show_(a[j1:j2])}]")
        for p in d:
            if p.get("check"):
                print("  CHECK:", p.get("lead") or p["verse"], p["check"])
        spans = [p["verse"] for p in d if "verse" in p]
        names = suras()
        for m in REF.finditer(ocr):
            s_ = sura_number(m.group(1).strip())
            v1 = int(m.group(2).translate(DIGITS)); v2 = int((m.group(3) or m.group(2)).translate(DIGITS))
            if s_ and not any(sp["surah"] == s_ and sp["from"][0] <= v1 and v2 <= sp["to"][0] for sp in spans):
                print(f"  PRINT REF: {m.group(0)!r} names no verse of the draft")
        body = ocr.split("\n(", 1)[0] if ocr else ""
        body = body[body.find("قال"):] if "قال" in body else body
        have = {normalize_word(w) for p in d for w in (p.get("lead") or p["text"]).split()}
        extra = [w for w in body.split() if len(normalize_word(w)) > 2 and normalize_word(w) not in have]
        if extra:
            print("  PRINT ONLY:", " ".join(extra[:40]))
        out[str(n)] = {"page": page, "pieces": [{k: v for k, v in p.items() if k != "check"} for p in d]}
    DRAFT.write_text(json.dumps(out, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"\ndraft in {DRAFT.relative_to(ROOT)}")


DRAFT = CACHE / "introductions-draft.json"


def check() -> int:
    data = json.loads(CONTENT.read_text(encoding="utf-8"))
    bad = 0
    for n, c in data.items():
        for p in c["pieces"]:
            if "verse" in p:
                want = " ".join(span_words(p["verse"]))
                if p["text"] != want:
                    bad += 1
                    print(f"chapter {n}: verse {p['verse']} text isn't the Qur'an's over its span:\n  {p['text']}\n  {want}")
    print(f"{sum(len(c['pieces']) for c in data.values())} pieces in {len(data)} chapters; {bad} wrong")
    return 1 if bad else 0


# ---- the owner's review pages, one per round: .cache/introductions-review/round-N

REVIEW = CACHE / "introductions-review"
# each chapter's introduction on the scan: (page, top, bottom) as fractions of the page, found by eye (2026-11-29)
INTRO_CROPS = {
    1: [(18, 0.33, 0.58)], 2: [(32, 0.24, 0.77), (33, 0.06, 0.19)], 3: [(56, 0.05, 0.43)], 4: [(85, 0.13, 0.37)],
    5: [(90, 0.66, 0.75), (91, 0.03, 0.17)], 6: [(101, 0.73, 0.79), (102, 0.06, 0.43)],
    7: [(106, 0.10, 0.54), (107, 0.18, 0.56)], 8: [(118, 0.56, 0.79), (119, 0.13, 0.26)],
    9: [(121, 0.02, 0.62), (122, 0.06, 0.20)], 10: [(122, 0.33, 0.52)],
}
# the decisions the owner should see first: key → (kind, chapter, the scan where it is, what was decided, why)
DECISIONS = {
    "c2-kana": ("editions", 2, [(32, 0.48, 0.59)], "«وَإِنْ كَانَ حَدَّ قَذْفٍ … وَإِنْ كَانَ غِيبَةً» → «كَانَتْ» twice",
                "Nawawi's own words, so the editions decide by majority, as for the chapter titles: al-Fahl and al-Arna'ut "
                "both have «كانت» (the sin, «المعصية», is the subject), against the print alone."),
    "c3-qala": ("editions", 3, [(56, 0.09, 0.20)], "«وَقَالَ:» → «وَقَالَ تَعَالَى:» before al-Baqara 155",
                "The print drops «تعالى» in the second lead-in only; al-Fahl and al-Arna'ut both have it."),
    "c3-rabitu": ("kept", 3, [(56, 0.09, 0.20)], "Al Imran 200 quoted to «وَرَابِطُوا», as the print has it",
                  "al-Fahl and al-Arna'ut stop at «وَصَابِرُوا», so by the majority the word would go. I kept it: the "
                  "Qur'an has it, and the print's footnote explains it («ورابطوا: أي أقيموا على الجهاد»), as rule 8 keeps a "
                  "word of a hadith that the source has and the commentary explains."),
    "c9-hadith": ("kept", 9, [(122, 0.06, 0.25)], "«وَمِنَ الْأَحَادِيثِ الْحَدِيثُ السَّابِقُ: «الْكَيِّسُ مَنْ دَانَ نَفْسَهُ»» kept",
                  "Chapter 9 has no hadith of its own; Nawawi points to hadith 66. The print and al-Arna'ut have the "
                  "sentence, al-Fahl lacks it. The app could make hadith 66 a link here."),
    "c2-hud": ("kept", 2, [(33, 0.09, 0.23)], "Hud 3 quoted from «اسْتَغْفِرُوا», without «وَأَنِ»",
               "The print and al-Arna'ut start at «استغفروا»; al-Fahl starts a word earlier, at «وأن»."),
    "c4-amma": ("placed", 4, [(85, 0.45, 0.51)], "«وَأَمَّا الْأَحَادِيثُ:» ends the introduction (chapters 4, 5, 6, 7 and 10)",
                "The print sets it after the first hadith's number («١/٥٤ وأما الأحاديث فالأول عن …»), but the hadith text "
                "leaves it out with the ordinal «فالأول». It closes the verses, so it ends the introduction, as al-Fahl sets it."),
    "c7-anfal": ("reference", 7, [(107, 0.44, 0.57), (107, 0.84, 0.92)], "al-Anfal 3 → al-Anfal 2",
                 "The print's footnote misprints the reference: the words quoted are al-Anfal 2, all of it, as both editions say."),
    "c7-160": ("reference", 7, [(107, 0.30, 0.37), (107, 0.84, 0.92)], "«وَعَلَى اللَّهِ فَلْيَتَوَكَّلِ الْمُؤْمِنُونَ»: Al Imran 160 kept",
               "The words are in seven verses. The print's footnote names Al Imran 160, the editions Ibrahim 11; the words "
               "are the same either way, so the print's reference stands."),
    "c2-ayyuha": ("spelling", 2, [(33, 0.09, 0.17)], "al-Nur 31: the print's «أيها المؤمنون», the Qur'an's «أَيُّهَ الْمُؤْمِنُونَ»",
                  "The verses are the Qur'an's text, never the print's: al-Nur 31 is written «أيُّهَ» in the mushaf (al-Fahl "
                  "prints it so too). The app shows the Qur'an's spelling."),
    "c5-ayna": ("spelling", 5, [(90, 0.69, 0.75)], "al-Hadid 4: the print's «أينما», the Qur'an's «أَيْنَ مَا»",
                "As above: the mushaf writes it as two words here."),
}

# round 2 (chapters 11-20, 2026-11-29): the same, the first two being the open questions
INTRO_CROPS_2 = {
    11: [(128, 0.58, 0.73), (129, 0.03, 0.40)], 12: [(142, 0.05, 0.53), (143, 0.02, 0.18)],
    13: [(147, 0.50, 0.71), (148, 0.08, 0.19)], 14: [(165, 0.57, 0.72)], 15: [(177, 0.25, 0.65), (178, 0.20, 0.28)],
    16: [(180, 0.08, 0.60), (181, 0.03, 0.27)], 17: [(190, 0.24, 0.64)], 18: [(192, 0.33, 0.62), (193, 0.05, 0.18)],
    19: [(195, 0.04, 0.26)], 20: [(198, 0.28, 0.58)],
}
DECISIONS_2 = {
    "c13-amma": ("open", 13, [(148, 0.08, 0.19)], "«وَأَمَّا الْأَحَادِيثُ فَكَثِيرَةٌ جِدّاً، وَهِيَ غَيْرُ مُنْحَصِرَةٍ، فَنَذْكُرُ طَرَفاً مِنْهَا.» kept",
                 "You left out the bare «وأما الأحاديث» as only leading into the hadith. This sentence says something of "
                 "them (that they are too many to list, so he gives some), as «والآيات في الباب كثيرة» does of the verses, "
                 "and it is printed before the first hadith's number, not after it. All three witnesses have it."),
    "c18-amma": ("open", 18, [(193, 0.07, 0.18)], "«وَأَمَّا الْأَحَادِيثُ فَكَثِيرَةٌ جِدّاً، وَهِيَ مَشْهُورَةٌ، فَنَقْتَصِرُ عَلَى طَرَفٍ مِنْهَا:» kept",
                 "The same in chapter 18 (they are many and well known, so he keeps to some). A sentence pointing to a "
                 "hadith («وفيه من الأحاديث حديث أبي هريرة …», chapter 17) is kept as chapter 9's was."),
    "c16-nisa": ("editions", 16, [(180, 0.50, 0.60)], "al-Nisa 59 quoted to «وَالرَّسُولِ»",
                 "The print goes on to «إِنْ كُنْتُمْ تُؤْمِنُونَ بِاللهِ وَالْيَوْمِ الْآخِرِ»; al-Fahl and al-Arna'ut both stop at "
                 "«وَالرَّسُولِ», and the print's commentary explains none of the added words. Chapter 18 quotes the verse to "
                 "the same word in all three."),
    "c11-subhanahu": ("editions", 11, [(129, 0.145, 0.225)], "«وَقَالَ سُبْحَانَهُ وَتَعَالَى» → «وَقَالَ تَعَالَى»",
                      "The lead-in to al-Zalzala 7: both editions have «وقال تعالى», against the print alone."),
    "c12-qala": ("editions", 12, [(142, 0.21, 0.27)], "«قَالَ تَعَالَى» → «قَالَ اللهُ تَعَالَى»",
                 "The lead-in to Fatir 37: both editions have «قال الله تعالى», against the print alone."),
    "c12-awalam": ("editions", 12, [(142, 0.23, 0.30)], "«أَوْ لَمْ نُعَمِّرْكُمْ» → «أَوَلَمْ نُعَمِّرْكُمْ»",
                   "Nawawi restates the verse, whose words are «أَوَلَمْ»; the print's sukun on the waw makes it «أَوْ» (or). "
                   "al-Arna'ut writes it as one word."),
    "c20-hajj": ("reference", 20, [(198, 0.46, 0.50), (198, 0.65, 0.70)], "«وَادْعُ إِلَى رَبِّكَ»: al-Qasas 87",
                 "The print's footnote names al-Hajj 76 and al-Qasas 87. al-Hajj 76 doesn't have the words (al-Hajj 67 "
                 "does); both editions give al-Qasas 87, which the print names too."),
    "c20-naml": ("reference", 20, [(198, 0.46, 0.55), (198, 0.65, 0.70)], "al-Naml 125 → al-Nahl 125",
                 "The print's footnote misprints the surah: al-Naml has 93 verses; the words are al-Nahl 125, as both editions say."),
    "c15-ibn": ("spelling", 15, [(177, 0.50, 0.58)], "al-Hadid 27: the print's «بْنِ مَرْيَمَ», the Qur'an's «ابْنِ مَرْيَمَ»",
                "The verses are the Qur'an's text: the app shows «ابن»."),
}

# round 3 (chapters 21-30, 2026-11-29)
INTRO_CROPS_3 = {
    21: [(202, 0.27, 0.52)], 22: [(205, 0.12, 0.33)], 23: [(207, 0.14, 0.60), (208, 0.04, 0.25)],
    24: [(219, 0.57, 0.73), (220, 0.04, 0.17)], 25: [(221, 0.13, 0.42)], 26: [(229, 0.66, 0.78), (230, 0.04, 0.15)],
    27: [(244, 0.19, 0.51)], 28: [(255, 0.03, 0.19)], 29: [(257, 0.52, 0.60)], 30: [(259, 0.04, 0.14)],
}
DECISIONS_3 = {
    "c23-hijr": ("open", 23, [(208, 0.07, 0.17)], "al-Hijr 94 quoted to «تُؤْمَرُ», as the print and al-Fahl have it",
                 "al-Arna'ut goes on to «وَأَعْرِضْ عَنِ الْمُشْرِكِينَ». On round 2 you kept the print's longer quotation "
                 "against both editions; here it is an edition that quotes more, against the print and al-Fahl, so the "
                 "majority keeps the print's. Disagree if a longer quotation should win whoever has it."),
    "c21-anna": ("editions", 21, [(202, 0.45, 0.50)], "«مَعْنَاهُ: أَنَّ النَّاسَ» → «مَعْنَاهُ: إِنَّ النَّاسَ»",
                 "al-Shafi'i's words after al-Asr: both editions have «إنّ», against the print alone."),
    "c30-qala": ("editions", 30, [(259, 0.11, 0.17)], "«قَالَ تَعَالَى» → «قَالَ اللهُ تَعَالَى»",
                 "The lead-in to al-Nisa 85: both editions have «قال الله تعالى», against the print alone."),
    "c23-ibn": ("spelling", 23, [(207, 0.55, 0.62)], "al-Ma'ida 78: the print's «بْنِ مَرْيَمَ», the Qur'an's «ابْنِ مَرْيَمَ»",
                "The verses are the Qur'an's text: «ابن» with its alif, as in round 2's al-Hadid 27."),
}

# round 4 (chapters 31-40, 2026-11-29)
INTRO_CROPS_4 = {
    31: [(260, 0.17, 0.40)], 32: [(264, 0.40, 0.58)], 33: [(271, 0.62, 0.86), (272, 0.08, 0.24)],
    34: [(280, 0.14, 0.34)], 35: [(286, 0.62, 0.75), (287, 0.03, 0.10)], 36: [(290, 0.64, 0.76), (291, 0.03, 0.17)],
    37: [(295, 0.04, 0.30)], 38: [(296, 0.78, 0.96), (297, 0.03, 0.08)], 39: [(300, 0.33, 0.50)],
    40: [(304, 0.46, 0.67), (305, 0.03, 0.33)],
}
DECISIONS_4 = {
    "c40-ayah": ("editions", 40, [(304, 0.645, 0.71)], "«الْآيَةَ» after al-Ra'd 21 left out",
                 "The print ends the quotation with «الآية» (\"the verse\", to its end); al-Fahl and al-Arna'ut both have "
                 "the quotation without it, so the majority leaves it out."),
    "c36-233": ("reference", 36, [(290, 0.76, 0.815)], "al-Baqara 223 → al-Baqara 233",
                "The print's footnote misprints the verse: the words are al-Baqara 233, as both editions say."),
    "c40-alla": ("spelling", 40, [(305, 0.12, 0.20)], "al-Isra 23: the print's «أَنْ لَا تَعْبُدُوا», the Qur'an's «أَلَّا تَعْبُدُوا»",
                 "The verses are the Qur'an's text, which writes it as one word here."),
}

# round 5 (chapters 41-50, 2026-11-29; chapter 42 has no introduction)
INTRO_CROPS_5 = {
    41: [(319, 0.52, 0.83), (320, 0.02, 0.19)], 43: [(327, 0.03, 0.26)], 44: [(330, 0.03, 0.20)],
    45: [(337, 0.36, 0.70)], 46: [(347, 0.44, 0.70)], 47: [(354, 0.02, 0.36)], 48: [(357, 0.20, 0.79)],
    49: [(358, 0.28, 0.46)], 50: [(363, 0.41, 0.83), (364, 0.18, 0.62), (365, 0.06, 0.20)],
}
DECISIONS_5 = {
    "c50-ayat": ("editions", 50, [(364, 0.44, 0.50)], "«الْآيَاتِ» after al-Rahman 46 left out",
                 "As chapter 40's «الآية» on round 4: the print has it, al-Fahl and al-Arna'ut don't."),
    "c41-ref": ("reference", 41, [(319, 0.775, 0.83)], "Muhammad 21–22 → Muhammad 22–23",
                "The print's footnote is a verse off: the words are Muhammad 22–23, as al-Fahl gives them."),
    "c46-tabawwa": ("spelling", 46, [(347, 0.64, 0.72)], "al-Hashr 9: the print's «تَبَوَّؤُوا», the Qur'an's «تَبَوَّءُوا»",
                    "The verses are the Qur'an's text: the same word, its hamza written on the line."),
}

# chapters 51-372, read in one go at the owner's request (2026-11-29): the one review page's items
DECISIONS_REST = {
 "c53-yumahhad": ("editions", 53, [(399, 0.40, 0.45)], "«يَتَمَحَّضُ الرَّجَاءُ» → «يُمَحَّضُ الرَّجَاءُ»",
                  "Nawawi's own opening words: both editions have «يُمحَّض», against the print alone."),
 "c55-qala": ("editions", 55, [(408, 0.20, 0.26)], "«قَالَ تَعَالَى» → «قَالَ اللهُ تَعَالَى»",
              "The lead-in to Yunus 24: both editions have «قال الله تعالى», against the print alone."),
 "c54-najm": ("reference", 54, [(402, 0.22, 0.29)], "al-Nisa 59–60 → al-Najm 59–60",
              "The print's footnote names the wrong surah; both editions give al-Najm."),
 "c65-araf": ("reference", 65, [(494, 0.04, 0.09), (494, 0.76, 0.86)], "«فَإِذَا جَاءَ أَجَلُهُمْ …»: al-A'raf 34 kept",
              "The words are in al-A'raf 34 and al-Nahl 61; the print names al-A'raf 34, al-Fahl al-Nahl 61. The print's stands, as for chapter 7's Al Imran 160."),
 "c71-qala": ("editions", 71, [(514, 0.0, 0.10)], "«وَقَالَ اللهُ تَعَالَى» → «وَقَالَ تَعَالَى»",
              "The lead-in to al-A'raf 48: both editions have «وقال تعالى», against the print alone."),
 "c76-qala": ("editions", 76, [(538, 0.70, 0.75)], "«قَالَ تَعَالَى» → «قَالَ اللهُ تَعَالَى»",
              "The lead-in to Al Imran 134: both editions have «قال الله تعالى», against the print alone."),
 "c73-imran": ("kept", 73, [(524, 0.36, 0.48)], "Al Imran 134 quoted to «وَاللَّهُ يُحِبُّ الْمُحْسِنِينَ», as the print has it",
               "Both editions stop at «عن الناس» (al-Fahl adding «الآية»): your round 2 rule keeps the print's longer quotation, and «الآية», al-Fahl's alone, is left out."),
 "c75-ref": ("reference", 75, [(535, 0.58, 0.64)], "al-Shura 34 → al-Shura 43",
             "The print's footnote transposes the digits; «ولمن صبر وغفر» is al-Shura 43, as both editions say."),
 "c76-ref": ("reference", 76, [(538, 0.84, 0.88)], "al-Shura 23 → al-Shura 43",
             "The same verse in the next chapter, its footnote misprinted again."),
 "c99-kal": ("open", 99, [(595, 0.62, 0.97), (596, 0.0, 0.09)], "«كَالْوُضُوءِ وَالْغُسْلِ …» taken as chapter 99's introduction",
             "The heading «باب استحباب تقديم اليمين في كل ما هو من باب التكريم» runs on in a paragraph of examples, in body type in the print and as a paragraph in both editions; the settled titles end at «التكريم». So the paragraph opens the introduction, though it starts mid-sentence («كالوضوء …»). Disagree if it should rather be joined to the title or left out."),
 "c87-qala": ("editions", 87, [(570, 0.20, 0.26)], "«وَقَالَ اللهُ تَعَالَى» → «وَقَالَ تَعَالَى»",
              "The lead-in to al-Hadid 16: both editions have «وقال تعالى», against the print alone."),
 "c153-wa": ("editions", 153, [(699, 0.17, 0.33)], "«مُتَأَوَّلَةٌ مَحْمُولَةٌ» → «مُتَأَوَّلَةٌ وَمَحْمُولَةٌ»",
             "Nawawi's own words: both editions have «ومحمولة», against the print alone."),
 "c157-innaka": ("editions", 157, [(704, 0.43, 0.52)], "«إِلَى قَوْلِهِ - حَمِيدٌ مَجِيدٌ» → «… إِنَّكَ حَمِيدٌ مَجِيدٌ»",
                 "Nawawi's own words on the funeral prayer: both editions have «إنك», against the print alone."),
 "c212-ref": ("reference", 212, [(832, 0.20, 0.24)], "al-Sajda 11 → al-Sajda 16",
              "The print's footnote misprints the verse: «تتجافى جنوبهم عن المضاجع» is al-Sajda 16, as both editions say."),
 "c217-amma": ("editions", 217, [(865, 0.70, 0.77), (866, 0.0, 0.10)], "«وَأَمَّا الْأَحَادِيثُ فَقَدْ تَقَدَّمَتْ فِي الْبَابِ الَّذِي قَبْلَهُ» added",
               "Both editions close the introduction with this sentence; the print goes straight to the first hadith. The majority adds it."),
 "c253-ayah": ("editions", 253, [(1022, 0.30, 0.37), (1022, 0.53, 0.61)], "«الْآيَةَ» after Maryam 26 and al-Kahf 17 left out",
               "As chapters 40 and 50: the print has it, both editions don't."),
 "c259-ayatayn": ("editions", 259, [(1053, 0.80, 0.88)], "«الْآيَتَيْنِ» after al-Nisa 108 left out",
                  "The same: the print alone has it."),
 "c256-sitta": ("editions", 256, [(1046, 0.13, 0.23)], "«وَهُوَ بِسِتَّةِ أَسْبَابٍ» → «وَهُوَ سِتَّةُ أَسْبَابٍ»",
                "Nawawi's own words on permitted backbiting: both editions have «ستة أسباب», against the print alone."),
 "c267-wahiya": ("open", 267, [(1075, 0.60, 0.70)], "«وَهِيَ التَّحْذِيرُ مِنَ الِاقْتِدَاءِ بِهِ …» taken as chapter 267's introduction",
                 "The same case as chapter 99: a sentence explaining the heading's «مصلحة شرعية», printed in body type after it, while the settled title ends at «شرعية». Your answer on chapter 99 will be applied here too unless you say otherwise."),
 "c288-ayah": ("editions", 288, [(1111, 0.13, 0.24)], "«الْآيَةَ» after al-Bayyina 5 and al-Baqara 264 left out; also after al-Baqara 278 (287) and al-Nisa 119 (296)",
               "As in chapters 40, 50, 253 and 259: the print alone has «الآية»; both editions end the quotation without it."),
 "c296-qala": ("editions", 296, [(1127, 0.74, 0.80)], "«قَالَ اللهُ تَعَالَى» → «قَالَ تَعَالَى»",
               "The lead-in to al-Nisa 117: both editions have «قال تعالى», against the print alone."),
 "c263-ref": ("reference", 263, [(1067, 0.25, 0.30)], "al-Fajr 16 → al-Fajr 14",
              "«إن ربك لبالمرصاد» is al-Fajr 14; the print (and al-Fahl) give 16 here, while the print has 14 for it in chapter 290."),
 "c282-ref": ("reference", 282, [(1099, 0.86, 0.92)], "al-Nisa 26 → al-Nisa 36",
              "The print's footnote misprints the verse; both editions give al-Nisa 36."),
}

ROUNDS = {
    1: {"chapters": range(1, 11), "crops": INTRO_CROPS, "decisions": DECISIONS, "script": True},
    2: {"chapters": range(11, 21), "crops": INTRO_CROPS_2, "decisions": DECISIONS_2, "script": False},
    3: {"chapters": range(21, 31), "crops": INTRO_CROPS_3, "decisions": DECISIONS_3, "script": False},
    4: {"chapters": range(31, 41), "crops": INTRO_CROPS_4, "decisions": DECISIONS_4, "script": False},
    5: {"chapters": range(41, 51), "crops": INTRO_CROPS_5, "decisions": DECISIONS_5, "script": False},
    6: {"chapters": range(51, 373), "crops": {}, "decisions": DECISIONS_REST, "script": False},
}


def review(n: int) -> None:
    rnd = ROUNDS[n]
    out_dir = REVIEW / f"round-{n}"
    import pymupdf
    from sources import pdf_path
    data = json.loads(CONTENT.read_text(encoding="utf-8"))
    names = suras()
    (out_dir / "crops").mkdir(parents=True, exist_ok=True)
    doc = pymupdf.open(pdf_path())

    def crops(key, regions):
        out = []
        for k, (page, top, bottom) in enumerate(regions):
            r = doc[page - 1].rect
            if key.startswith("ch"):    # the whole introduction: room around the lines found by eye
                top, bottom = max(0, top - 0.02), min(1, bottom + 0.06)
            clip = pymupdf.Rect(r.width * 0.06, r.height * top, r.width * 0.96, r.height * bottom)
            name = f"crops/{key}-{k}.png"
            doc[page - 1].get_pixmap(dpi=170, clip=clip).save(out_dir / name)
            out.append({"src": name, "page": page})
        return out

    def pieces(ch):
        out = []
        for p in data[str(ch)]["pieces"]:
            if "lead" in p:
                out.append({"lead": p["lead"]})
            else:
                v = p["verse"]
                verses = f"{v['from'][0]}" if v["from"][0] == v["to"][0] else f"{v['from'][0]}–{v['to'][0]}"
                out.append({"simple": p["text"], "uthmani": " ".join(uthmani_words(v)),
                            "ref": f"{names[v['surah']]}: {verses}", "surah": v["surah"], "verses": verses})
        return out

    titles = {n: c["title"] for n, c in chapters().items()}
    for ch, intro in edition_intros("fahl").items():    # chapters with no hadith: al-Fahl's heading
        if ch not in titles and "-" in intro["heading"]:
            titles[ch] = TASHKEEL.sub("", intro["heading"].split("-", 1)[1]).strip(" []")
    items = [{"key": "script", "kind": "script", "chapter": 3, "title": titles[3], "pieces": pieces(3)}] if rnd["script"] else []
    for key, (kind, ch, regions, what, why) in rnd["decisions"].items():
        items.append({"key": key, "kind": kind, "chapter": ch, "what": what, "why": why, "crops": crops(key, regions)})
    for ch in rnd["chapters"]:
        if str(ch) not in data:
            continue
        items.append({"key": f"ch{ch}", "kind": "chapter", "chapter": ch, "title": titles.get(ch, ""),
                      "pieces": pieces(ch), "notes": data[str(ch)]["notes"], "crops": crops(f"ch{ch}", rnd["crops"].get(ch, []))})
    (out_dir / "items.json").write_text(json.dumps({"items": items}, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"{len(items)} items, crops in {out_dir.relative_to(ROOT)}/crops")


def main() -> None:
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    s = sub.add_parser("show")
    s.add_argument("chapters", type=int, nargs="+")
    f = sub.add_parser("find")
    f.add_argument("words", nargs="+")
    dr = sub.add_parser("draft")
    dr.add_argument("chapters", type=int, nargs="+")
    sub.add_parser("check")
    rv = sub.add_parser("review")
    rv.add_argument("round", type=int)
    a = ap.parse_args()
    if a.cmd == "show":
        show(a.chapters)
    elif a.cmd == "find":
        r = find(" ".join(a.words))
        print(r, " ".join(span_words(r)) if r else "")
    elif a.cmd == "draft":
        draft(a.chapters)
    elif a.cmd == "review":
        review(a.round)
    else:
        sys.exit(check())


if __name__ == "__main__":
    main()
