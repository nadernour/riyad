package com.nad.riyadalsalheen.data.repository

import android.content.Context
import android.database.Cursor
import com.nad.riyadalsalheen.data.DatabaseHelper
import com.nad.riyadalsalheen.model.Book
import com.nad.riyadalsalheen.model.Chapter
import com.nad.riyadalsalheen.model.Hadith
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.IntroPage
import com.nad.riyadalsalheen.model.IntroPiece
import com.nad.riyadalsalheen.model.MatnPiece
import com.nad.riyadalsalheen.model.Meaning
import com.nad.riyadalsalheen.model.Narrator
import com.nad.riyadalsalheen.model.PageRef
import com.nad.riyadalsalheen.model.PageSummary
import com.nad.riyadalsalheen.model.Role
import com.nad.riyadalsalheen.model.Verse

/** riyad.db, read as book_data/docs/database.md describes ("How the app uses it"). */
class BookRepository(context: Context) {
    private val dbHelper = DatabaseHelper(context)
    private val database by lazy { dbHelper.readableDatabase }

    val books: List<Book> by lazy {
        query("SELECT id, title FROM books ORDER BY id") { Book(it.getInt(0), it.getString(1)) }
    }

    val chapters: List<Chapter> by lazy {
        query("SELECT id, book_id, title FROM chapters ORDER BY id") {
            Chapter(it.getInt(0), it.getInt(1), it.getString(2))
        }
    }

    private val booksById by lazy { books.associateBy { it.id } }
    private val chaptersById by lazy { chapters.associateBy { it.id } }

    /** The reading order: each chapter's introduction (no hadith, so it sorts first), then its hadith. */
    fun pages(): List<PageRef> =
        query("SELECT chapter_id, hadith_id FROM pages ORDER BY chapter_id, hadith_id") {
            PageRef(it.getInt(0), if (it.isNull(1)) null else it.getInt(1))
        }

    fun hadithCount(): Int = query("SELECT count(*) FROM hadith") { it.getInt(0) }.first()

    fun getHadith(id: Int): Hadith? =
        query("SELECT $HADITH_COLUMNS FROM hadith WHERE id = ?", id) { hadith(it) }.firstOrNull()

    fun hadithPage(id: Int): HadithPage? {
        val (hadith, benefitsOf, crossRef) = query(
            "SELECT $HADITH_COLUMNS, benefits_of, cross_ref FROM hadith WHERE id = ?", id
        ) { Triple(hadith(it), if (it.isNull(5)) null else it.getInt(5), it.getString(6)) }
            .firstOrNull() ?: return null
        val chapter = chaptersById.getValue(hadith.chapterId)
        return HadithPage(
            hadith = hadith,
            chapter = chapter,
            book = booksById.getValue(chapter.bookId),
            matn = query("SELECT role, text FROM matn_pieces WHERE hadith_id = ? ORDER BY seq", id) {
                MatnPiece(Role.valueOf(it.getString(0).uppercase()), it.getString(1))
            },
            meanings = query("SELECT term, meaning FROM meanings WHERE hadith_id = ? ORDER BY seq", id) {
                Meaning(it.getString(0), it.getString(1))
            },
            benefits = benefits(id),
            sharedBenefits = benefitsOf?.let { benefits(it) } ?: emptyList(),
            benefitsShared = query("SELECT EXISTS (SELECT 1 FROM hadith WHERE benefits_of = ?)", id) {
                it.getInt(0) == 1
            }.first(),
            crossRef = crossRef,
            narrators = query(
                """SELECT n.name, n.biography FROM narrator_links l JOIN narrators n ON n.id = l.narrator_id
                   WHERE l.hadith_id = ? ORDER BY l.seq""", id
            ) { Narrator(it.getString(0), it.getString(1)) }
        )
    }

    fun introPage(chapterId: Int): IntroPage? {
        val chapter = chaptersById[chapterId] ?: return null
        val pieces = query(
            """SELECT i.text, s.name, i.ayah_from, i.ayah_to FROM intro_pieces i
               LEFT JOIN surahs s ON s.number = i.surah WHERE i.chapter_id = ? ORDER BY i.seq""", chapterId
        ) {
            IntroPiece(it.getString(0), if (it.isNull(1)) null else Verse(it.getString(1), it.getInt(2), it.getInt(3)))
        }
        if (pieces.isEmpty()) return null
        return IntroPage(chapter, booksById.getValue(chapter.bookId), pieces)
    }

    /** The book's number for v1's hadith id [v1Id], or null if no hadith has it (book_data/docs/database.md, v1_ids). */
    fun hadithV1ToV2(v1Id: Int): Int? {
        val shift = query("SELECT shift FROM v1_ids WHERE v1_from <= ? ORDER BY v1_from DESC LIMIT 1", v1Id) { it.getInt(0) }
            .firstOrNull() ?: return null
        return (v1Id + shift).takeIf { it in 1..hadithCount() }
    }

    /** The pages saved under [keys], in that order; a key that names no page is left out. */
    fun summaries(keys: List<String>): List<PageSummary> = keys.mapNotNull { key ->
        if (key.startsWith("c")) {
            val page = key.drop(1).toIntOrNull()?.let { introPage(it) } ?: return@mapNotNull null
            PageSummary(key, null, page.chapter.title, page.pieces.joinToString(" ") { it.text })
        } else {
            val id = key.toIntOrNull() ?: return@mapNotNull null
            val hadith = getHadith(id) ?: return@mapNotNull null
            PageSummary(key, id, hadith.title, hadith.text.trim())
        }
    }

    /**
     * The hadith whose text holds every word of [simplified], a query already simplified, in any
     * order: first those that hold it as typed, then the others, each in the book's order.
     */
    fun searchHadiths(simplified: String): List<Hadith> {
        val words = simplified.split(' ').distinct().take(MAX_SEARCH_WORDS)
        val holdsEveryWord = words.joinToString(" AND ") { "search_text LIKE '%' || ? || '%'" }
        return query(
            "SELECT $HADITH_COLUMNS FROM hadith WHERE $holdsEveryWord ORDER BY instr(search_text, ?) = 0, id",
            *words.toTypedArray(), simplified
        ) { hadith(it) }
    }

    fun close() {
        database.close()
        dbHelper.close()
    }

    private fun benefits(hadithId: Int): List<String> =
        query("SELECT text FROM benefits WHERE hadith_id = ? ORDER BY seq", hadithId) { it.getString(0) }

    private fun hadith(c: Cursor) = Hadith(c.getInt(0), c.getInt(1), c.getString(2), c.getString(3), c.getString(4))

    private fun <T> query(sql: String, vararg args: Any, row: (Cursor) -> T): List<T> =
        database.rawQuery(sql, args.map { it.toString() }.toTypedArray()).use { cursor ->
            buildList { while (cursor.moveToNext()) add(row(cursor)) }
        }

    private companion object {
        /** SQLite takes a limited number of values in one query, and a long text can be pasted in. */
        const val MAX_SEARCH_WORDS = 100

        const val HADITH_COLUMNS = "id, chapter_id, title, search_text, " +
            "(SELECT group_concat(text, '') FROM (SELECT text FROM matn_pieces WHERE hadith_id = hadith.id ORDER BY seq))"
    }
}
