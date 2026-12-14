// The same steps as simplify() in book_data/tools/arabic.py, which builds hadith.search_text: a query must be simplified
// exactly as the text was. database/simplify.json has the test cases both must pass (database/README.md, "Search").
// One step more, for queries only, comes first: the letters a Persian or Urdu keyboard types for Arabic ones (ی for
// ي, ک for ك, ہ for ه, ۃ for ة), which would otherwise split a word in two. The book's text has none of them, so its
// simplified form is the build's all the same.
export function simplify(text: string): string {
  return foldKeyboardLetters(text)
    .replace(/ﷺ/g, ' صلى الله عليه وسلم ') // the salutation ﷺ, written out
    .replace(/[ؐ-ًؚ-ٰٟۖ-ۭـ]/g, '') // tashkeel and tatweel
    .replace(/[أإآٱ]/g, 'ا')
    .replace(/ى/g, 'ي')
    .replace(/ة/g, 'ه')
    .replace(/[^ء-ي]+/g, ' ') // anything else but letters: one space
    .trim();
}

// The shortest word search looks for: the index is of trigrams, so a shorter one matches nothing.
export const MIN_QUERY_LENGTH = 3;

// The words of a query that search looks for, simplified: each one anywhere in a hadith, in any order, even inside a
// word. Shorter words (من، في) are left out, as they match nothing.
export function searchWords(query: string): string[] {
  return [...new Set(simplify(query).split(' ').filter((word) => word.length >= MIN_QUERY_LENGTH))];
}

// Written with escapes, as Arabic in a character class shows reordered: ی ے → ي, ک → ك, ہ ھ → ه, ۃ ۀ → ة.
const KEYBOARD_LETTERS: [RegExp, string][] = [
  [/[\u06CC\u06D2]/g, '\u064A'],
  [/\u06A9/g, '\u0643'],
  [/[\u06C1\u06BE]/g, '\u0647'],
  [/[\u06C3\u06C0]/g, '\u0629'],
];

export function foldKeyboardLetters(text: string): string {
  return KEYBOARD_LETTERS.reduce((folded, [letters, arabic]) => folded.replace(letters, arabic), text);
}
