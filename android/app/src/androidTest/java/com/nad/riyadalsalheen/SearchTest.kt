package com.nad.riyadalsalheen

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
            waitFor(string(R.string.common_hadith_number, 12.arabic()))
            rule.onNodeWithText(string(R.string.common_hadith_number, 12.arabic())).performClick()
            waitForHadith(12)
        }
    }

    @Test
    fun aHadithNumberInArabicNumerals_findsThatHadith() {
        seed()
        launchAt(1).use {
            openSearch()
            type("١٢")
            waitFor(string(R.string.common_hadith_number, 12.arabic()))
        }
    }

    @Test
    fun aWordFromAHadith_findsThatHadith() {
        seed()
        val word = wordOf(40)
        launchAt(1).use {
            openSearch()
            type(word)
            waitFor(string(R.string.common_hadith_number, 40.arabic()))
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
            waitFor(string(R.string.common_hadith_number, 40.arabic()))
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
}
