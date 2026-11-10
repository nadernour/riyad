// The same steps as simplify() in book_data/tools/arabic.py, which builds hadith.search_text: a query must be simplified
// exactly as the text was. database/simplify.json has the test cases both must pass (database/README.md, "Search").
export function simplify(text: string): string {
  return text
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
