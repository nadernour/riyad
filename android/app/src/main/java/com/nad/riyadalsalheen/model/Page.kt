package com.nad.riyadalsalheen.model

/**
 * The book is read as pages, in the order of the database's `pages` view: each chapter's
 * introduction, if it has one, then its hadith. A page is saved (bookmarks, the last page read)
 * by its key: a hadith's number ("87"), or "c" and the chapter's number for an introduction ("c9").
 */
object PageKey {
    fun hadith(id: Int) = id.toString()
    fun intro(chapterId: Int) = "c$chapterId"
}

/** One entry of the reading order: an introduction when [hadithId] is null. */
data class PageRef(val chapterId: Int, val hadithId: Int?) {
    val key get() = hadithId?.let(PageKey::hadith) ?: PageKey.intro(chapterId)
}

/** A hadith as search results and lists show it. */
data class Hadith(
    val id: Int,
    val chapterId: Int,
    val title: String,
    val searchText: String,
    /** Its text as written, the pieces joined. */
    val text: String
)

enum class Role { NARRATION, PROPHET, GLOSS }

data class MatnPiece(val role: Role, val text: String)

data class Meaning(val term: String, val meaning: String)

data class Narrator(val name: String, val biography: String)

/** A verse quoted in an introduction: its surah's name and ayahs. */
data class Verse(val surah: String, val from: Int, val to: Int)

/** Nawawi's own words when [verse] is null, else a verse's words. */
data class IntroPiece(val text: String, val verse: Verse?)

enum class IntroPart { WORDS, VERSE, REFERENCE }

/**
 * How an introduction reads, part by part: Nawawi's words each from a new line, a verse on the
 * same line as the words before it, in ﴿ ﴾, then its [surah: ayahs]. The page styles the parts;
 * sharing joins them.
 */
fun introParts(pieces: List<IntroPiece>): List<Pair<IntroPart, String>> = buildList {
    pieces.forEachIndexed { i, piece ->
        if (i > 0) add(IntroPart.WORDS to if (piece.verse != null) " " else "\n")
        val v = piece.verse
        if (v == null) {
            add(IntroPart.WORDS to piece.text.trim())
        } else {
            add(IntroPart.VERSE to "﴿${piece.text.trim()}﴾")
            add(IntroPart.REFERENCE to " [${v.surah}: ${if (v.from == v.to) "${v.from}" else "${v.from}–${v.to}"}]")
        }
    }
}

sealed interface Page {
    val key: String
    val chapter: Chapter
    val book: Book
    /** What the page is, for messages: "الحديث" or "مقدمة الباب". */
    val kind: String
    /** The header's small line, above the title. */
    val subtitle: String
    /** The header's number: the hadith's, or the chapter's for an introduction. */
    val numberLine: String
    val title: String
    /** The page as plain text, for sharing. */
    val shareText: String
}

data class HadithPage(
    val hadith: Hadith,
    override val chapter: Chapter,
    override val book: Book,
    val matn: List<MatnPiece>,
    val meanings: List<Meaning>,
    val benefits: List<String>,
    /** The benefits of [Hadith] `benefits_of`, shared with other hadith, after its own. */
    val sharedBenefits: List<String>,
    /** Other hadith share this hadith's own benefits. */
    val benefitsShared: Boolean,
    val crossRef: String?,
    val narrators: List<Narrator>
) : Page {
    override val key get() = PageKey.hadith(hadith.id)
    override val kind get() = "الحديث"
    override val subtitle get() = chapter.title
    override val numberLine get() = "الحديث رقم ${hadith.id}"
    override val title get() = hadith.title
    override val shareText get() = "$numberLine\n\n$text"
    val text get() = matn.joinToString("") { it.text }.trim()
}

data class IntroPage(
    override val chapter: Chapter,
    override val book: Book,
    val pieces: List<IntroPiece>
) : Page {
    override val key get() = PageKey.intro(chapter.id)
    override val kind get() = "مقدمة الباب"
    override val subtitle get() = kind
    override val numberLine get() = "الباب رقم ${chapter.id}"
    override val title get() = chapter.title
    override val shareText get() = title + "\n\n" + introParts(pieces).joinToString("") { it.second }
}

/** A page as the bookmark lists show it: a hadith's number, its title and the start of its text. */
data class PageSummary(
    val key: String,
    val hadithId: Int?,
    val title: String,
    val text: String
)
