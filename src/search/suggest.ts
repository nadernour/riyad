import { MIN_QUERY_LENGTH } from './simplify';

// For «هل تقصد؟»: the word of the book closest to a word that isn't in it, as a typing slip would leave it: a letter
// wrong, missing or extra (the edit distance). Short words may be one letter off, longer ones two, so a slip is
// caught without suggesting a word that only looks alike. Of words as close, the one the book has most. Never a word
// too short to search for (من، في), which the suggestion would then leave out.
export function closestWord(word: string, vocabulary: [string, number][]): string | null {
  const most = word.length <= 5 ? 1 : 2;
  let best: { word: string; distance: number; count: number } | null = null;
  for (const [known, count] of vocabulary) {
    if (known.length < MIN_QUERY_LENGTH || Math.abs(known.length - word.length) > most) continue;
    const distance = editDistance(word, known, best ? Math.min(best.distance, most) : most);
    if (distance === null) continue;
    if (!best || distance < best.distance || (distance === best.distance && count > best.count)) {
      best = { word: known, distance, count };
    }
  }
  return best?.word ?? null;
}

// The letters to change, add or remove to make one word the other, or null when that is more than `most`.
export function editDistance(a: string, b: string, most: number): number | null {
  let previous = Array.from({ length: b.length + 1 }, (_, i) => i);
  for (let i = 1; i <= a.length; i++) {
    const row = [i];
    let smallest = i;
    for (let j = 1; j <= b.length; j++) {
      const cost = a[i - 1] === b[j - 1] ? 0 : 1;
      row[j] = Math.min(previous[j] + 1, row[j - 1] + 1, previous[j - 1] + cost);
      smallest = Math.min(smallest, row[j]);
    }
    // Every way on is already too far.
    if (smallest > most) return null;
    previous = row;
  }
  const distance = previous[b.length];
  return distance <= most ? distance : null;
}
