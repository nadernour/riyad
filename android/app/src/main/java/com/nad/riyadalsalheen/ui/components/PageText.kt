package com.nad.riyadalsalheen.ui.components

import android.content.res.Resources
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.IntroPart
import com.nad.riyadalsalheen.model.IntroPiece
import com.nad.riyadalsalheen.model.introParts
import com.nad.riyadalsalheen.model.MatnPiece
import com.nad.riyadalsalheen.model.Role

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

/** The commentary of Nuzhat al-Muttaqin: word meanings, benefits, and a cross-reference. */
fun commentaryText(page: HadithPage, resources: Resources): AnnotatedString {
    val bold = SpanStyle(fontWeight = FontWeight.Bold)
    return buildAnnotatedString {
        fun heading(id: Int) {
            if (length > 0) append("\n\n")
            withStyle(bold) { append(resources.getString(id)) }
        }
        fun bullets(items: List<String>) = items.forEach { append("\n■ "); append(it) }

        if (page.meanings.isNotEmpty()) {
            heading(R.string.hadith_word_meanings_heading)
            page.meanings.forEach {
                append("\n")
                withStyle(bold) { append(it.term) }
                append(" : ")
                append(it.meaning)
            }
        }
        if (page.benefits.isNotEmpty()) {
            heading(
                if (page.benefitsShared) R.string.hadith_benefits_with_other_hadiths_heading
                else R.string.hadith_benefits_heading
            )
            bullets(page.benefits)
        }
        if (page.sharedBenefits.isNotEmpty()) {
            heading(R.string.hadith_shared_benefits_heading)
            bullets(page.sharedBenefits)
        }
        page.crossRef?.let {
            if (length > 0) append("\n\n")
            append(it)
        }
    }
}

/** The narrators' biographies, in the order they appear in the hadith. */
fun narratorsText(page: HadithPage, resources: Resources): AnnotatedString = buildAnnotatedString {
    val heading = resources.getString(
        if (page.narrators.size == 1) R.string.hadith_narrator_biography_heading
        else R.string.hadith_narrators_biographies_heading
    )
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(heading) }
    page.narrators.forEach {
        append("\n")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(it.name) }
        append(" ")
        append(it.biography)
    }
}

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
