package com.nad.riyadalsalheen.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.IntroPart
import com.nad.riyadalsalheen.model.IntroPiece
import com.nad.riyadalsalheen.model.introParts
import com.nad.riyadalsalheen.model.MatnPiece
import com.nad.riyadalsalheen.model.Page
import com.nad.riyadalsalheen.model.Role

/** The page's title, after the hadith's number in the accent colour. */
@Composable
fun headingText(page: Page): AnnotatedString {
    val number = SpanStyle(color = MaterialTheme.colorScheme.primary)
    return buildAnnotatedString {
        if (page is HadithPage) withStyle(number) { append("${page.hadith.id.arabic()} ") }
        append(page.title)
    }
}

/** The hadith text: the Prophet's words set apart, and Nawawi's own notes in it softer. */
@Composable
fun matnText(pieces: List<MatnPiece>): AnnotatedString {
    val prophet = SpanStyle(color = MaterialTheme.colorScheme.primary)
    val gloss = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)
    return buildAnnotatedString {
        pieces.forEachIndexed { i, piece ->
            val text = when (i) {
                0 -> piece.text.trimStart()
                pieces.lastIndex -> piece.text.trimEnd()
                else -> piece.text
            }
            when (piece.role) {
                Role.NARRATION -> append(text)
                Role.PROPHET -> withStyle(prophet) { append(text) }
                Role.GLOSS -> withStyle(gloss) { append(text) }
            }
        }
    }
}

/** A section's words: its lines, each with an opening in bold if it has one, or a dot before it. */
class SectionLine(val bold: String, val text: String, val hasDot: Boolean = false)

fun meaningLines(page: HadithPage) = page.meanings.map { SectionLine(it.term, ": ${it.meaning}") }

/** The benefits, then those shared with other hadith, under their own heading if the hadith has both. */
fun benefitLines(page: HadithPage, sharedHeading: String) = buildList {
    val several = page.benefits.size + page.sharedBenefits.size > 1
    page.benefits.forEach { add(SectionLine("", it, hasDot = several)) }
    if (page.benefits.isNotEmpty() && page.sharedBenefits.isNotEmpty()) add(SectionLine(sharedHeading, ""))
    page.sharedBenefits.forEach { add(SectionLine("", it, hasDot = several)) }
}

fun narratorLines(page: HadithPage) = page.narrators.map { SectionLine(it.name, " ${it.biography}") }

/** A chapter's introduction: Nawawi's words, and each verse with its surah and ayahs. */
@Composable
fun introText(pieces: List<IntroPiece>): AnnotatedString {
    val verse = SpanStyle(color = MaterialTheme.colorScheme.primary)
    val reference = SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant)
    return buildAnnotatedString {
        introParts(pieces).forEach { (part, text) ->
            when (part) {
                IntroPart.WORDS -> append(text)
                IntroPart.VERSE -> withStyle(verse) { append(text) }
                IntroPart.REFERENCE -> withStyle(reference) { append(text) }
            }
        }
    }
}
