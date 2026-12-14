/**
 * @jest-environment node
 */
import { act, renderHook } from '@testing-library/react-native';

import { removeAllBookmarks, restoreBookmark, setBookmarked, useBookmarks } from './bookmarks';
import { openUserDb } from './testing';
import { migrateUserDb } from './user';

const mockDb = openUserDb();
migrateUserDb(mockDb);
jest.mock('./userDb', () => ({ userDb: () => mockDb }));

beforeEach(() => removeAllBookmarks());

test('every screen sees a change at once', async () => {
  const { result } = await renderHook(() => useBookmarks());
  await act(async () => setBookmarked(7, true));
  expect(result.current.map((b) => b.hadithId)).toEqual([7]);
  await act(async () => setBookmarked(7, false));
  expect(result.current).toEqual([]);
});

test('undo puts a removed bookmark back in its place among the others', async () => {
  jest.useFakeTimers({ now: 1000 });
  try {
    const { result } = await renderHook(() => useBookmarks());
    for (const id of [1, 2, 3]) {
      jest.setSystemTime(Date.now() + 1000);
      await act(async () => setBookmarked(id, true));
    }
    expect(result.current.map((b) => b.hadithId)).toEqual([3, 2, 1]);
    const middle = result.current[1];
    await act(async () => setBookmarked(2, false));
    expect(result.current.map((b) => b.hadithId)).toEqual([3, 1]);
    await act(async () => restoreBookmark(middle));
    expect(result.current).toContainEqual(middle);
    expect(result.current.map((b) => b.hadithId)).toEqual([3, 2, 1]);
  } finally {
    jest.useRealTimers();
  }
});
