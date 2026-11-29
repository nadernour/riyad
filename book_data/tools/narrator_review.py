"""Content step 6: the owner's review of the narrator biographies' decisions (docs/narrators.md, "Review").

Usage: python tools/narrator_review.py

Writes .cache/narrator-review/items.json and a crop of the scan for each item (.cache/narrator-review/crops/), the
words in question boxed in red, for the review page: the misprints corrected in the biographies and the links to
the hadith decided by hand, sorted by how likely each is to need the owner, with why it is there.
"""

import json
import re

import pymupdf

from misreads import locate
from narrators import load
from sources import CACHE, pdf_path

OUT = CACHE / "narrator-review"
LINKS = CACHE.parent / "content" / "narrator_links.json"

# How likely an item is to need the owner, highest first, and why it is there.
RANKS = [
    ("name", "A name in bold is corrected: the app shows the corrected name, and the hadith are linked by it."),
    ("hand", "A link decided by hand: the isnad's name fits several biographies, or none, and the tool couldn't settle it."),
    ("line", "Words of the print are left out or rearranged: more than a slip of a letter."),
    ("source", "A name in a biography corrected from a source the reason names: the collections, Nawawi's isnad, "
               "the book's other pages, or a classical work found online."),
    ("kept", "Kept as printed, though it looks wrong: a number, or more than a slip. The app shows the print."),
    ("sense", "A real word replaced by another: the printed word is a word, but makes no sense where it stands."),
    ("letter", "A slip of a letter or a dot: the printed word isn't a word."),
    ("salutation", "The salutation with a word dropped or misprinted («صلى عليه وسلم»): the same slip throughout."),
]

# a name corrected from a source outside the sentence
SOURCE = re.compile(r"hadith-api|Taqrib|Tahdhib|Isaba|Usd al-Ghaba|Isti'ab|Ansab|Ibn Sa'd|isnad|collections|\bh\. \d|"
                    r"hadith 1\b|Nawawi|tarajm|sunnah\.com|shamela|hawramani|commentary|entry of «|own entry|section 1|"
                    r"grandfather|his son|nisba|clan|genealogy|lineage")

# readings kept as printed that the owner may want to see: (entry, the printed words, why)
KEPT = [
    (126, "وهي بنت سبع سنين", "Aisha's age when the marriage was consummated: the print says seven, where al-Bukhari and "
          "Muslim report nine. A wrong number still makes sense, so numbers are kept as printed."),
    (142, "٧٠ حديث", "Abd Allah ibn Amr's count of hadith: read «٧٠», a «٧» with one dot-shaped zero; «حديث» in the "
          "singular after it fits a count of hundreds («٧٠٠»), as if a zero were lost. Kept as read."),
    (157, "٧٠٠ راحلة", "The caravan Abd al-Rahman ibn Awf gave away: read «٧٠٠»; the second zero might be a speck, "
          "making it «٧٠». Kept as read."),
    (311, "٣٣٠", "al-Nasa'i died in 303; the print has «٣٣» with a dot-shaped zero after it (330). Kept as printed."),
    (317, "٨٣٥", "al-Daraqutni died in 385; the print's «٨٣٥» looks like its digits set in the wrong order. Kept as "
          "printed."),
    (237, "صلة بن ايثم", "Mu'adha's husband is usually «صلة بن أشيم»: the print's «ايثم» differs by more than a slip "
          "of a letter, so it is kept."),
    (323, "الحاكم النيسابوري )", "The compiler's name ends with al-Hakim al-Naysaburi's, another compiler's, and "
          "closes a bracket it never opens. Kept as printed: a fix would be more than a slip."),
]


def kind(c: dict) -> str:
    if re.search(r"صلى|عليه وس|وسلم|وسام", c["printed"]) and re.search(r"عليه وسلم", c["correction"]):
        return "salutation"
    if c["part"] == "name":
        return "name"
    if len(c["printed"].split()) - len(c["correction"].split()) >= 2:
        return "line"
    if SOURCE.search(c["reason"]):
        return "source"
    if re.search(r"isn't a word|not a word|no word", c["reason"]):
        return "letter"
    return "sense"


def crop(doc, entry: dict, text: str, printed: str, path, cache: dict) -> dict | None:
    """The line of the scan with the printed words, boxed: found by their place in the entry's text (Tesseract's
    words on its pages, as misreads.locate finds a word of the commentary)."""
    at = text.find(printed)
    if at < 0:
        return None
    nth = len(text[:at].split())
    hit = locate(entry, text, nth, cache)
    if not hit:
        return None
    page_no, (x0, y0, x1, y1), score = hit
    if not entry["pages"][0] <= page_no <= entry["pages"][-1]:
        return None                                       # found on another entry's page: a wrong match
    page = doc[page_no - 1]
    r = page.rect
    h = y1 - y0
    left, right = max(0.04, x0 - 0.25), min(0.96, x1 + 0.25)
    top, bottom = max(0.0, y0 - 1.2 * h), min(1.0, y1 + 1.2 * h)
    clip = pymupdf.Rect(r.x0 + r.width * left, r.y0 + r.height * top, r.x0 + r.width * right, r.y0 + r.height * bottom)
    pix = page.get_pixmap(dpi=200, clip=clip, colorspace=pymupdf.csRGB)
    sx, sy = pix.width / (right - left), pix.height / (bottom - top)
    bx0, by0 = int((x0 - left) * sx) - 4, int((y0 - top) * sy) - 4
    bx1, by1 = int((x1 - left) * sx) + 4, int((y1 - top) * sy) + 4
    for rx0, ry0, rx1, ry1 in ((bx0, by0, bx1, by0 + 2), (bx0, by1 - 2, bx1, by1), (bx0, by0, bx0 + 2, by1),
                               (bx1 - 2, by0, bx1, by1)):
        pix.set_rect(pymupdf.IRect(rx0 + pix.x, ry0 + pix.y, rx1 + pix.x, ry1 + pix.y) & pix.irect, (200, 30, 30))
    pix.save(path)
    return {"page": page_no, "score": round(score, 2)}


def crop_entry(doc, entry: dict, path, cache: dict) -> dict | None:
    """Where the words can't be boxed for certain: the entry's opening lines, found by its bold name and first words,
    with nothing boxed."""
    text = entry["name"] + " " + entry["biography"]
    hit = locate(entry, text, min(2, len(text.split()) - 1), cache)
    if not hit or hit[2] < 0.8 or not entry["pages"][0] <= hit[0] <= entry["pages"][-1]:
        return None
    page_no, (x0, y0, x1, y1), score = hit
    page = doc[page_no - 1]
    r = page.rect
    h = y1 - y0
    top, bottom = max(0.0, y0 - 1.0 * h), min(1.0, y0 + 9 * h)
    clip = pymupdf.Rect(r.x0 + r.width * 0.04, r.y0 + r.height * top, r.x0 + r.width * 0.96, r.y0 + r.height * bottom)
    doc[page_no - 1].get_pixmap(dpi=150, clip=clip, colorspace=pymupdf.csRGB).save(path)
    return {"page": page_no, "score": round(score, 2), "whole": True}


GOOD = 0.75   # below this, misreads.locate's box is often another entry's words (checked by eye, 2026-11-29)
# the lines of the scan for items neither crop could place, found by eye (2026-11-29): key → (page, top, bottom)
MANUAL = {"n10-0": (1298, 0.555, 0.64), "n51-0": (1304, 0.44, 0.50), "n127-1": (1314, 0.65, 0.70),
          "n210-0": (1326, 0.24, 0.345), "n272-0": (1334, 0.38, 0.43)}


def crop_manual(doc, key: str, path) -> dict | None:
    if key not in MANUAL:
        return None
    page_no, top, bottom = MANUAL[key]
    r = doc[page_no - 1].rect
    clip = pymupdf.Rect(r.x0 + r.width * 0.04, r.y0 + r.height * top, r.x0 + r.width * 0.96, r.y0 + r.height * bottom)
    doc[page_no - 1].get_pixmap(dpi=150, clip=clip, colorspace=pymupdf.csRGB).save(path)
    return {"page": page_no, "score": 1.0, "whole": True}


def main() -> None:
    data = load()
    doc = pymupdf.open(pdf_path())
    (OUT / "crops").mkdir(parents=True, exist_ok=True)
    cache, items = {}, []
    for e in data["narrators"]:
        for k, c in enumerate(e["corrections"]):
            key = f"n{e['id']}-{k}"
            text = e[c["part"]]
            got = crop(doc, e, text, c["printed"], OUT / "crops" / f"{key}.png", cache)
            if not got or got["score"] < GOOD:
                got = (crop_manual(doc, key, OUT / "crops" / f"{key}.png")
                       or crop_entry(doc, e, OUT / "crops" / f"{key}.png", cache))
            items.append({"key": key, "kind": kind(c), "narrator": e["id"], "name": e["name"], "pages": e["pages"],
                          "part": c["part"], "printed": c["printed"], "correction": c["correction"],
                          "reason": c["reason"], "context": context(text, c["printed"]),
                          "crop": f"crops/{key}.png" if got else None, "found": got and got["score"],
                          "found_page": got and got["page"], "whole": bool(got and got.get("whole"))})
    byid = {e["id"]: e for e in data["narrators"]}
    for k, (i, printed, why) in enumerate(KEPT):
        e = byid[i]
        key = f"k{i}-{k}"
        part = "biography" if printed in e["biography"] else "name"
        got = crop(doc, e, e[part], printed, OUT / "crops" / f"{key}.png", cache)
        if not got or got["score"] < GOOD:
            got = crop_entry(doc, e, OUT / "crops" / f"{key}.png", cache)
        items.append({"key": key, "kind": "kept", "narrator": i, "name": e["name"], "pages": e["pages"],
                      "part": part, "printed": printed, "correction": None, "reason": why,
                      "context": context(e[part], printed), "crop": f"crops/{key}.png" if got else None,
                      "found": got and got["score"], "found_page": got and got["page"],
                      "whole": bool(got and got.get("whole"))})
    items += hand_links(data["narrators"])
    order = {k: n for n, (k, _) in enumerate(RANKS)}
    items.sort(key=lambda x: (order[x["kind"]], x["narrator"]))
    (OUT / "items.json").write_text(json.dumps({"ranks": RANKS, "items": items}, ensure_ascii=False, indent=1) + "\n",
                                    encoding="utf-8")
    counts = {k: sum(x["kind"] == k for x in items) for k, _ in RANKS}
    print(f"{len(items)} items: " + ", ".join(f"{v} {k}" for k, v in counts.items() if v)
          + f"; {sum(1 for x in items if not x['crop'])} without a crop")


def hand_links(entries: list[dict]) -> list[dict]:
    """The links decided by hand (content/narrator_links.json, `how: hand`): the hadith's opening words, the
    biography chosen (or none), and the other entries the name could be."""
    import matn
    from narrator_links import resolve, text_words
    if not LINKS.exists():
        return []
    byid = {e["id"]: e for e in entries}
    texts = {h["id"]: h["text"] for h in matn.hadiths()}
    out = []
    for i, links in json.loads(LINKS.read_text(encoding="utf-8")).items():
        for k, x in enumerate(links):
            if x.get("how") != "hand":
                continue
            text = texts[int(i)]
            at = -1
            for _ in range(x["n"]):
                at = text.find(x["text"], at + 1)
            others = [c for c in resolve([w for w, _, _ in text_words(x["text"])], entries) if c != x["narrator"]]
            out.append({"key": f"h{i}-{k}", "kind": "hand", "hadith": int(i), "narrator": x["narrator"] or 0,
                        "name": byid[x["narrator"]]["name"] if x["narrator"] else None,
                        "biography": byid[x["narrator"]]["biography"] if x["narrator"] else None,
                        "text": x["text"], "context": text[max(0, at - 40):at + len(x["text"]) + 120],
                        "others": [{"id": c, "name": byid[c]["name"]} for c in others],
                        "reason": x.get("note", ""), "crop": None})
    return out


def context(text: str, printed: str, span: int = 8) -> str:
    """The printed words with a few words either side."""
    at = text.find(printed)
    before = text[:at].split()[-span:]
    after = text[at + len(printed):].split()[:span]
    return " ".join(before + [printed] + after)


if __name__ == "__main__":
    main()
