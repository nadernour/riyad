package com.nad.riyadalsalheen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

/** The hint that a swipe turns the page: for a reader who has never left the first page, after 10 seconds. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SwipeHintTest : AppTest() {

    private val hint get() = string(R.string.hadith_swipe_hint)

    private fun assertNoHint() {
        rule.waitForIdle()
        rule.onNodeWithText(hint).assertDoesNotExist()
    }

    /** A fresh install: the book's first page, an introduction. */
    private fun openForTheFirstTime(): ActivityScenario<MainActivity> {
        seed()
        return ActivityScenario.launch(MainActivity::class.java).also { waitForIntro(1) }
    }

    private fun waitForHint() {
        rule.mainClock.advanceTimeBy(10_000)
        rule.waitUntilAtLeastOneExists(hasText(hint), timeoutMillis = 10_000)
    }

    @Test
    fun aNewReader_seesItAfterAWhile_untilTheySwipe() {
        openForTheFirstTime().use {
            assertNoHint()
            waitForHint()
            rule.onRoot().performTouchInput { swipeRight() }
            waitForHadith(1)
            rule.mainClock.advanceTimeBy(12_000)
            assertNoHint()
        }
    }

    @Test
    fun aTap_closesIt() {
        openForTheFirstTime().use {
            waitForHint()
            rule.onNodeWithText(hint).performClick()
            assertNoHint()
        }
    }

    @Test
    fun aReaderWhoHasReadOn_neverSeesIt() {
        seed()
        launchAt(5).use {
            rule.mainClock.advanceTimeBy(12_000)
            assertNoHint()
        }
    }

    @Test
    fun aReaderWhoCameBackToTheFirstPage_neverSeesIt() {
        seed { it[lastPageKey] = "c1" }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForIntro(1)
            rule.mainClock.advanceTimeBy(12_000)
            assertNoHint()
        }
    }
}
