import { fireEvent, render, screen } from '@testing-library/react-native';
import path from 'path';

import { getHadith, getNarrator, type Hadith } from '@/db/content';
import { openContentDb } from '@/db/testing';

import { GlossSheet } from './GlossSheet';

// The real riyad.db, through Node's SQLite, as the sheet's biography query reads it.
const mockDb = openContentDb(path.join(__dirname, '../../database/riyad.db'));
jest.mock('expo-sqlite', () => ({ ...jest.requireActual('expo-sqlite'), useSQLiteContext: () => mockDb }));
// eslint-disable-next-line @typescript-eslint/no-require-imports -- jest.mock's factory can't use an import
jest.mock('react-native-safe-area-context', () => require('react-native-safe-area-context/jest/mock').default);

let hadith: Hadith;
beforeAll(async () => {
  hadith = (await getHadith(mockDb, 1))!;
});

const meaning = (term: string) => hadith.meanings.find((m) => m.term === term)!;

test('nothing shows without a selection', async () => {
  await render(<GlossSheet selection={null} meanings={hadith.meanings} fontSize={24} onClose={() => {}} />);
  expect(screen.queryByText('إغلاق')).toBeNull();
});

test('a word shows its meaning, and only the meanings tapped', async () => {
  const hijra = meaning('الهجرة');
  await render(
    <GlossSheet
      selection={{ meanings: [hijra.seq], narrators: [] }}
      meanings={hadith.meanings}
      fontSize={24}
      onClose={() => {}}
    />,
  );
  expect(screen.getByText('الهجرة')).toBeTruthy();
  expect(screen.getByText(new RegExp(hijra.meaning.slice(0, 15)))).toBeTruthy();
  const other = meaning('النيات');
  expect(screen.queryByText(new RegExp(other.meaning.slice(0, 15)))).toBeNull();
});

test('a narrator shows the biography, with its page', async () => {
  const link = hadith.narratorLinks[0];
  const narrator = (await getNarrator(mockDb, link.narratorId))!;
  await render(
    <GlossSheet
      selection={{ meanings: [], narrators: [link.narratorId] }}
      meanings={hadith.meanings}
      fontSize={24}
      onClose={() => {}}
    />,
  );
  expect(await screen.findByText(narrator.name)).toBeTruthy();
  expect(screen.getByText(narrator.biography)).toBeTruthy();
  expect(screen.getByText(`تراجم الرواة، نزهة المتقين، صفحة ${narrator.page}`)).toBeTruthy();
});

test("a biography that is only the book's pointer shows the one it names", async () => {
  const pointer = (await mockDb.getFirstAsync<{ id: number; see: number }>(
    'SELECT id, see_id AS see FROM narrators WHERE see_id IS NOT NULL ORDER BY id LIMIT 1',
    [],
  ))!;
  const named = (await getNarrator(mockDb, pointer.see))!;
  await render(
    <GlossSheet
      selection={{ meanings: [], narrators: [pointer.id] }}
      meanings={hadith.meanings}
      fontSize={24}
      onClose={() => {}}
    />,
  );
  expect(await screen.findByText(named.name)).toBeTruthy();
});

test('a word in a narrator name shows both', async () => {
  const hafs = meaning('الحفص');
  const link = hadith.narratorLinks[0];
  const narrator = (await getNarrator(mockDb, link.narratorId))!;
  await render(
    <GlossSheet
      selection={{ meanings: [hafs.seq], narrators: [link.narratorId] }}
      meanings={hadith.meanings}
      fontSize={24}
      onClose={() => {}}
    />,
  );
  expect(screen.getByText('الحفص')).toBeTruthy();
  expect(await screen.findByText(narrator.name)).toBeTruthy();
});

test('the close button and a tap outside the sheet both close it', async () => {
  const onClose = jest.fn();
  await render(
    <GlossSheet
      selection={{ meanings: [meaning('الهجرة').seq], narrators: [] }}
      meanings={hadith.meanings}
      fontSize={24}
      onClose={onClose}
    />,
  );
  fireEvent.press(screen.getByText('إغلاق'));
  fireEvent.press(screen.getByTestId('sheet-backdrop', { includeHiddenElements: true }));
  expect(onClose).toHaveBeenCalledTimes(2);
});
