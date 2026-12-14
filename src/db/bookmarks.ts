import { useSyncExternalStore } from 'react';

import { addBookmark, clearBookmarks, listBookmarks, removeBookmark, type Bookmark } from './user';
import { createUserDbStore } from './userDbStore';

// The bookmarks, as every screen that shows them sees them: the reader's button, the bookmarks screen and the side
// menu change together. If user.db can't be read, there are none to show. A change shows what user.db then holds.
const store = createUserDbStore(listBookmarks, [] as Bookmark[]);

// Newest first.
export function useBookmarks(): Bookmark[] {
  return useSyncExternalStore(store.subscribe, store.get);
}

export function useIsBookmarked(hadithId: number): boolean {
  return useBookmarks().some((bookmark) => bookmark.hadithId === hadithId);
}

export function setBookmarked(hadithId: number, bookmarked: boolean) {
  store.write((db) => (bookmarked ? addBookmark(db, hadithId) : removeBookmark(db, hadithId)));
}

// A removed bookmark, put back as it was, in its place among the others.
export function restoreBookmark(bookmark: Bookmark) {
  store.write((db) => addBookmark(db, bookmark.hadithId, bookmark.createdAt));
}

export function removeAllBookmarks() {
  store.write(clearBookmarks);
}
