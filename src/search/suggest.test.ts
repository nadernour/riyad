import { closestWord, editDistance } from './suggest';

test('counts the letters changed, added or removed, up to a limit', () => {
  expect(editDistance('الاحسان', 'الاحسان', 2)).toBe(0);
  expect(editDistance('الاحسات', 'الاحسان', 2)).toBe(1);
  expect(editDistance('الحسان', 'الاحسان', 2)).toBe(1);
  expect(editDistance('علم', 'عمل', 2)).toBe(2);
  expect(editDistance('علم', 'عمل', 1)).toBeNull();
});

test('finds the closest word, the commonest of those as close, within the limit for its length', () => {
  const vocabulary: [string, number][] = [
    ['الاحسان', 3],
    ['الاحساس', 1],
    ['صلاه', 9],
    ['صلاح', 2],
  ];
  expect(closestWord('الاحسات', vocabulary)).toBe('الاحسان');
  expect(closestWord('صلاخ', vocabulary)).toBe('صلاه');
  // A short word may be one letter off, not two.
  expect(closestWord('سلاخ', vocabulary)).toBeNull();
  // Never a word too short to search for, however common.
  expect(closestWord('فين', [['في', 900], ['فيه', 3]])).toBe('فيه');
});
