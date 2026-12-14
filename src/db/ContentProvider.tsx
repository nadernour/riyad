import { Asset } from 'expo-asset';
import * as SplashScreen from 'expo-splash-screen';
import { defaultDatabaseDirectory, deleteDatabaseAsync, SQLiteProvider, type SQLiteDatabase } from 'expo-sqlite';
import { useState, type ReactNode } from 'react';
import { Platform } from 'react-native';

import { checkCopy, checkSchema, ensureSearchIndex } from './content';
import { getSetting, setSetting } from './user';
import { userDb } from './userDb';

const DATABASE = require('../../database/riyad.db');

// SQLiteProvider copies the bundled database to the phone only if no file of that name is there yet. Naming the copy
// after the bundled file's hash makes a new riyad.db, in a new version of the app, a new file that is copied afresh.
const hash = Asset.fromModule(DATABASE).hash;
const NAME = hash ? `riyad-${hash.slice(0, 12)}.db` : 'riyad.db';

// The name of the copy that last opened, in user.db: an older one is deleted, and a new one is checked.
const PREVIOUS_KEY = 'contentDatabase';

// v1's own copy of its database (v1/app/.../data/DatabaseHelper.kt), about 15 MB, which v2 doesn't read: v1 users'
// data isn't carried over. It is in Android's databases/ folder, beside files/, which holds expo-sqlite's SQLite/.
const V1_DATABASE = 'riyad_salheen.db';
const V1_DIRECTORY = defaultDatabaseDirectory.replace(/\/files\/SQLite$/, '/databases');

// A copy that fails its check: cut short as it was made (no room left, or the app closed on its first launch).
class BadCopyError extends Error {}

// user.db is the user's, apart from the book: when it can't be read or written, the book opens all the same, as the
// rest of the app reads on without it (src/db/bookmarks.ts, src/db/settings.ts).
function previousCopy(): string | null | undefined {
  try {
    return getSetting(userDb(), PREVIOUS_KEY);
  } catch {
    return undefined;
  }
}

async function init(db: SQLiteDatabase) {
  const previous = previousCopy();
  // A copy is checked the first time it opens, the only time it can be bad: it is made only when there is none, and
  // marked as opened only once this check has passed. Unknown, as when user.db can't be read, counts as the first.
  if (previous !== NAME && !(await checkCopy(db))) {
    // SQLiteProvider doesn't close a database whose onInit fails, and the copy made again would be read through this
    // connection, with what it has already read of the bad one.
    await db.closeAsync().catch(() => {});
    throw new BadCopyError(`${NAME} is damaged`);
  }
  await checkSchema(db);
  await ensureSearchIndex(db);
  try {
    setSetting(userDb(), PREVIOUS_KEY, NAME);
  } catch {
    // Checked again next time.
  }
  if (previous && previous !== NAME) await deleteDatabaseAsync(previous).catch(() => {});
  if (Platform.OS === 'android') await deleteDatabaseAsync(V1_DATABASE, V1_DIRECTORY).catch(() => {});
}

export function ContentProvider({ children }: { children: ReactNode }) {
  // A bad copy would be kept, as a file of that name is there: it is made again once, over the bad one.
  const [recopy, setRecopy] = useState(false);
  return (
    <SQLiteProvider
      key={recopy ? 'recopy' : 'copy'}
      databaseName={NAME}
      // Without a hash there's no telling whether the copy on the phone is current, so it is replaced each launch.
      assetSource={{ assetId: DATABASE, forceOverwrite: !hash || recopy }}
      onInit={init}
      onError={(error) => {
        if (error instanceof BadCopyError && !recopy) {
          setRecopy(true);
          return;
        }
        // The children, which hide the splash screen, never render: hide it here, so the error can show.
        SplashScreen.hideAsync();
        throw error;
      }}>
      {children}
    </SQLiteProvider>
  );
}
