import { useMemo } from 'react';
import type { TextProps, TextStyle } from 'react-native';

import { Text } from '@/components/Text';
import { hadithText, type NarratorLink, type Piece, type Role, type TermLink } from '@/db/content';
import { findMatches } from '@/search/highlight';
import { fonts, MAX_SCALE, TEXT_LINE_HEIGHT, useColors, type Colors } from '@/theme';

import { textSpans } from './spans';
import { claimTap, releaseTap } from './tapGuard';

// What a tap on the text opens: the word meanings and the narrators whose ranges take in the word tapped.
export interface Selection {
  meanings: number[];
  narrators: number[];
}

// How each speaker's words look. The Prophet's words, ﷺ, stand out in colour and in weight, so they show without
// colour too. Nawawi's explanation of a word (gloss) has the colour of the other speech, with no style of its own: an
// underline cuts through the letters' tails and marks.
function roleStyle(role: Role, colors: Colors): TextStyle | null {
  switch (role) {
    case 'prophet':
      return { color: colors.prophet, fontFamily: fonts.textBold };
    case 'speech':
    case 'gloss':
      return { color: colors.speech };
    default:
      return null;
  }
}

// A hadith's text: its pieces joined, in reading order, each styled by its speaker. One Text with nested spans, so it
// wraps, justifies and selects as one paragraph. Its writing direction is set, not left to iOS: iOS lays out a
// justified paragraph's last line by the device's language, not the text's, so on an English iPhone it went left.
// A word with a meaning, and a narrator's name in the isnad, are on a tint, and a tap on one opens what explains it
// (tap-a-word and tap-a-narrator). That tap is the word's, not the pager's for full screen (src/reader/tapGuard.ts).
export function HadithText({
  pieces,
  fontSize,
  highlight,
  termLinks,
  narratorLinks,
  onSelect,
  ...props
}: {
  pieces: Piece[];
  fontSize: number;
  // A search query: where it is in the text is drawn on a highlight.
  highlight?: string;
  termLinks?: TermLink[];
  narratorLinks?: NarratorLink[];
  onSelect?: (selection: Selection) => void;
} & Pick<TextProps, 'accessibilityActions' | 'onAccessibilityAction'>) {
  const colors = useColors();
  // Worked out once for the text, links and query, not again at each render, such as a change of font size.
  const spans = useMemo(
    () =>
      textSpans(pieces, {
        highlights: highlight ? findMatches(hadithText(pieces), highlight) : [],
        termLinks: onSelect ? termLinks : [],
        narratorLinks: onSelect ? narratorLinks : [],
      }),
    [pieces, highlight, termLinks, narratorLinks, onSelect],
  );
  return (
    <Text
      {...props}
      maxFontSizeMultiplier={MAX_SCALE.reader}
      style={{
        color: colors.text,
        fontFamily: fonts.text,
        fontSize,
        lineHeight: fontSize * TEXT_LINE_HEIGHT,
        textAlign: 'justify',
        writingDirection: 'rtl',
      }}>
      {spans.map((span, i) => {
        const tappable = onSelect && (span.meanings.length > 0 || span.narrators.length > 0);
        const background = span.matched ? colors.highlight : tappable ? colors.tappable : undefined;
        return (
          // Each span has the limit too: a span's own limit, the app's Text's 1.5 by default, overrides its paragraph's.
          <Text
            key={i}
            style={[roleStyle(span.role, colors), background !== undefined && { backgroundColor: background }]}
            maxFontSizeMultiplier={MAX_SCALE.reader}
            {...(tappable && {
              onPressIn: () => claimTap(),
              onPressOut: () => releaseTap(),
              onPress: () => onSelect({ meanings: span.meanings, narrators: span.narrators }),
              accessibilityRole: 'link' as const,
              accessibilityHint: span.narrators.length > 0 ? 'يفتح ترجمة الراوي' : 'يفتح معنى الكلمة',
            })}>
            {span.text}
          </Text>
        );
      })}
    </Text>
  );
}
