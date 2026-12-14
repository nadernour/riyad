import { ActivityIndicator, Modal, Pressable, ScrollView, StyleSheet, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { ErrorView } from '@/components/ErrorView';
import { Text } from '@/components/Text';
import { getNarrator, type Meaning } from '@/db/content';
import { useQuery } from '@/db/hooks';
import { fonts, MAX_SCALE, TEXT_LINE_HEIGHT, useColors } from '@/theme';

import type { Selection } from './HadithText';

type Props = {
  // What the tap opened; nothing shows without one.
  selection: Selection | null;
  // The hadith's meanings, which the selection names by seq.
  meanings: Meaning[];
  fontSize: number;
  onClose: () => void;
};

// What a tap on a word of the hadith opens, from the foot of the screen: the word's meaning from Nuzhat al-Muttaqin
// (tap-a-word), or the narrator's biography from its end (tap-a-narrator), or both where the ranges overlap. A tap
// outside it, the close button, or Android's back closes it.
export function GlossSheet({ selection, meanings, fontSize, onClose }: Props) {
  const colors = useColors();
  const insets = useSafeAreaInsets();
  const bodySize = fontSize * 0.8;
  const body = { fontFamily: fonts.text, fontSize: bodySize, lineHeight: bodySize * TEXT_LINE_HEIGHT };
  const shown = selection ? meanings.filter((meaning) => selection.meanings.includes(meaning.seq)) : [];

  return (
    <Modal visible={selection !== null} transparent animationType="fade" onRequestClose={onClose}>
      <View style={styles.fill}>
        {/* For a tap outside the sheet. A screen reader keeps to the sheet (accessibilityViewIsModal), and closes it with
            its button. */}
        <Pressable style={[StyleSheet.absoluteFill, styles.backdrop]} onPress={onClose} testID="sheet-backdrop" />
        <View
          style={[styles.sheet, { backgroundColor: colors.background, paddingBottom: insets.bottom + 16 }]}
          accessibilityViewIsModal>
          <View style={styles.bar}>
            <Pressable onPress={onClose} hitSlop={8} accessibilityRole="button">
              <Text style={[styles.close, { color: colors.accent }]}>إغلاق</Text>
            </Pressable>
          </View>
          <ScrollView contentContainerStyle={styles.content}>
            {shown.map((meaning) => (
              <Text maxFontSizeMultiplier={MAX_SCALE.reader} key={meaning.seq} style={[body, { color: colors.text }]}>
                <Text style={{ fontFamily: fonts.textBold }} maxFontSizeMultiplier={MAX_SCALE.reader}>
                  {meaning.term}
                </Text>
                : {meaning.meaning}
              </Text>
            ))}
            {selection?.narrators.map((id) => (
              <Biography key={id} id={id} bodyStyle={body} />
            ))}
          </ScrollView>
        </View>
      </View>
    </Modal>
  );
}

function Biography({ id, bodyStyle }: { id: number; bodyStyle: object }) {
  const colors = useColors();
  const narrator = useQuery(`narrator:${id}`, (db) => getNarrator(db, id));
  if (narrator.status === 'loading') return <ActivityIndicator color={colors.accent} />;
  if (narrator.status === 'error') return <ErrorView error={narrator.error} onRetry={narrator.retry} />;
  if (!narrator.value) return null;
  const { name, biography, page } = narrator.value;
  return (
    <View style={styles.biography}>
      <Text
        maxFontSizeMultiplier={MAX_SCALE.reader}
        style={[bodyStyle, { fontFamily: fonts.textBold, color: colors.accent }]}
        accessibilityRole="header">
        {name}
      </Text>
      <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[bodyStyle, { color: colors.text }]}>
        {biography}
      </Text>
      <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.page, { color: colors.muted }]}>
        تراجم الرواة، نزهة المتقين، صفحة {page}
      </Text>
    </View>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1, justifyContent: 'flex-end' },
  backdrop: { backgroundColor: 'rgba(0, 0, 0, 0.4)' },
  sheet: { maxHeight: '70%', borderTopLeftRadius: 16, borderTopRightRadius: 16, paddingTop: 8 },
  bar: { flexDirection: 'row', justifyContent: 'flex-end', paddingHorizontal: 20, paddingVertical: 8 },
  close: { fontFamily: fonts.uiSemiBold, fontSize: 15 },
  content: { paddingHorizontal: 20, gap: 8 },
  biography: { gap: 4 },
  page: { fontFamily: fonts.ui, fontSize: 13, textAlign: 'left' },
});
