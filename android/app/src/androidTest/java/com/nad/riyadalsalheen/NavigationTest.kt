package com.nad.riyadalsalheen

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Journeys through several screens, checking after each step which page is shown and where Back
 * goes. Swiping adds no step. A search result or a bookmark opens on top of the page, so Back
 * returns to its list, then to the page before; the chapters move the page itself, so Back then
 * leaves the app. In the reading order, hadith 12 ends chapter 1, then come chapter 2's
 * introduction and its hadith 13.
 */
@RunWith(AndroidJUnit4::class)
class NavigationTest : AppTest() {

    /** The same slow drag as [swipe], for pages that are not all hadith: the caller waits for the page. */
    private fun drag(forward: Boolean = true) {
        rule.onRoot().performTouchInput {
            val step = width * 0.4f / 20 * (if (forward) 1 else -1)
            down(center)
            repeat(20) { moveBy(Offset(step, 0f), 20) }
            up()
        }
    }

    private fun back() {
        Espresso.closeSoftKeyboard()
        Espresso.pressBackUnconditionally()
        rule.waitForIdle()
    }

    /**
     * Back from the search screen. It opens the keyboard by itself, and while that opens or closes
     * Android may give it the Back, which then only closes the keyboard: if the screen is still
     * there, press again, as a reader would.
     */
    private fun backFromSearch() {
        back()
        try {
            rule.waitUntil(timeoutMillis = 3_000) { rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isEmpty() }
        } catch (_: ComposeTimeoutException) {
            back()
        }
    }

    /** Back closes the app or, on some Android versions from 12, sends it to the background. */
    private fun assertLeft(scenario: ActivityScenario<MainActivity>) =
        rule.waitUntil(timeoutMillis = 10_000) { !scenario.state.isAtLeast(Lifecycle.State.STARTED) }

    @Test
    fun swiping_thenBack_leavesTheApp() {
        seed()
        val scenario = launchAt(5)
        swipe(5); swipe(6); swipe(7, forward = false)
        back()
        assertLeft(scenario)
    }

    @Test
    fun searchResult_swiped_backReturnsToTheResults_thenToThePageBefore_thenLeaves() {
        seed()
        val scenario = launchAt(5)
        openSearch()
        type("40")
        rule.onNode(hadithRow(40)).performClick()
        waitForHadith(40)
        swipe(40); swipe(41); swipe(42, forward = false)
        back()
        rule.onNode(hadithRow(40)).assertExists()   // the search screen, its result kept
        backFromSearch()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }

    @Test
    fun searchingAgainFromAResult_replacesTheLastSearch() {
        seed()
        val scenario = launchAt(5)
        openSearch()
        type("40")
        rule.onNode(hadithRow(40)).performClick()
        waitForHadith(40)
        openSearch()
        rule.onNode(hasSetTextAction()).performTextReplacement("50")
        rule.waitForIdle()
        rule.onNode(hadithRow(50)).performClick()
        waitForHadith(50)
        back()
        rule.onNode(hadithRow(50)).assertExists()
        backFromSearch()
        waitForHadith(5)   // not hadith 40 and its search, which would now list 50
        back()
        assertLeft(scenario)
    }

    @Test
    fun anIntroductionBookmark_opens_swipesAcrossTheChapter_backReturnsToTheList_thenToThePageBefore() {
        seed { it[bookmarksKey] = "c2,57" }
        val scenario = launchAt(5)
        openFromMenu(string(R.string.common_bookmarks))
        rule.onNode(hasText("باب التوبة") and hasClickAction()).performClick()
        waitForIntro(2)
        drag(); waitForHadith(13)
        drag(forward = false); waitForIntro(2)
        drag(forward = false); waitForHadith(12)
        back()
        rule.onNode(hadithRow(57)).assertExists()   // the bookmarks
        back()
        waitForHadith(5)
        back()
        assertLeft(scenario)
        reopenAt(5).close()
    }

    @Test
    fun aBookmark_thenAnother_backReturnsToTheListOnce() {
        seed { it[bookmarksKey] = "57,30" }
        val scenario = launchAt(5)
        for (n in listOf(57, 30)) {
            openFromMenu(string(R.string.common_bookmarks))
            rule.onNode(hadithRow(n)).performClick()
            waitForHadith(n)
        }
        back()
        rule.onNode(hadithRow(57)).assertExists()
        back()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }

    @Test
    fun aBookmark_thenAChapter_whichMovesItsPage_backReturnsToTheBookmarks() {
        seed { it[bookmarksKey] = "57" }
        val scenario = launchAt(5)
        openFromMenu(string(R.string.common_bookmarks))
        rule.onNode(hadithRow(57)).performClick()
        waitForHadith(57)
        swipe(57)
        openFromMenu(string(R.string.common_chapters))
        rule.onNodeWithText("باب التوبة").performClick()
        waitForIntro(2)
        back()
        rule.onNode(hadithRow(57)).assertExists()
        back()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }

    @Test
    fun aSearchResult_thenABookmark_backGoesThroughEach() {
        seed { it[bookmarksKey] = "57" }
        val scenario = launchAt(5)
        openSearch()
        type("40")
        rule.onNode(hadithRow(40)).performClick()
        waitForHadith(40)
        openFromMenu(string(R.string.common_bookmarks))
        rule.onNode(hadithRow(57)).performClick()
        waitForHadith(57)
        back()
        rule.onNode(hadithRow(57)).assertExists()
        back()
        waitForHadith(40)
        back()
        rule.onNode(hadithRow(40)).assertExists()
        backFromSearch()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }
}
