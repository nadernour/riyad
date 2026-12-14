import { useSyncExternalStore } from 'react';

import type { Palette } from '@/theme';

import type { SearchOrder } from './content';
import { getSetting, setSetting, type UserDb } from './user';
import { createUserDbStore } from './userDbStore';

// The reader's settings, kept in user.db's settings table, as every screen sees them: the reader, the settings
// screen and the theme and palette change together. The order of search results is kept with them, as the search screen last had it.
export type Theme = 'system' | 'light' | 'dark';

export interface Settings {
  fontSize: number;
  theme: Theme;
  palette: Palette;
  searchOrder: SearchOrder;
}

// v1's default and range, in v1's steps of 2.
export const FONT_SIZE = { min: 14, max: 30, step: 2, default: 24 } as const;

// Search shows the closest matches first unless asked for the book's order (v1 had only the book's).
const DEFAULTS: Settings = { fontSize: FONT_SIZE.default, theme: 'system', palette: 'green', searchOrder: 'relevance' };

// A saved value the app no longer knows, or none, reads as the default.
export function parseFontSize(value: string | null): number {
  const size = Number(value);
  if (!value || !Number.isFinite(size)) return FONT_SIZE.default;
  const stepped = FONT_SIZE.min + Math.round((size - FONT_SIZE.min) / FONT_SIZE.step) * FONT_SIZE.step;
  return Math.min(FONT_SIZE.max, Math.max(FONT_SIZE.min, stepped));
}

export function parseTheme(value: string | null): Theme {
  return value === 'light' || value === 'dark' || value === 'system' ? value : DEFAULTS.theme;
}

// Every palette, as the type has them, so a new one can't be missed here.
const PALETTE_NAMES: Record<Palette, true> = { green: true, gold: true, manuscript: true };

export function parsePalette(value: string | null): Palette {
  return value && Object.prototype.hasOwnProperty.call(PALETTE_NAMES, value) ? (value as Palette) : DEFAULTS.palette;
}

export function parseSearchOrder(value: string | null): SearchOrder {
  return value === 'book' || value === 'relevance' ? value : DEFAULTS.searchOrder;
}

function readSettings(db: UserDb): Settings {
  return {
    fontSize: parseFontSize(getSetting(db, 'fontSize')),
    theme: parseTheme(getSetting(db, 'theme')),
    palette: parsePalette(getSetting(db, 'palette')),
    searchOrder: parseSearchOrder(getSetting(db, 'searchOrder')),
  };
}

// If user.db can't be read, the app reads with the defaults. A change shows at once, even if user.db can't be
// written: then it lasts until the app is closed.
const store = createUserDbStore(readSettings, DEFAULTS);

function change(key: keyof Settings, value: string, next: Settings) {
  store.show(next, (db) => setSetting(db, key, value));
}

export function useSettings(): Settings {
  return useSyncExternalStore(store.subscribe, store.get);
}

// One setting alone, so that a view re-renders only when that one changes: every view reads the theme.
export function useTheme(): Theme {
  return useSyncExternalStore(store.subscribe, () => store.get().theme);
}

export function usePalette(): Palette {
  return useSyncExternalStore(store.subscribe, () => store.get().palette);
}

export function useFontSize(): number {
  return useSyncExternalStore(store.subscribe, () => store.get().fontSize);
}

export function useSearchOrder(): SearchOrder {
  return useSyncExternalStore(store.subscribe, () => store.get().searchOrder);
}

export function setFontSize(size: number) {
  const fontSize = parseFontSize(String(size));
  change('fontSize', String(fontSize), { ...store.get(), fontSize });
}

export function setTheme(theme: Theme) {
  change('theme', theme, { ...store.get(), theme });
}

export function setPalette(palette: Palette) {
  change('palette', palette, { ...store.get(), palette });
}

export function setSearchOrder(searchOrder: SearchOrder) {
  change('searchOrder', searchOrder, { ...store.get(), searchOrder });
}
