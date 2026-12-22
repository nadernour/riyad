package com.nad.riyadalsalheen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nad.riyadalsalheen.model.arabic
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Journeys through several screens, checking after each step which page is shown and where Back
 * goes. Swiping adds no step. A search result opens on top of the page, so Back returns to the
 * results, then to the page before; bookmarks, the menu and the chapters move the page itself, so
 * Back then leaves the app. In the reading order, hadith 12 ends chapter 1, then come chapter 2's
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

    private fun assertLeft(scenario: ActivityScenario<MainActivity>) =
        rule.waitUntil(timeoutMillis = 10_000) { scenario.state == Lifecycle.State.DESTROYED }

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
        rule.onNodeWithText(string(R.string.common_hadith_number, 40.arabic())).performClick()
        waitForHadith(40)
        swipe(40); swipe(41); swipe(42, forward = false)
        back()
        rule.onNodeWithText(string(R.string.common_hadith_number, 40.arabic())).assertExists()   // the search screen, its result kept
        backFromSearch()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }

    @Test
    fun anIntroductionBookmark_opens_swipesAcrossTheChapter_backLeaves_andTheAppReopensThere() {
        seed { it[bookmarksKey] = "c2,57" }
        val scenario = launchAt(5)
        openFromMenu(string(R.string.common_show_all_bookmarks))
        rule.onNodeWithText(string(R.string.common_chapter_intro)).performClick()
        waitForIntro(2)
        drag(); waitForHadith(13)
        drag(forward = false); waitForIntro(2)
        drag(forward = false); waitForHadith(12)
        back()
        assertLeft(scenario)
        reopenAt(12).close()
    }

    @Test
    fun aMenuBookmark_thenAChapter_eachMoveThePage_andBackLeaves() {
        seed { it[bookmarksKey] = "57" }
        val scenario = launchAt(5)
        openMenu()
        rule.onNodeWithText("٥٧").performClick()
        waitForHadith(57)
        swipe(57)
        openFromMenu(string(R.string.common_browse_chapters))
        rule.onNodeWithText(string(R.string.common_chapter_count, 83.arabic())).performClick()
        rule.onNodeWithText("باب التوبة").performClick()
        waitForIntro(2)
        back()
        assertLeft(scenario)
    }

    @Test
    fun aSearchResult_thenABookmark_backReturnsToTheResults() {
        seed { it[bookmarksKey] = "57" }
        val scenario = launchAt(5)
        openSearch()
        type("40")
        rule.onNodeWithText(string(R.string.common_hadith_number, 40.arabic())).performClick()
        waitForHadith(40)
        openFromMenu(string(R.string.common_show_all_bookmarks))
        rule.onNodeWithText(string(R.string.common_hadith_number, 57.arabic())).performClick()
        waitForHadith(57)   // the result's page moved to the bookmark, still above the search
        back()
        rule.onNodeWithText(string(R.string.common_hadith_number, 40.arabic())).assertExists()
        backFromSearch()
        waitForHadith(5)
        back()
        assertLeft(scenario)
    }
}
