import type { Piece } from '@/db/content';

import { textSpans } from './spans';

// «عن عمر قال: «إنما الأعمال»» in two pieces: the narration, then the Prophet's words.
const pieces: Piece[] = [
  { role: 'narration', text: 'عن عمر قال: ' },
  { role: 'prophet', text: 'إنما الأعمال' },
];
const at = (word: string) => {
  const start = pieces.map((piece) => piece.text).join('').indexOf(word);
  return { start, end: start + word.length };
};

test('a text with no ranges is its pieces', () => {
  expect(textSpans(pieces, {})).toEqual([
    { text: 'عن عمر قال: ', role: 'narration', matched: false, meanings: [], narrators: [] },
    { text: 'إنما الأعمال', role: 'prophet', matched: false, meanings: [], narrators: [] },
  ]);
});

test('a narrator and a term are spans of their own, with what a tap on them opens', () => {
  const spans = textSpans(pieces, {
    narratorLinks: [{ ...at('عمر'), narratorId: 210, name: 'عمر بن الخطاب' }],
    termLinks: [{ ...at('إنما'), seq: 2 }],
  });
  expect(spans.map((span) => [span.text, span.meanings, span.narrators])).toEqual([
    ['عن ', [], []],
    ['عمر', [], [210]],
    [' قال: ', [], []],
    ['إنما', [2], []],
    [' الأعمال', [], []],
  ]);
});

test('overlapping ranges, and one that crosses into the next piece, cut the text at each of their edges', () => {
  const spans = textSpans(pieces, {
    // From «قال» into the Prophet's words, and a search match inside it.
    termLinks: [
      { start: at('قال').start, end: at('إنما').end, seq: 1 },
      { ...at('إنما'), seq: 3 },
    ],
    highlights: [at('إنما')],
  });
  expect(spans.map((span) => [span.text, span.role, span.matched, span.meanings])).toEqual([
    ['عن عمر ', 'narration', false, []],
    ['قال: ', 'narration', false, [1]],
    ['إنما', 'prophet', true, [1, 3]],
    [' الأعمال', 'prophet', false, []],
  ]);
});

test('one range naming two narrators («وعنهما») opens both', () => {
  const spans = textSpans(pieces, {
    narratorLinks: [
      { ...at('عمر'), narratorId: 5, name: 'أ' },
      { ...at('عمر'), narratorId: 3, name: 'ب' },
    ],
  });
  expect(spans.find((span) => span.text === 'عمر')?.narrators).toEqual([3, 5]);
});

test('the spans always join to the whole text', () => {
  const spans = textSpans(pieces, {
    termLinks: [{ start: 0, end: 30, seq: 1 }],
    highlights: [{ start: 3, end: 5 }],
  });
  expect(spans.map((span) => span.text).join('')).toBe(pieces.map((piece) => piece.text).join(''));
});
