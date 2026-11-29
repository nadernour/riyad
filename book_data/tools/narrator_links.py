"""Content step 6: link each hadith to the biographies of the narrators its isnad names (docs/narrators.md, "Linking").

Usage: python tools/narrator_links.py propose [--draft]   link every hadith's isnad to the biographies it can settle,
                                                            keeping the links decided by hand, and list the names left open
"""

import argparse
import json
import re
from collections import Counter
from functools import cache

import matn
from arabic import normalize_word, words
from narrators import corrected, load
from sources import ROOT

TEXT_WORD = re.compile(r"[ء-يٱً-ْٰ]+")
KUNYA = {"ابي": "ابو", "ابا": "ابو"}
# words that end a name in the isnad
STOP = {"رضي", "وكان", "السابق", "الذي", "وقد", "وهو", "وهي", "قال", "قالت", "قالا", "قالوا", "ان", "انه", "انها", "انهما", "انهم", "سمعت", "سمع", "يقول", "تقول",
        "يرفعه", "مرفوعا", "كان", "كانت", "كنا", "ايضا", "يبلغ", "حدثهم", "يحدث", "عن", "وعن", "النبي", "رسول",
        "حدثنا", "اخبرنا", "اخبرني", "حدثني", "انا", "فيما", "يروي", "اذ", "انهن", "يبلغ", "لما", "حين"}
PRONOUNS = {"عنه", "وعنه", "عنها", "وعنها", "عنهما", "وعنهما"}


def norm_name(w: str) -> list[str]:
    """One word of a name, normalized: the kunya's case («أبي», «أبا») written «ابو», and «عبدالله» as two words."""
    w = normalize_word(w)
    if not w:
        return []
    w = KUNYA.get(w, w)
    if w.startswith("عبدال") and len(w) > 6:
        return ["عبد", w[3:]]
    return [w]


def name_words(text: str) -> list[str]:
    return [x for w in text.split() for x in norm_name(w)]


def text_words(text: str) -> list[tuple[str, int, int]]:
    """A hadith's words as (normalized, start, end), normalized as norm_name does."""
    out = []
    for m in TEXT_WORD.finditer(text):
        for x in norm_name(m.group()):
            out.append((x, m.start(), m.end()))
    return out


def split_name(name: str) -> tuple[list[str], list[str]]:
    """An entry's name as (the name, the words in brackets): «ابي بن كعب ( ابو المنذر )»."""
    inner = re.findall(r"[(«]([^()«»]*)[)»]", name)
    outer = re.sub(r"[(«][^()«»]*[)»]", " ", name)
    return name_words(outer.replace("،", " ")), [w for part in inner for w in name_words(part)]


def see_target(e: dict, entries: list[dict]) -> int | None:
    """The biography a cross-reference sends the reader to: the name after «اسمه» / «اسمها», matched to an entry of
    the names (section 1) by its first words. `propose` uses the `see` the entry has, set from this and checked by
    hand («عائذ بن عبد الله» is section 1's «عائذ بن عبيد الله»)."""
    text = corrected(e)["biography"]
    m = (re.search(r"اسم(?:ه|ها)?\s*«\s*([^«»]+?)\s*»", text)
         or re.search(r"اسم(?:ه|ها)?\s*[(]?\s*([^«»()،.]+?)\s*[)]?\s*(?:،|\.|انظر|تقدم|وقيل|ويقال|$)", text))
    if not m:
        return None
    want = name_words(m.group(1))
    best = []
    for x in entries:
        if x["section"] != 1:
            continue
        have, _ = split_name(corrected(x)["name"])
        k = 0
        while k < min(len(want), len(have)) and want[k] == have[k]:
            k += 1
        if k >= 2 or (k == 1 and len(have) == 1):
            best.append((k, x["id"]))
    if not best:
        return None
    top = max(k for k, _ in best)
    ids = [i for k, i in best if k == top]
    return ids[0] if len(ids) == 1 else None


def isnad(text: str, firsts: set[str] = frozenset()) -> list[tuple[int, int, list[str]]]:
    """The names at the head of a hadith: «عن X [رضي الله عنه] [عن Y]», «عن X وY», or «حديث X» where a hadith is only
    pointed to («حديث عائشة … وقد سبق»), or a name the text opens with, «رضي الله عنه» after it. Each as (first word, end word,
    words), indexes into text_words(text). A name joined by «و» starts with a kunya, «عبد», «بن», or a word that
    begins an entry's name (`firsts`: «ابن عباس وعمران بن حصين»). A hadith that opens «وعنه» gives the pronoun alone."""
    ws = [w for w, _, _ in text_words(text)][:80]

    def joins(w: str) -> bool:
        return w.startswith("و") and (KUNYA.get(w[1:], w[1:]) in ("ابو", "ام", "عبد", "بن") or w[1:] in firsts)

    if ws and ws[0] in PRONOUNS:
        return [(0, 1, [ws[0]])]
    out, k = [], 0
    if ws[:2] == ["فيه", "حديث"]:                  # «فيه حديث ابن عمر السابق»: a hadith given before
        k = 1
    alternative = False                                # after «او»: «عن أبي هريرة أو أبي سعيد»
    while k < len(ws):
        w = ws[k]
        if out and w == "او" and k == out[-1][1]:
            k, alternative = k + 1, True
            continue
        joined = out and joins(w) and ws[k - 1] not in STOP
        opens = not out and w == "حديث" and k <= 1     # «حديث عائشة …», as «عن عائشة»
        named = k == 0 and w not in ("عن", "وعن", "حديث") and "رضي" in ws[1:6]   # «أم كلثوم رضي الله عنها أنها …»
        if w in ("عن", "وعن") or joined or opens or named or alternative:
            if w in ("عن", "وعن") or opens:
                k += 1
            start = k
            first = KUNYA.get(ws[k][1:], ws[k][1:]) if joined else (ws[k] if k < len(ws) else "")
            alternative = False
            j = k + 1
            while j < len(ws) and ws[j] not in STOP and ws[j] != "او" and not (ws[j].startswith("و") and (KUNYA.get(ws[j][1:], ws[j][1:]) in ("ابو", "ام") or ws[j][1:] in firsts)):
                j += 1
            if first and first not in ("النبي", "رسول"):
                out.append((start, j, [first] + ws[k + 1:j]))
            k = j
            if k < len(ws) and ws[k] == "رضي":
                k += 3
            continue
        break
    return out


# «ابن فلان» the book gives no cross-reference for (section 3), with where Nawawi names him in full (normalize_word
# writes «ابن» «بن»)
ALIASES = {("بن", "عباس"): (["عبد", "الله", "بن", "عباس"], "h. 11")}
# a biography that calls its man a Tabi'i: «تابعي», «التابعي», «من كبار التابعين», «احد التابعين»
TABII = re.compile(r"(?<![ء-ي])(?:ال)?تابعي(?:ة)?(?![ء-ي])|(?:احد|من|علماء|كبار|اوساط|صغار|ثقات) (?:ال)?تابعين")
RELATIVES = {"ابيه", "ابيها", "جده", "جدته", "امه", "عمه", "عمها", "خاله", "اخيه"}
CONNECTORS = {"بن", "بنت", "ابو", "ام", "عبد"}


def bare(w: str) -> str:
    """A word of a name without «ال», which names take or drop («عمران بن الحصين», «عمران بن حصين»)."""
    return w[2:] if w.startswith("ال") and len(w) > 4 else w


def keys_of(i: int, entries: list[dict]) -> list[tuple[str, ...]]:
    """The words that name an entry in an isnad: its name's first three, and each cross-reference to it of three
    words or more («ابو امامة الباهلي»)."""
    out = [tuple(split_name(corrected(e)["name"])[0][:3]) for e in entries
           if e["id"] == i or e.get("see") == i]
    return [k for k in out if len(k) >= 2]


def candidates(phrase: list[str], entries: list[dict]) -> dict[int, int]:
    """The entries a name in the isnad can mean, each with how many of its words it matches. An entry matches where
    its name is found in the phrase word by word from its first word, until either ends («جابر» matches «جابر بن
    سمرة» and «جابر بن عبد الله»); a genealogy that goes on differently doesn't match («كعب بن مالك» isn't «كعب بن
    عياض»). Its kunya in brackets matches where the phrase has it. A cross-reference (a kunya, «ابن فلان») stands for
    the biography it sends the reader to."""
    out: dict[int, int] = {}
    phrase = [bare(w) for w in phrase]
    for e in entries:
        target = e.get("see") or e["id"]
        if e["section"] == 4:
            continue                                      # the compilers, who aren't in the isnad
        if e["section"] in (2, 3) and not e.get("see") and re.search(r"انظر|تقدم", e["biography"]):
            continue                                      # a cross-reference not resolved yet
        name, inner = split_name(corrected(e)["name"])   # the name as the app shows it: «طلق», not the print's «طارق»
        name, inner = [bare(w) for w in name], [bare(w) for w in inner]
        score = 0
        # not inside a genealogy or a kunya: «مالك» in «كعب بن مالك», «علي» in «أبو علي»
        for a in [k for k, w in enumerate(phrase) if name and w == name[0] and (k == 0 or phrase[k - 1] not in CONNECTORS)]:
            c = 0
            while c < len(name) and a + c < len(phrase) and phrase[a + c] == name[c]:
                c += 1
            if name[c - 1] in CONNECTORS:
                continue
            if c == len(name) or a + c == len(phrase) or phrase[a + c] not in name[c:c + 1] and phrase[a + c - 1] not in ("بن", "بنت"):
                score = max(score, 2 * c)                 # a name's words weigh twice a kunya's
        if inner and inner[0] in ("ابو", "ام"):
            for a in range(len(phrase) - len(inner) + 1):
                if phrase[a:a + len(inner)] == inner:
                    score += len(inner) if score else len(inner) / 2   # a kunya alone weighs less than a name
                    break
        if score:
            out[target] = max(out.get(target, 0), score)
    return out


def resolve(phrase: list[str], entries: list[dict]) -> list[int]:
    """The best-matching entries for a name in the isnad: one, several (ambiguous), or none."""
    found = candidates(phrase, entries)
    if not found:
        return []
    top = max(found.values())
    return sorted(i for i, v in found.items() if v == top)


def from_collections(text: str, ids: list[int], entries: list[dict]) -> dict[int, list[str]]:
    """Which of these entries the collections' isnad names, for a name the isnad leaves ambiguous («جابر»): the
    collection hadith that share the most runs of four words with this one (hadith-api's six books and the Muwatta,
    which give the whole isnad), and in each, the words before the hadith's own begin. An entry is named there if
    its name's first three words are («جابر بن عبد», «جابر بن سمره»). Returns {id: ["bukhari 1234", …]}."""
    texts, index = matn.collection_index()
    ns = words(text)
    grams = list(zip(ns, ns[1:], ns[2:], ns[3:]))
    votes = {}
    for g in set(grams):
        hits = index.get(g, ())
        if len(hits) < 400:
            for k in hits:
                votes[k] = votes.get(k, 0) + 1
    keys = distinct({i: keys_of(i, entries) for i in ids})
    out: dict[int, list[str]] = {i: [] for i in ids}
    for k, shared in sorted(votes.items(), key=lambda kv: (-kv[1], kv[0]))[:6]:
        if shared < 3:
            break
        name, number, ws = texts[k]
        theirs = [n for _, n in ws]
        first = next((j for j in range(len(theirs) - 3) if tuple(theirs[j:j + 4]) in set(grams)), len(theirs))
        head = [x for w, _ in ws[:first + 4] for x in norm_name(w)]
        for i, ks in keys.items():
            if any(tuple(head[j:j + len(key)]) == key for key in ks for j in range(len(head))):
                out[i].append(f"{name} {number}")
    return out


def distinct(keys: dict[int, list[tuple]]) -> dict[int, list[tuple]]:
    """Each entry's keys without those another entry has too, or that begin another's («ابو امامة»)."""
    every = [(i, k) for i, ks in keys.items() for k in ks]
    return {i: [k for k in ks if not any(j != i and (o[:len(k)] == k or k[:len(o)] == o) for j, o in every)]
            for i, ks in keys.items()}


HEAD = 60              # how many words of a collection hadith hold its isnad
LINKERS = {"عن", "حدثنا", "اخبرنا", "حدثني", "اخبرني", "حدثه", "سمعت", "سمع", "قال", "قالا", "انه", "ان", "انبانا"}


@cache
def heads() -> list[tuple[str, int, tuple[str, ...]]]:
    """The collections' hadith as (collection, number, the first HEAD words normalized as norm_name does)."""
    texts, _ = matn.collection_index()
    return [(name, number, tuple(x for _, n in ws[:HEAD] for x in norm_name(n))) for name, number, ws in texts]


def by_student(text: str, phrase: list[str], ids: list[int], entries: list[dict]) -> tuple[dict[int, list[str]], list[str]]:
    """Which of these entries a bare name in the isnad («جابر») is, by who narrates from him: in the collection
    hadith that share the most runs of four words with this one, the narrator before «عن جابر» (its student,
    «عطاء»); then the collection hadith where that student names him in full («عطاء عن جابر بن عبد الله»).
    Returns ({id: those hadith}, the matching hadith the students were taken from)."""
    texts, index = matn.collection_index()
    ns = words(text)
    grams = set(zip(ns, ns[1:], ns[2:], ns[3:]))
    votes = Counter(k for g in grams for k in index.get(g, ()) if len(index[g]) < 400)
    keys = distinct({i: [k for k in keys_of(i, entries) if len(k) >= 3] for i in ids})
    said = tuple(phrase)                      # the name as the isnad has it: «جابر», «ابو امامه»
    n = len(said)
    students, matched = set(), []
    for k, shared in sorted(votes.items(), key=lambda kv: (-kv[1], kv[0]))[:4]:
        if shared < 3:
            break
        name, number, head = heads()[k]
        for j in range(len(head) - n):
            if (head[j] == "عن" and head[j + 1:j + 1 + n] == said
                    and not any(head[j + 1:j + 1 + len(k)] == k for ks in keys.values() for k in ks)
                    and (j + 1 + n == len(head) or head[j + 1 + n] != "بن")):
                a = j
                while a > 0 and j - a < 4 and head[a - 1] not in LINKERS:
                    a -= 1
                if a < j:
                    students.add(head[a:j])
                    matched.append(f"{name} {number}")
    out = {i: [] for i in ids}
    if not students:
        return out, matched
    for name, number, head in heads():
        for student in students:
            m = len(student)
            for j in range(len(head) - m):
                if head[j:j + m] == student and head[j + m] == "عن":
                    for i, ks in keys.items():
                        if any(head[j + m + 1:j + m + 1 + len(k)] == k for k in ks):
                            out[i].append(f"{name} {number}")
    return out, sorted(set(matched))


# ---------------------------------------------------------------- the links

LINKS = ROOT / "content" / "narrator_links.json"
FEMALE_PRONOUNS = {"عنها", "وعنها"}
DUAL_PRONOUNS = {"عنهما", "وعنهما"}


def female(e: dict) -> bool:
    name, _ = split_name(e["name"])
    return "بنت" in name or (bool(name) and name[0] == "ام")


def draft_entries() -> list[dict]:
    """For trying the linker before the transcription is done: the entries transcribed so far, then the OCR draft's
    for the pages not transcribed yet, numbered on (those numbers will change)."""
    import narrators
    data = load()
    out = [dict(e) for e in data["narrators"]]
    for n in range(data["transcribed_to_page"] + 1, narrators.LAST + 1):
        out += [dict(e, id=None, corrections=[]) for e in narrators.page_draft(n)[0]]
    for k, e in enumerate(out):
        e["id"] = k + 1
    for e in out:
        if e["section"] in (2, 3) and not e.get("see") and re.search(r"انظر|تقدم", e["biography"]):
            e["see"] = see_target(e, out)
    return out


def span(text: str, tw: list, a: int, b: int, first: str) -> tuple[str, int]:
    """The isnad's words a..b as written in the text, and which occurrence of that phrase it is. A name joined by
    «و» («وأبي هريرة») starts after the «و»."""
    start, end = tw[a][1], tw[b - 1][2]
    if tw[a][0] != first and text[start] == "و":
        start += 1
    phrase = text[start:end]
    return phrase, text[:start].count(phrase) + 1


def propose(entries: list[dict]) -> tuple[dict[int, list[dict]], list[dict]]:
    """The links the tool can settle, by hadith, and the names it can't. A name settles when one entry matches it
    best (`name`), or when several do and the collections' isnad names one of them only (`collections`). «ابن عباس»,
    which the book gives no cross-reference for, is the one Nawawi names in full at his first hadith (`alias`). Where
    several fit, «رضي الله عنه» after the name rules out those the book calls a Tabi'i (`companion`); then the
    collections' isnad (`collections`); then who narrates from him there (`student`, by_student). «وعنه»,
    «وعنها» and «وعنهما» take the narrator of the hadith before (`pronoun`), the woman for «عنها», both for «عنهما»."""
    byid = {e["id"]: e for e in entries}
    firsts = {n[0] for e in entries if e["section"] != 4 for n in [split_name(corrected(e)["name"])[0]] if n}
    links, open_ = {}, []
    before: list[dict] = []
    for h in matn.hadiths():
        i, text = h["id"], h["text"]
        tw = text_words(text)
        found = []
        for a, b, ws in isnad(text, firsts):
            phrase, n = span(text, tw, a, b, ws[0])
            item = {"text": phrase, "n": n}
            if ws[0] in PRONOUNS:
                if ws[0] in DUAL_PRONOUNS:
                    pick = [x["narrator"] for x in before]
                    pick = pick if len(pick) == 2 else []
                else:
                    want = ws[0] in FEMALE_PRONOUNS
                    pick = [x["narrator"] for x in before if female(byid[x["narrator"]]) == want][:1]
                    if len({x["narrator"] for x in before if female(byid[x["narrator"]]) == want}) > 1:
                        pick = []
                if pick:
                    found += [{"narrator": p, **item, "how": "pronoun"} for p in pick]
                else:
                    open_.append({"hadith": i, **item, "why": "a pronoun, and the hadith before has no one narrator it fits",
                                  "candidates": [x["narrator"] for x in before]})
                continue
            if ws[0] in RELATIVES:
                continue
            ids = resolve(ws, entries)
            alias = ALIASES.get(tuple(ws[:2]))
            if not ids and alias:
                ids = resolve(alias[0] + ws[2:], entries)
                if len(ids) == 1:
                    found.append({"narrator": ids[0], **item, "how": "alias", "sources": [alias[1]]})
                    continue
            if len(ids) == 1:
                found.append({"narrator": ids[0], **item, "how": "name"})
                continue
            if len(ids) > 1 and pleased(tw, b):
                # «رضي الله عنه» marks a Companion: not one whose biography calls him a Tabi'i
                companions = [k for k in ids if not TABII.search(corrected(byid[k])["biography"])]
                if len(companions) == 1:
                    found.append({"narrator": companions[0], **item, "how": "companion"})
                    continue
                ids = companions or ids
            if ids:
                votes = from_collections(text, ids, entries)
                named = [k for k in ids if votes[k]]
                if len(named) == 1:
                    found.append({"narrator": named[0], **item, "how": "collections", "sources": votes[named[0]][:3]})
                    continue
                full, matched = by_student(text, ws, ids, entries)
                counts = sorted(((len(set(v)), k) for k, v in full.items() if v), reverse=True)
                named = [counts[0][1]] if counts and (len(counts) == 1 or counts[0][0] >= 10 * counts[1][0]) else []
                if named and counts[0][0] >= 2:
                    found.append({"narrator": named[0], **item, "how": "student",
                                  "sources": matched[:2] + sorted(set(full[named[0]]))[:3]})
                    continue
                open_.append({"hadith": i, **item, "why": "several entries fit", "candidates": ids,
                              "collections": {k: v[:3] for k, v in votes.items() if v},
                              "students": {k: len(set(v)) for k, v in full.items() if v}})
            else:
                open_.append({"hadith": i, **item, "why": "no entry fits", "candidates": []})
        links[i] = found
        if found:
            before = found
    return links, open_


def pleased(tw: list, b: int) -> bool:
    """Whether «رضي الله عنه» follows the name, after any names joined to it («عن أبي سعيد وأبي هريرة رضي الله
    عنهما»): the first word after it that ends a name is «رضي»."""
    for w, _, _ in tw[b:b + 15]:
        if w == "رضي":
            return True
        if w in STOP or w in PRONOUNS:
            return False
    return False


def kept() -> dict[int, list[dict]]:
    if not LINKS.exists():
        return {}
    return {int(k): v for k, v in json.loads(LINKS.read_text(encoding="utf-8")).items()}


def merged(links: dict[int, list[dict]]) -> dict[int, list[dict]]:
    """The tool's links with the decisions made by hand (`how: hand`) kept: a hand link replaces the tool's for the
    same words of the hadith, and a hand link with no narrator (`null`) says the name has no biography."""
    hand = {i: [x for x in v if x.get("how") == "hand"] for i, v in kept().items()}
    out = {}
    for i, v in links.items():
        mine = hand.get(i, [])
        keys = {(x["text"], x["n"]) for x in mine}
        out[i] = [x for x in v if (x["text"], x["n"]) not in keys] + mine
    return out


def cmd_propose(draft: bool) -> None:
    entries = draft_entries() if draft else load()["narrators"]
    byid = {e["id"]: e for e in entries}
    links, open_ = propose(entries)
    hand = {(i, x["text"], x["n"]) for i, v in kept().items() for x in v if x.get("how") == "hand"}
    open_ = [o for o in open_ if (o["hadith"], o["text"], o["n"]) not in hand]
    hows = {}
    for v in merged(links).values():
        for x in v:
            hows[x["how"]] = hows.get(x["how"], 0) + 1
    print(f"links: {sum(hows.values())} ({', '.join(f'{v} {k}' for k, v in sorted(hows.items()))});"
          f" names left open: {len(open_)}")
    for o in open_:
        cands = " / ".join(f"#{k} {byid[k]['name']}" for k in o["candidates"])
        print(f"h. {o['hadith']}: «{o['text']}» ({o['n']}) — {o['why']}" + (f": {cands}" if cands else "")
              + (f"; the collections name {o['collections']}" if o.get("collections") else "")
              + (f"; the students name {o['students']}" if o.get("students") else ""))
    if not draft:
        save_links(merged(links))


def save_links(links: dict[int, list[dict]]) -> None:
    LINKS.write_text(json.dumps({str(i): v for i, v in sorted(links.items()) if v}, ensure_ascii=False, indent=1) + "\n",
                     encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("cmd", choices=["propose"])
    parser.add_argument("--draft", action="store_true", help="try it on the OCR draft's entries; write nothing")
    args = parser.parse_args()
    cmd_propose(args.draft)


if __name__ == "__main__":
    main()
