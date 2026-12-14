/**
 * @jest-environment node
 */
import type { UserDb } from './user';
import { createUserDbStore, RETRY_MS } from './userDbStore';

// user.db stands in as a value the test reads and writes, and can make fail.
let mockFailing = false;
const mockDb = { value: 1 };
jest.mock('./userDb', () => ({
  userDb: () => {
    if (mockFailing) throw new Error('disk I/O error');
    return mockDb;
  },
}));
const asDb = (db: UserDb) => db as unknown as typeof mockDb;

beforeEach(() => {
  mockFailing = false;
  mockDb.value = 1;
  jest.useFakeTimers({ now: 0 });
});
afterEach(() => jest.useRealTimers());

const read = jest.fn((db: UserDb) => asDb(db).value);

test('it reads user.db once, and keeps what it read', () => {
  read.mockClear();
  const store = createUserDbStore(read, 0);
  expect(store.get()).toBe(1);
  expect(store.get()).toBe(1);
  expect(read).toHaveBeenCalledTimes(1);
});

test('if user.db can not be read, it shows the fallback, and tries again only after a while', () => {
  read.mockClear();
  const store = createUserDbStore(read, 0);
  mockFailing = true;
  expect(store.get()).toBe(0);
  mockFailing = false;
  expect(store.get()).toBe(0);
  jest.setSystemTime(RETRY_MS);
  expect(store.get()).toBe(1);
});

test('a write shows what user.db then holds, and tells every subscriber', () => {
  const store = createUserDbStore(read, 0);
  const listener = jest.fn();
  const unsubscribe = store.subscribe(listener);
  store.write((db) => {
    asDb(db).value = 2;
  });
  expect(store.get()).toBe(2);
  expect(listener).toHaveBeenCalledTimes(1);
  unsubscribe();
  store.write(() => {});
  expect(listener).toHaveBeenCalledTimes(1);
});

test('a write that fails changes nothing on screen', () => {
  const store = createUserDbStore(read, 0);
  expect(store.get()).toBe(1);
  store.write(() => {
    throw new Error('disk full');
  });
  expect(store.get()).toBe(1);
});

test('show() shows the change at once, and keeps it when user.db can not be written', () => {
  const store = createUserDbStore(read, 0);
  mockFailing = true;
  store.show(5, () => {});
  expect(store.get()).toBe(5);
});
