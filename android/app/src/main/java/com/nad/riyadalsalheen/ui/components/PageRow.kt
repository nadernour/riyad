package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.data.isMark
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.data.simplifyMapped
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.theme.NotoNaskhFontFamily

/** The longest comfortable line, for tablets. */
val MAX_TEXT_WIDTH = 680.dp

/**
 * A page in a list: the hadith's number (an introduction has none) and title on one line, then
 * three lines of its text, from near [query] and with it marked, if given. [end]: a button after them.
 */
@Composable
fun PageRow(
    number: Int?,
    title: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    query: String = "",
    end: @Composable () -> Unit = {}
) = Column(modifier.widthIn(max = MAX_TEXT_WIDTH)) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp)
        ) {
            Text(
                text = buildAnnotatedString {
                    if (number != null) withStyle(SpanStyle(color = colors.primary)) { append("${number.arabic()} ") }
                    append(title)
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                lineHeight = 26.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = remember(text, query, colors) {
                    snippet(text, query, SpanStyle(color = colors.onPrimary, background = colors.primary))
                },
                fontFamily = NotoNaskhFontFamily,
                fontSize = 18.sp,
                lineHeight = 33.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        end()
    }
    HorizontalDivider()
}

/** Enough letters and marks before the match to show its context and keep it in the three lines. */
private const val BEFORE_MATCH = 70

/** More than three lines hold, even on a tablet. */
private const val SNIPPET_LENGTH = 900

/**
 * [text] from its start, or from a little before [query] with it in [mark]: found through
 * [simplify]. If the query's words are apart, from before the first, with those in view marked.
 */
private fun snippet(text: String, query: String, mark: SpanStyle): AnnotatedString {
    val needle = simplify(query)
    val (simplified, from) = simplifyMapped(text)
    val words = if (needle in simplified) listOf(needle) else needle.split(' ')
    val at = words.map { simplified.indexOf(it) }.filter { it != -1 }.minOrNull()
    if (needle.isEmpty() || at == null) return AnnotatedString(text.take(SNIPPET_LENGTH))

    val matchStart = from[at]
    // from a word's start, never past the match
    val start = if (matchStart <= BEFORE_MATCH) 0
    else (text.indexOf(' ', matchStart - BEFORE_MATCH) + 1).coerceIn(1, matchStart)
    val view = (if (start > 0) "…" else "") + text.drop(start).take(SNIPPET_LENGTH)
    val (simplifiedView, fromView) = simplifyMapped(view)
    return buildAnnotatedString {
        append(view)
        for (word in words) {
            val found = simplifiedView.indexOf(word)
            if (found == -1) continue
            var end = fromView[found + word.length - 1] + 1
            while (end < view.length && isMark(view[end])) end++
            addStyle(mark, fromView[found], end)
        }
    }
}

/** A quiet line above a list, or in its place; a screen reader says it when it changes. */
@Composable
fun ListNote(text: String) = Text(
    text = text,
    modifier = Modifier
        .widthIn(max = MAX_TEXT_WIDTH)
        .fillMaxWidth()
        .padding(vertical = 8.dp)
        .semantics { liveRegion = LiveRegionMode.Polite },
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)
