package com.nad.riyadalsalheen

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nad.riyadalsalheen.data.repository.BookRepository
import com.nad.riyadalsalheen.data.simplify
import com.nad.riyadalsalheen.data.simplifyMapped
import com.nad.riyadalsalheen.model.IntroPage
import com.nad.riyadalsalheen.model.Role
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** riyad.db as the app reads it: the figures are book_data/docs/database.md's. */
@RunWith(AndroidJUnit4::class)
class RepositoryTest {

    private val repository = BookRepository(ApplicationProvider.getApplicationContext())

    @After
    fun close() = repository.close()

    @Test
    fun theBook_hasItsBooksChaptersAndHadith() {
        assertEquals((1..20).toList(), repository.books.map { it.id })
        assertEquals((1..372).toList(), repository.chapters.map { it.id })
        assertEquals(1898, repository.hadithCount())
    }

    @Test
    fun theReadingOrder_isEachIntroductionThenItsHadith() {
        val pages = repository.pages()
        assertEquals("every hadith, in the book's order", (1..1898).toList(), pages.mapNotNull { it.hadithId })
        assertEquals("every chapter", (1..372).toList(), pages.map { it.chapterId }.distinct())
        pages.zipWithNext().forEach { (a, b) ->
            assertTrue("an introduction opens its chapter: $a, $b", b.hadithId != null || b.chapterId != a.chapterId)
        }
    }

    @Test
    fun everyPage_loads() {
        for (ref in repository.pages()) {
            if (ref.hadithId != null) {
                val page = repository.hadithPage(ref.hadithId)!!
                assertEquals(ref.chapterId, page.chapter.id)
                assertTrue("hadith ${ref.hadithId} has its text", page.text.isNotBlank())
            } else {
                assertTrue("chapter ${ref.chapterId}'s introduction", repository.introPage(ref.chapterId)!!.pieces.isNotEmpty())
            }
        }
    }

    @Test
    fun hadith1_hasItsPiecesCommentaryAndNarrator() {
        val page = repository.hadithPage(1)!!
        assertEquals(listOf(Role.NARRATION, Role.PROPHET, Role.NARRATION), page.matn.map { it.role })
        assertTrue(simplify(page.matn[1].text).contains("انما الاعمال بالنيات"))
        assertEquals("الحفص", page.meanings.first().term)
        assertTrue(page.benefits.isNotEmpty())
        assertEquals(listOf("عمر بن الخطاب"), page.narrators.map { it.name })
    }

    @Test
    fun sharedBenefits_showOnBothHadith() {
        val sharer = repository.hadithPage(13)!!   // shares hadith 14's list (benefits_of)
        assertEquals(repository.hadithPage(14)!!.benefits, sharer.sharedBenefits)
        assertTrue(repository.hadithPage(14)!!.benefitsShared)
    }

    @Test
    fun anIntroduction_hasNawawisWordsAndVerses() {
        val page: IntroPage = repository.introPage(1)!!
        assertEquals("قَالَ اللهُ تَعَالَى:", page.pieces[0].text)
        val verse = page.pieces[1].verse!!
        assertEquals(5, verse.from)
        assertEquals(5, verse.to)
    }

    @Test
    fun bookmarkSummaries_keepTheirOrder_andSkipWhatIsNoPage() {
        val summaries = repository.summaries(listOf("12", "c2", "99999", "x"))
        assertEquals(listOf("12", "c2"), summaries.map { it.key })
        assertEquals(12, summaries[0].hadithId)
        assertEquals(null, summaries[1].hadithId)
    }

    @Test
    fun search_findsAHadithByItsSimplifiedText() {
        val results = repository.searchHadiths(simplify("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ"))
        assertEquals(1, results.first().id)
    }

    @Test
    fun search_findsTheWordsInAnyOrder_notOnlyTogether() {
        // hadith 1 has both, apart and the other way round
        val results = repository.searchHadiths(simplify("النيات الأعمال")).map { it.id }
        assertTrue("hadith 1 in $results", 1 in results)
        val both = (1..repository.hadithCount()).filter { id ->
            val text = repository.getHadith(id)!!.searchText
            "النيات" in text && "الاعمال" in text
        }
        assertEquals(both, results.sorted())
    }

    @Test
    fun search_listsTheExactWordsFirst() {
        val phrase = simplify("رسول الله")
        val exact = repository.searchHadiths(phrase).map { phrase in it.searchText }
        assertTrue("some hold it as typed, some don't", true in exact && false in exact)
        assertEquals(exact.sortedDescending(), exact)
    }

    @Test
    fun search_takesAVeryLongText() {
        val words = (1..repository.hadithCount()).joinToString(" ") { repository.getHadith(it)!!.searchText }
        assertTrue(repository.searchHadiths(words).isEmpty())
    }

    /**
     * The build stores each hadith's text simplified by its own simplify (book_data/tools/arabic.py)
     * as search_text: the app's must give the same for every hadith, or a query typed as printed
     * would miss.
     */
    @Test
    fun simplify_isTheBuilds_onEveryHadith() {
        val wrong = (1..repository.hadithCount()).filter { id ->
            val page = repository.hadithPage(id)!!
            simplify(page.text) != page.hadith.searchText
        }
        assertEquals("hadith whose simplified text differs from search_text", emptyList<Int>(), wrong)
    }

    /** Search results show the text as written and mark the query in it through simplifyMapped. */
    @Test
    fun simplifyMapped_isSimplify_andPointsIntoTheText_onEveryHadith() {
        val wrong = (1..repository.hadithCount()).filter { id ->
            val hadith = repository.getHadith(id)!!
            val text = hadith.text
            val (simplified, from) = simplifyMapped(text)
            hadith.text != repository.hadithPage(id)!!.matn.joinToString("") { it.text } ||
                simplified != hadith.searchText || from.size != simplified.length ||
                from.any { it !in text.indices } || from.toList() != from.sorted()
        }
        assertEquals("hadith whose mapped simplification is wrong", emptyList<Int>(), wrong)
    }
}
