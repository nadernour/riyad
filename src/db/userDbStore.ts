import type { UserDb } from './user';
import { userDb } from './userDb';

// Data read from user.db that several screens show at once (the bookmarks, the settings), for useSyncExternalStore:
// it is read once, kept, and read again after a change, and every screen that subscribed re-renders together.
export interface UserDbStore<T> {
  subscribe(listener: () => void): () => void;
  // What user.db holds. If it can't be read, the fallback: the rest of the app works on without it, and it is tried
  // again only after RETRY_MS, rather than at every render.
  get(): T;
  // Writes, then shows what user.db holds: a write that fails changes nothing on screen.
  write(change: (db: UserDb) => void): void;
  // Shows `next` at once, then writes: a write that fails leaves it shown until the app is closed.
  show(next: T, change: (db: UserDb) => void): void;
}

export const RETRY_MS = 5000;

export function createUserDbStore<T>(read: (db: UserDb) => T, fallback: T): UserDbStore<T> {
  const listeners = new Set<() => void>();
  let snapshot: T | null = null;
  // When user.db last failed to be read.
  let failedAt = -Infinity;

  const notify = () => listeners.forEach((listener) => listener());
  const tryWrite = (change: (db: UserDb) => void) => {
    try {
      change(userDb());
    } catch {
      // See write() and show().
    }
  };

  return {
    subscribe(listener) {
      listeners.add(listener);
      return () => {
        listeners.delete(listener);
      };
    },
    get() {
      if (snapshot === null) {
        if (Date.now() - failedAt < RETRY_MS) return fallback;
        try {
          snapshot = read(userDb());
        } catch {
          failedAt = Date.now();
          return fallback;
        }
      }
      return snapshot;
    },
    write(change) {
      tryWrite(change);
      snapshot = null;
      notify();
    },
    show(next, change) {
      snapshot = next;
      tryWrite(change);
      notify();
    },
  };
}
