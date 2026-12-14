import { router, type Href } from 'expo-router';
import { useState, type ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  View,
  type AccessibilityActionEvent,
  type StyleProp,
  type ViewStyle,
} from 'react-native';
import { ScrollView } from 'react-native-gesture-handler';
import Animated, {
  scrollTo,
  useAnimatedReaction,
  useAnimatedRef,
  useAnimatedStyle,
  useScrollOffset,
  type SharedValue,
} from 'react-native-reanimated';

import { ErrorView } from '@/components/ErrorView';
import { Text } from '@/components/Text';
import { useHadith } from '@/db/hooks';
import { fonts, MAX_SCALE, TEXT_LINE_HEIGHT, useColors } from '@/theme';

import { GlossSheet } from './GlossSheet';
import { HadithText, type Selection } from './HadithText';
import { openHadith } from './openHadith';
import { claimTap, releaseTap } from './tapGuard';

type Props = {
  id: number;
  // How many hadith there are, for «الحديث رقم 181 من 1898».
  total: number;
  fontSize: number;
  // Room left at the top for the header, which lies over the page, and at the bottom for the phone's own bars.
  insetTop: number;
  insetBottom: number;
  // The room above the text, which shrinks as the header hides for full screen, so the text rises into its place.
  textTop: SharedValue<number>;
  // Turns to the next (1) or previous (-1) hadith, for a screen reader, which takes the swipes for itself.
  onTurn?: (step: 1 | -1) => void;
  // A search query, opened from search: where it is in the text is highlighted.
  highlight?: string;
};

// One hadith, as v1 shows it: its chapter and number, its short title, its text, then the commentary from Nuzhat
// al-Muttaqin: where it sends the reader to the hadith's earlier place, the word meanings and the benefits. A tap on a
// word with a meaning, or a narrator's name, opens it in a sheet (src/reader/GlossSheet.tsx).
export function HadithPage({ id, total, fontSize, insetTop, insetBottom, textTop, onTurn, highlight }: Props) {
  const colors = useColors();
  const state = useHadith(id);
  const [selection, setSelection] = useState<Selection | null>(null);
  const scroll = useAnimatedRef<ScrollView>();
  const offset = useScrollOffset(scroll);
  const space = useAnimatedStyle(() => ({ height: textTop.get() }));
  // A page scrolled past its top already fills the room the header leaves: it is scrolled along with the room's
  // change, so its text stays where it is. Nearer the top, the text moves with the room, as far as the top allows.
  useAnimatedReaction(
    () => textTop.get(),
    (now, before) => {
      if (before === null || now === before) return;
      const y = offset.get();
      if (y > 0) scrollTo(scroll, 0, Math.max(0, y + now - before), false);
    },
  );

  if (state.status === 'loading') {
    return <ActivityIndicator style={[styles.fill, { paddingTop: insetTop }]} color={colors.accent} />;
  }
  if (state.status === 'error') {
    return <ErrorView error={state.error} onRetry={state.retry} style={{ paddingTop: insetTop }} />;
  }
  if (!state.value) {
    return (
      <Text
        maxFontSizeMultiplier={MAX_SCALE.reader}
        style={[styles.meta, { color: colors.text, paddingTop: insetTop + 20, padding: 20 }]}>
        لم يوجد الحديث رقم {id}
      </Text>
    );
  }

  const hadith = state.value;
  // VoiceOver offers these in its rotor, TalkBack in its actions menu, on the title and the text.
  const turn = onTurn && {
    accessibilityActions: [
      { name: 'next', label: 'الحديث التالي' },
      { name: 'previous', label: 'الحديث السابق' },
    ],
    onAccessibilityAction: (event: AccessibilityActionEvent) => {
      if (event.nativeEvent.actionName === 'next') onTurn(1);
      else if (event.nativeEvent.actionName === 'previous') onTurn(-1);
    },
  };
  const bodySize = fontSize * 0.8;
  const body = { fontFamily: fonts.text, fontSize: bodySize, lineHeight: bodySize * TEXT_LINE_HEIGHT };

  return (
    <AnimatedScrollView
      ref={scroll}
      style={{ backgroundColor: colors.background }}
      contentContainerStyle={[styles.content, { paddingBottom: insetBottom + 32 }]}>
      {/* With the content's gap under it, 12 more than the room. */}
      <Animated.View style={space} />
      {/* The chapter opens Books & chapters, which shows it among the book's chapters, and the number opens search,
          where a number typed opens that hadith. A press here is not the pager's tap for full screen. */}
      <View style={styles.headingRow}>
        <PageLink href="/books" hint="يفتح الكتب والأبواب" style={styles.chapter}>
          <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.meta, { color: colors.accent }]}>
            {hadith.chapter}
          </Text>
        </PageLink>
        <PageLink href="/search" hint="يفتح البحث، للانتقال إلى حديث برقمه">
          <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.meta, { color: colors.muted }]}>
            الحديث رقم {hadith.id} من {total}
          </Text>
        </PageLink>
      </View>
      <Text
        maxFontSizeMultiplier={MAX_SCALE.reader}
        style={[styles.title, { color: colors.text }]}
        accessibilityRole="header"
        {...turn}>
        {hadith.title}
      </Text>

      <View style={[styles.rule, { backgroundColor: colors.border }]} />

      <HadithText
        pieces={hadith.pieces}
        fontSize={fontSize}
        highlight={highlight}
        termLinks={hadith.termLinks}
        narratorLinks={hadith.narratorLinks}
        onSelect={setSelection}
        {...turn}
      />

      {/* «تقدم شرح الحديث في باب …»: the commentary of many such hadith is only this sentence. Each hadith it names opens
          in the reader. */}
      {hadith.crossRef && (
        <View style={styles.section}>
          <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[body, { color: colors.text }]}>
            {hadith.crossRef.text}
          </Text>
          <View style={styles.targets}>
            {hadith.crossRef.targets.map((target) => (
              <PageLink key={target} onPress={() => openHadith(target)} hint="يفتح الحديث في القراءة">
                <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.meta, { color: colors.accent }]}>
                  الحديث رقم {target}
                </Text>
              </PageLink>
            ))}
          </View>
        </View>
      )}

      {hadith.meanings.length > 0 && (
        <View style={styles.section}>
          <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.sectionTitle, { color: colors.accent }]}>
            لغة الحديث
          </Text>
          {hadith.meanings.map((meaning, i) => (
            <Text maxFontSizeMultiplier={MAX_SCALE.reader} key={i} style={[body, { color: colors.text }]}>
              <Text style={{ fontFamily: fonts.textBold }} maxFontSizeMultiplier={MAX_SCALE.reader}>
                {meaning.term}
              </Text>
              : {meaning.meaning}
            </Text>
          ))}
        </View>
      )}

      {hadith.benefits.length > 0 && (
        <View style={styles.section}>
          <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.sectionTitle, { color: colors.accent }]}>
            أفاد الحديث
          </Text>
          {hadith.benefits.map((benefit, i) => (
            <Text maxFontSizeMultiplier={MAX_SCALE.reader} key={i} style={[body, { color: colors.text }]}>
              • {benefit}
            </Text>
          ))}
        </View>
      )}

      {/* The page of the printed book, so a reader can check the text against it. It is v2's own addition: v1 doesn't
          show it. */}
      <Text maxFontSizeMultiplier={MAX_SCALE.reader} style={[styles.meta, styles.page, { color: colors.muted }]}>
        نزهة المتقين، صفحة {hadith.page}
      </Text>

      <GlossSheet
        selection={selection}
        meanings={hadith.meanings}
        fontSize={fontSize}
        onClose={() => setSelection(null)}
      />
    </AnimatedScrollView>
  );
}

const AnimatedScrollView = Animated.createAnimatedComponent(ScrollView);

// A link on the page, to another screen. Its press is not the pager's tap for full screen (src/reader/tapGuard.ts).
function PageLink({
  href,
  onPress,
  hint,
  style,
  children,
}: {
  hint: string;
  style?: StyleProp<ViewStyle>;
  children: ReactNode;
} & ({ href: Href; onPress?: never } | { href?: never; onPress: () => void })) {
  return (
    <Pressable
      onPressIn={() => claimTap()}
      onPressOut={() => releaseTap()}
      onPress={() => (onPress ? onPress() : router.navigate(href!))}
      style={style}
      accessibilityRole="link"
      accessibilityHint={hint}>
      {children}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  fill: { flex: 1 },
  content: { paddingHorizontal: 20, gap: 12 },
  // With large text the number goes under the chapter, rather than squeezing it to a word a line.
  headingRow: { flexDirection: 'row', flexWrap: 'wrap', columnGap: 12, alignItems: 'flex-start' },
  chapter: { flexGrow: 1, flexShrink: 1, flexBasis: '60%' },
  meta: { fontFamily: fonts.ui, fontSize: 14, textAlign: 'left' },
  title: { fontFamily: fonts.uiBold, fontSize: 20, textAlign: 'left' },
  rule: { height: StyleSheet.hairlineWidth, marginVertical: 4 },
  section: { gap: 6, marginTop: 12 },
  sectionTitle: { fontFamily: fonts.uiBold, fontSize: 16, textAlign: 'left' },
  page: { marginTop: 20, textAlign: 'center' },
  targets: { flexDirection: 'row', flexWrap: 'wrap', columnGap: 16 },
});
