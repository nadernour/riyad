package com.nad.riyadalsalheen.data

// Search compares simplified text: the build simplifies each hadith into search_text, and the
// query must be simplified exactly the same way (book_data/docs/database.md; cases in book_data/docs/simplify.json).

/** Tashkeel and tatweel: removed. */
private val MARKS: Set<Char> = (('\u0610'..'\u061A') + ('\u064B'..'\u065F') + '\u0670' + ('\u06D6'..'\u06ED') + '\u0640').toSet()

/**
 * What each character becomes. A letter from ء to ي not listed here stays as it is; anything else
 * becomes a space, and spaces in a row become one.
 */
private val RULES: Map<Char, String> = MARKS.associateWith { "" } + mapOf(
    'ﷺ' to " صلي الله عليه وسلم ",   // its words, already simplified (ى as ي)
    'أ' to "ا", 'إ' to "ا", 'آ' to "ا", 'ٱ' to "ا",
    'ى' to "ي",
    'ة' to "ه",
)

fun isMark(c: Char) = c in MARKS

fun simplify(text: String): String = simplifyMapped(text).first

/**
 * [simplify]'s result, with the place in [text] each of its characters comes from: so a
 * simplified query found in it can be marked in the text as written.
 */
fun simplifyMapped(text: String): Pair<String, IntArray> {
    val out = StringBuilder()
    var from = IntArray(text.length)
    fun put(c: Char, i: Int) {
        if (c == ' ' && (out.isEmpty() || out.last() == ' ')) return
        if (out.length == from.size) from = from.copyOf(from.size * 2 + 20) // ﷺ grows the text
        from[out.length] = i
        out.append(c)
    }
    text.forEachIndexed { i, c ->
        val becomes = RULES[c]
        when {
            becomes != null -> becomes.forEach { put(it, i) }
            c in '\u0621'..'\u064A' -> put(c, i)
            else -> put(' ', i)
        }
    }
    if (out.endsWith(' ')) out.setLength(out.length - 1)
    return out.toString() to from.copyOf(out.length)
}
