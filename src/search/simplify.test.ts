import { searchWords, simplify } from './simplify';

const { cases } = require('../../database/simplify.json') as { cases: [string, string][] };

test('has the test cases', () => {
  expect(cases.length).toBeGreaterThan(0);
});

test.each(cases)('simplify(%j)', (input, expected) => {
  expect(simplify(input)).toBe(expected);
});

// Not in database/simplify.json, which the build's simplify() must pass too: these letters are only ever typed.
test.each([
  ['\u0639\u0644\u06CC\u0647', 'عليه'], // علیه, with the Persian yeh
  ['\u0627\u0644\u0630\u06A9\u0631', 'الذكر'], // الذکر, with the keheh
  ['\u0635\u0644\u0627\u06C3', 'صلاه'], // صلاۃ, with the Urdu teh marbuta goal
  ['\u0631\u062D\u0645\u06C1', 'رحمه'], // رحمہ, with the Urdu heh goal
])('a Persian or Urdu keyboard\'s letters are read as the Arabic ones: %s', (typed, expected) => {
  expect(simplify(typed)).toBe(expected);
  expect(searchWords(typed)).toEqual([expected]);
});
