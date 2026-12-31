package com.nad.riyadalsalheen

import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.isFocused
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import com.nad.riyadalsalheen.data.simplify
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nad.riyadalsalheen.data.repository.BookRepository
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.viewmodel.MIN_SEARCH_LENGTH
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Search, through its screen. The words searched for are taken from a hadith's own searchable
 * text, so the tests hold whatever the database holds.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SearchTest : AppTest() {

    private fun waitForRow(n: Int) = rule.waitUntilAtLeastOneExists(hadithRow(n), timeoutMillis = 10_000)

    private fun waitFor(text: String) = rule.waitUntilAtLeastOneExists(hasText(text), timeoutMillis = 10_000)

    /**
     * A word of 4 letters or more from hadith [n]'s searchable text, as the database stores it,
     * that no earlier hadith holds: results come in hadith order, so [n] is listed first, on screen.
     */
    private fun wordOf(n: Int): String {
        val repository = BookRepository(context)
        try {
            return repository.getHadith(n)!!.searchText.split(Regex("\\s+"))
                .filter { it.length >= 4 }
                .first { repository.searchHadiths(it).firstOrNull()?.id == n }
        } finally {
            repository.close()
        }
    }

    @Test
    fun aHadithNumber_findsThatHadith_andATapOpensIt() {
        seed()
        launchAt(1).use {
            openSearch()
            type("12")
            waitForRow(12)
            rule.onNode(hadithRow(12)).performClick()
            waitForHadith(12)
        }
    }

    @Test
    fun aHadithNumberInArabicNumerals_findsThatHadith() {
        seed()
        launchAt(1).use {
            openSearch()
            type("١٢")
            waitForRow(12)
        }
    }

    @Test
    fun aWordFromAHadith_findsThatHadith() {
        seed()
        val word = wordOf(40)
        launchAt(1).use {
            openSearch()
            type(word)
            waitForRow(40)
        }
    }

    @Test
    fun aWordTypedWithTashkeel_findsItToo() {
        // Search ignores tashkeel (README): a fatha typed after the word's first letter changes nothing.
        seed()
        val word = wordOf(40)
        launchAt(1).use {
            openSearch()
            type(word.first() + "\u064E" + word.drop(1))
            waitForRow(40)
        }
    }

    @Test
    fun twoLetters_askForAThird() {
        seed()
        launchAt(1).use {
            openSearch()
            type("صل")
            waitFor(string(R.string.search_type_at_least_n_letters, MIN_SEARCH_LENGTH.arabic()))
        }
    }

    @Test
    fun aWordInNoHadith_saysNothingWasFound() {
        seed()
        launchAt(1).use {
            openSearch()
            type("qqqqzzzz")
            waitFor(string(R.string.common_no_results))
        }
    }

    @Test
    fun theBoxIsReadyToTypeIn_butNotOnComingBackToTheResults() {
        seed()
        launchAt(1).use { scenario ->
            openSearch()
            rule.waitUntil(timeoutMillis = 5_000) { rule.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty() }
            type("12")
            waitForRow(12)
            rule.onNode(hadithRow(12)).performClick()
            waitForHadith(12)
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitForRow(12)
            rule.mainClock.advanceTimeBy(1_000)
            rule.onNode(hasSetTextAction()).assertIsNotFocused()
        }
    }

    @Test
    fun theClearButton_emptiesTheBox() {
        seed()
        launchAt(1).use {
            openSearch()
            type("12")
            rule.onNodeWithContentDescription(string(R.string.common_clear)).performClick()
            rule.onNode(hasSetTextAction()).assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        }
    }

    @Test
    fun aCommonWord_countsEveryHadithThatHasIt() {
        seed()
        val repository = BookRepository(context)
        val all = (1..repository.hadithCount()).count { "رسول" in repository.getHadith(it)!!.searchText }
        repository.close()
        launchAt(1).use {
            openSearch()
            type("رسول")
            waitFor(string(R.string.common_results_count, all.arabic()))
        }
    }

    @Test
    fun aNumber_showsItsHadith_withoutAskingForThreeLetters() {
        seed()
        launchAt(1).use {
            openSearch()
            type("12")
            waitForRow(12)
            rule.onNodeWithText(string(R.string.common_results_count, 1.arabic())).assertExists()
        }
    }

    @Test
    fun wordsThatAreApart_findTheHadith_andEachIsMarked() {
        seed()
        launchAt(5).use {
            openSearch()
            type("النيات الأعمال")
            waitForRow(1)
            val text = rule.onNode(hadithRow(1)).fetchSemanticsNode().config[SemanticsProperties.Text].last()
            val marked = text.spanStyles.map { simplify(text.substring(it.start, it.end)) }
            assertEquals(setOf("النيات", "الاعمال"), marked.toSet())
        }
    }

    @Test
    fun theWordFound_isMarkedInTheText_nearItsStart() {
        seed()
        val word = wordOf(40)
        launchAt(1).use {
            openSearch()
            type(word)
            waitForRow(40)
            val text = rule.onNode(hadithRow(40)).fetchSemanticsNode().config[SemanticsProperties.Text].last()
            val mark = text.spanStyles.single()
            assertEquals(word, simplify(text.substring(mark.start, mark.end)))
            assertTrue("marked at ${mark.start}", mark.start <= 75)
        }
    }
}
