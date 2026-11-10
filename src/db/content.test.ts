/**
 * @jest-environment node
 */
import path from 'path';

import {
  checkSchema,
  getHadith,
  getHadithCount,
  getInfo,
  listBooks,
  listChapters,
  listHadith,
  search,
  SEARCH_LIMIT,
  suggest,
} from './content';
import { simplify } from '@/search/simplify';

import { openContentDb } from './testing';

const db = openContentDb(path.join(__dirname, '../../database/riyad.db'));

test('the database has the schema the app is written for', async () => {
  await expect(checkSchema(db)).resolves.toBeUndefined();
});

test('info and count agree', async () => {
  const info = await getInfo(db);
  expect(Number(info.hadith)).toBe(await getHadithCount(db));
});

test('hadith 1, with its titles and text', async () => {
  const hadith = await getHadith(db, 1);
  expect(hadith).toMatchObject({ id: 1, bookId: 1, book: 'الكتاب الأول', chapterId: 1 });
  expect(hadith!.page).toBeGreaterThan(0);
  expect(hadith!.pieces.map((piece) => piece.role)).toContain('prophet');
  // Its short title is a phrase of its text, with the text's marks.
  expect(hadith!.pieces.map((piece) => piece.text).join('')).toContain(hadith!.title);
});

test('every hadith number from 1 to the count exists', async () => {
  const count = await getHadithCount(db);
  const ids = await db.getAllAsync<{ id: number }>('SELECT id FROM hadith ORDER BY id', []);
  expect(ids.map((row) => row.id)).toEqual(Array.from({ length: count }, (_, i) => i + 1));
});

test('a hadith that does not exist', async () => {
  expect(await getHadith(db, 0)).toBeNull();
  expect(await getHadith(db, (await getHadithCount(db)) + 1)).toBeNull();
});

test('books and chapters, each with its first hadith', async () => {
  const books = await listBooks(db);
  expect(books).toHaveLength(20);
  expect(books[0]).toMatchObject({ id: 1, title: 'الكتاب الأول', firstHadith: 1 });

  const chapters = await listChapters(db, 1);
  expect(books[0].chapterCount).toBe(chapters.length);
  expect(chapters[0]).toMatchObject({ id: 1, firstHadith: 1 });
  for (let i = 1; i < chapters.length; i++) expect(chapters[i].firstHadith).toBeGreaterThan(chapters[i - 1].firstHadith);
});

test('a list of hadith, in the order asked, without numbers that have none', async () => {
  const list = await listHadith(db, [12, 3, 99999, 7]);
  expect(list.map((hadith) => hadith.id)).toEqual([12, 3, 7]);
  expect(list[0]).toMatchObject({ id: 12, book: 'الكتاب الأول' });
  expect(list[0].title.length).toBeGreaterThan(0);
  expect(await listHadith(db, [])).toEqual([]);
});

describe('search', () => {
  const ids = async (query: string) => (await search(db, query, 'book')).hadith.map((result) => result.id);

  test('finds words, ignoring tashkeel', async () => {
    expect(await ids('إنما الأعمال بالنيات')).toContain(1);
    expect(await ids('إِنَّمَا الأَعْمَالُ')).toContain(1);
  });

  test('ignores the forms of alif, ta marbuta and alif maqsura', async () => {
    expect(await ids('انما الاعمال')).toEqual(await ids('إنما الأعمال'));
    expect(await ids('الصلاة')).toEqual(await ids('الصلاه'));
  });

  test('finds part of a word', async () => {
    expect(await ids('اعمال')).toContain(1);
  });

  test('opens a hadith by its number, in any kind of digits', async () => {
    expect(await ids('1500')).toEqual([1500]);
    expect(await ids('١٥٠٠')).toEqual([1500]);
    expect(await ids('۱۵۰۰')).toEqual([1500]);
    expect(await ids('٧')).toEqual([7]);
    expect(await ids('99999')).toEqual([]);
  });

  test('returns nothing for a query too short to search', async () => {
    expect(await ids('في')).toEqual([]);
    expect(await ids('  ')).toEqual([]);
  });

  test('returns the first matches up to the limit, in the book order, and says there are more', async () => {
    expect((await search(db, 'الله', 'book')).more).toBe(true);
    const found = await ids('الله');
    expect(found).toHaveLength(SEARCH_LIMIT);
    expect(found).toEqual([...found].sort((a, b) => a - b));
    const all = await db.getAllAsync<{ rowid: number }>(
      'SELECT rowid FROM hadith_search WHERE hadith_search MATCH ? ORDER BY rowid',
      ['"الله"'],
    );
    expect(found).toEqual(all.slice(0, SEARCH_LIMIT).map((row) => row.rowid));
  });

  test('returns more matches when asked for more, the first of them the same', async () => {
    const first = (await search(db, 'الله', 'relevance')).hadith.map((hadith) => hadith.id);
    const more = await search(db, 'الله', 'relevance', SEARCH_LIMIT * 2);
    expect(more.hadith).toHaveLength(SEARCH_LIMIT * 2);
    expect(more.hadith.slice(0, SEARCH_LIMIT).map((hadith) => hadith.id)).toEqual(first);
    const all = await search(db, 'الله', 'relevance', 5000);
    expect(all.more).toBe(false);
  });

  test('says there are no more when every match is shown', async () => {
    const results = await search(db, '١٢', 'book');
    expect(results).toMatchObject({ hadith: [{ id: 12 }], more: false });
  });

  test('in order of relevance: the closest matches first, by FTS5 rank, up to the limit', async () => {
    const results = await search(db, 'الصلاة', 'relevance');
    const ranked = await db.getAllAsync<{ rowid: number }>(
      'SELECT rowid FROM hadith_search WHERE hadith_search MATCH ? ORDER BY rank, rowid LIMIT ?',
      ['"الصلاه"', SEARCH_LIMIT],
    );
    expect(results.hadith.map((hadith) => hadith.id)).toEqual(ranked.map((row) => row.rowid));
    expect(results.more).toBe(true);
    // Not the book's order.
    expect(results.hadith.map((hadith) => hadith.id)).not.toEqual(await ids('الصلاة'));
  });

  test('each result has where the query is, in its title and an excerpt of its text', async () => {
    const results = await search(db, 'إنما الأعمال بالنيات', 'book');
    expect(results.query).toBe('إنما الأعمال بالنيات');
    const { excerpt, title, titleMatches } = results.hadith[0];
    expect(excerpt.ranges.length).toBeGreaterThan(0);
    for (const range of excerpt.ranges) {
      expect(['انما الاعمال بالنيات', 'انما', 'الاعمال', 'بالنيات']).toContain(
        simplify(excerpt.text.slice(range.start, range.end)),
      );
    }
    expect(simplify(excerpt.text.slice(excerpt.ranges[0].start, excerpt.ranges[0].end))).toBe('انما الاعمال بالنيات');
    expect(simplify(title.slice(titleMatches[0].start, titleMatches[0].end))).toBe('انما الاعمال بالنيات');
    // A number: the text's start, with nothing to highlight.
    const byNumber = (await search(db, '12', 'book')).hadith[0];
    expect(byNumber.excerpt.text.length).toBeGreaterThan(0);
    expect(byNumber.excerpt.ranges).toEqual([]);
  });

  test('finds hadith with every word of the query, in any order, each anywhere in the text', async () => {
    expect(await ids('بالنيات إنما الأعمال')).toEqual(await ids('إنما الأعمال بالنيات'));
    const both = await ids('الصلاة الزكاة');
    const withBoth = await db.getAllAsync<{ id: number }>(
      "SELECT id FROM hadith WHERE search_text LIKE '%الصلاه%' AND search_text LIKE '%الزكاه%' ORDER BY id",
      [],
    );
    expect(both).toEqual(withBoth.map((row) => row.id));
    expect(both.length).toBeGreaterThan(1);
  });

  test('leaves out words too short to search', async () => {
    expect(await ids('في الصلاة')).toEqual(await ids('الصلاة'));
  });

  test('in order of relevance, the hadith with the words together as typed come first', async () => {
    const results = await search(db, 'الصلاة والزكاة', 'relevance');
    const together = await db.getAllAsync<{ rowid: number }>(
      'SELECT rowid FROM hadith_search WHERE hadith_search MATCH ?',
      ['"الصلاه والزكاه"'],
    );
    expect(together.length).toBeGreaterThan(0);
    const first = results.hadith.slice(0, together.length).map((hadith) => hadith.id);
    expect(first.sort((a, b) => a - b)).toEqual(together.map((row) => row.rowid).sort((a, b) => a - b));
  });

  test("a result's excerpt shows the words together, where the hadith has them so", async () => {
    // The closest first are those with the words together; in most, «الله» is somewhere before them too.
    const results = await search(db, 'سبيل الله', 'relevance');
    const first = results.hadith.slice(0, 20);
    for (const hadith of first) expect(simplify(hadith.excerpt.text)).toContain('سبيل الله');
  });

  test('quotes in a query cannot break the search', async () => {
    await expect(search(db, 'الله" OR "', 'book')).resolves.toBeDefined();
  });
});

describe('suggest', () => {
  test('replaces a word the book does not have with the closest one, as the text writes it', async () => {
    expect(await suggest(db, 'الاحسات')).toBe('الإحسان');
    // The words found are kept as typed.
    expect(await suggest(db, 'الصَّلاة الزكات')).toBe('الصَّلاة الزكاة');
    // A word written with punctuation inside is the words it makes.
    expect(await suggest(db, 'الصلاة،الزكات')).toBe('الصلاه الزكاة');
  });

  test('suggests nothing when every word is found, for a number, or for a word too far from any', async () => {
    expect(await suggest(db, 'الصلاة')).toBeNull();
    expect(await suggest(db, '12')).toBeNull();
    expect(await suggest(db, 'كمبيوتر')).toBeNull();
  });
});
