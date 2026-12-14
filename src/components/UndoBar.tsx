import { useIsFocused } from 'expo-router';
import { useEffect, useState } from 'react';
import { AccessibilityInfo, Pressable, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { Text } from '@/components/Text';
import type { Bookmark } from '@/db/user';
import { fonts, useColors } from '@/theme';

// How long «تراجع» is offered after a bookmark is removed.
export const UNDO_MS = 6000;

// The bookmark last removed, while it can be put back: until the time is up, the next removal, or the screen closes.
// With a screen reader on, the time doesn't run out: it may take longer to reach the button. Removing one says so to
// a screen reader.
export function useRemovedBookmark(): [Bookmark | null, (bookmark: Bookmark | null) => void] {
  const [removed, setRemoved] = useState<Bookmark | null>(null);
  const focused = useIsFocused();
  if (!focused && removed) setRemoved(null);
  useEffect(() => {
    if (!removed) return;
    AccessibilityInfo.announceForAccessibility(`أزيل الحديث رقم ${removed.hadithId} من المفضلة`);
    let timer: ReturnType<typeof setTimeout> | undefined;
    let current = true;
    AccessibilityInfo.isScreenReaderEnabled().then((on) => {
      if (current && !on) timer = setTimeout(() => setRemoved(null), UNDO_MS);
    });
    return () => {
      current = false;
      clearTimeout(timer);
    };
  }, [removed]);
  return [removed, setRemoved];
}

// At the foot of the screen, over what is there: says which hadith was removed, with «تراجع» to put it back.
export function UndoBar({ hadithId, onUndo }: { hadithId: number; onUndo: () => void }) {
  const colors = useColors();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.undoBar, { backgroundColor: colors.text, marginBottom: insets.bottom + 12 }]}>
      <Text style={[styles.undoText, { color: colors.background }]}>أزيل الحديث رقم {hadithId} من المفضلة</Text>
      <Pressable onPress={onUndo} hitSlop={8} accessibilityRole="button" accessibilityLabel="تراجع عن الإزالة">
        <Text style={[styles.undoButton, { color: colors.background }]}>تراجع</Text>
      </Pressable>
    </View>
  );
}

// Room a list leaves under its last row while the bar shows, so the bar doesn't cover that row.
export const UNDO_BAR_ROOM = 96;

const styles = StyleSheet.create({
  undoBar: {
    position: 'absolute',
    bottom: 0,
    left: 16,
    right: 16,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 16,
    paddingVertical: 12,
    paddingHorizontal: 16,
    borderRadius: 12,
  },
  undoText: { flex: 1, fontFamily: fonts.ui, fontSize: 15, textAlign: 'left' },
  undoButton: { fontFamily: fonts.uiBold, fontSize: 15 },
});
