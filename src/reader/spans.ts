import type { NarratorLink, Piece, Role, TermLink } from '@/db/content';
import type { Range } from '@/search/highlight';

// A run of the hadith's text that looks and acts the same throughout: one speaker, in a search match or not, and the
// word meanings and narrators a tap on it opens.
export interface Span {
  text: string;
  role: Role;
  matched: boolean;
  // The meanings' seq, and the narrators' ids, whose ranges take in this span.
  meanings: number[];
  narrators: number[];
}

// The text cut at every edge of its pieces and of the ranges, so each span is wholly inside or outside each range:
// ranges can overlap (h. 21's «عطفيه» is in two terms), and cross from one piece into the next. Neighbours that look
// and act the same are joined again, so a plain stretch of a piece stays one span.
export function textSpans(
  pieces: Piece[],
  {
    highlights = [],
    termLinks = [],
    narratorLinks = [],
  }: { highlights?: Range[]; termLinks?: TermLink[]; narratorLinks?: NarratorLink[] },
): Span[] {
  const ranges: Range[] = [...highlights, ...termLinks, ...narratorLinks];
  const cuts = new Set<number>();
  for (const range of ranges) cuts.add(range.start).add(range.end);

  const covers = (range: Range, start: number, end: number) => range.start <= start && range.end >= end;
  const spans: Span[] = [];
  let offset = 0;
  for (const piece of pieces) {
    const pieceEnd = offset + piece.text.length;
    const edges = [offset, ...[...cuts].filter((cut) => cut > offset && cut < pieceEnd).sort((a, b) => a - b), pieceEnd];
    for (let i = 0; i + 1 < edges.length; i++) {
      const [start, end] = [edges[i], edges[i + 1]];
      if (start === end) continue;
      const span: Span = {
        text: piece.text.slice(start - offset, end - offset),
        role: piece.role,
        matched: highlights.some((range) => covers(range, start, end)),
        meanings: unique(termLinks.filter((link) => covers(link, start, end)).map((link) => link.seq)),
        narrators: unique(narratorLinks.filter((link) => covers(link, start, end)).map((link) => link.narratorId)),
      };
      const last = spans[spans.length - 1];
      if (i > 0 && last && sameKind(last, span)) last.text += span.text;
      else spans.push(span);
    }
    offset = pieceEnd;
  }
  return spans;
}

function unique(values: number[]): number[] {
  return [...new Set(values)].sort((a, b) => a - b);
}

function sameKind(a: Span, b: Span): boolean {
  return (
    a.role === b.role &&
    a.matched === b.matched &&
    a.meanings.join() === b.meanings.join() &&
    a.narrators.join() === b.narrators.join()
  );
}
