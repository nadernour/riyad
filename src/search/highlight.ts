import { foldKeyboardLetters, searchWords, simplify } from './simplify';

// Where a search matched in a text as it is shown, with its tashkeel. Search matches the simplified text, which has
// fewer characters (database/README.md, "Search"), so the text is simplified here one character at a time, keeping
// where each character came from: simplifyMapped(text).simplified is always simplify(text) (tested on every hadith).
export interface Range {
  start: number;
  end: number;
}

// Written with escapes: Arabic in a character class shows reordered, and is easily copied so.
export const MARK = /[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]/; // tashkeel and tatweel, as simplify() removes them
export const LETTER = /[\u0621-\u064A]/;
const SALUTATION = ' صلي الله عليه وسلم '; // ﷺ written out, as simplify() writes it, with ى as ي

function normalize(typed: string): string {
  const char = foldKeyboardLetters(typed);
  if (/[أإآٱ]/.test(char)) return 'ا';
  if (char === 'ى') return 'ي';
  if (char === 'ة') return 'ه';
  return char;
}

export function simplifyMapped(text: string): { simplified: string; origin: number[] } {
  const out: string[] = [];
  const origin: number[] = [];
  const emit = (char: string, from: number) => {
    // Anything but letters is one space, and none at the start.
    if (char === ' ' && (out.length === 0 || out[out.length - 1] === ' ')) return;
    out.push(char);
    origin.push(from);
  };
  for (let i = 0; i < text.length; i++) {
    const char = text[i];
    if (char === 'ﷺ') {
      for (const written of SALUTATION) emit(written, i);
    } else if (!MARK.test(char)) {
      const normal = normalize(char);
      emit(LETTER.test(normal) ? normal : ' ', i);
    }
  }
  // None at the end either.
  if (out[out.length - 1] === ' ') {
    out.pop();
    origin.pop();
  }
  return { simplified: out.join(''), origin };
}

// Every place in the text a query matches, as search finds it: each of its words, anywhere, even inside a word, and
// the whole query where it is together as typed (short words and all, as relevance ranks it), so a phrase is one
// highlight. A match takes in the marks on its last letter.
export function findMatches(text: string, query: string): Range[] {
  const words = searchWords(query);
  if (words.length === 0) return [];
  const phrase = simplify(query);
  const mapped = simplifyMapped(text);
  const found = (words.includes(phrase) ? words : [phrase, ...words]).flatMap((needle) => places(text, mapped, needle));
  found.sort((a, b) => a.start - b.start);
  const ranges: Range[] = [];
  for (const range of found) {
    const last = ranges[ranges.length - 1];
    if (last && range.start <= last.end) last.end = Math.max(last.end, range.end);
    else ranges.push({ ...range });
  }
  return ranges;
}

// The first place the whole query is together, as typed, in the text: what a search result's excerpt shows when
// there is one, rather than the first of its words, which can be a common word far from it.
export function findPhrase(text: string, query: string): Range | null {
  const phrase = simplify(query);
  if (searchWords(query).length === 0) return null;
  return places(text, simplifyMapped(text), phrase, 1)[0] ?? null;
}

function places(
  text: string,
  { simplified, origin }: { simplified: string; origin: number[] },
  needle: string,
  most = Infinity,
): Range[] {
  const found: Range[] = [];
  for (let at = simplified.indexOf(needle); at >= 0 && found.length < most; at = simplified.indexOf(needle, at + 1)) {
    let end = origin[at + needle.length - 1] + 1;
    while (end < text.length && MARK.test(text[end])) end++;
    found.push({ start: origin[at], end });
  }
  return found;
}

// A text cut into spans, each in a match or not, for drawing the matches apart.
export function splitAt<T extends { text: string }>(
  pieces: T[],
  ranges: Range[],
): (T & { matched: boolean })[] {
  const spans: (T & { matched: boolean })[] = [];
  let offset = 0;
  for (const piece of pieces) {
    const pieceEnd = offset + piece.text.length;
    let at = offset;
    for (const range of ranges) {
      if (range.end <= at || range.start >= pieceEnd) continue;
      const start = Math.max(range.start, at);
      if (start > at) spans.push({ ...piece, text: piece.text.slice(at - offset, start - offset), matched: false });
      const end = Math.min(range.end, pieceEnd);
      spans.push({ ...piece, text: piece.text.slice(start - offset, end - offset), matched: true });
      at = end;
    }
    if (at < pieceEnd) spans.push({ ...piece, text: piece.text.slice(at - offset), matched: false });
    offset = pieceEnd;
  }
  return spans;
}

// How much of the text before the first match a search result shows, so the match has some context, and about how
// much in all: it shows two lines, and the rest needn't be laid out.
const BEFORE = 30;
const LENGTH = 200;

// The part of a text a search result shows: from a little before the first match, or the match given, starting at a
// word, with the matches in it. Without a match, the text's start.
export function snippet(text: string, ranges: Range[], focus?: Range | null): { text: string; ranges: Range[] } {
  // One space for each line break, so the ranges still fit.
  const flat = text.replace(/\s/g, ' ');
  const first = focus ?? ranges[0];
  let from = 0;
  if (first && first.start > BEFORE) {
    const space = flat.indexOf(' ', first.start - BEFORE);
    from = space >= 0 && space < first.start ? space + 1 : first.start;
  }
  // It ends at the end of a word, so a letter keeps its marks, and takes in the whole of a match it reaches.
  let to = flat.indexOf(' ', Math.min(flat.length, from + LENGTH));
  if (to < 0) to = flat.length;
  for (const range of ranges) if (range.start < to && range.end > to) to = range.end;
  const prefix = from > 0 ? '… ' : '';
  const shift = prefix.length - from;
  return {
    text: prefix + flat.slice(from, to),
    ranges: ranges
      .filter((range) => range.start >= from && range.start < to)
      .map((range) => ({ start: range.start + shift, end: range.end + shift })),
  };
}
