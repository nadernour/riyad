package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The reading position and the bookmarks, through the app's own screens, and what each saves
 * (in v1's format: see V1SettingsFormatTest).
 */
@RunWith(AndroidJUnit4::class)
class ReadingAndBookmarksTest : AppTest() {

    private fun bookmarksSaved(expected: String) = waitStored { (it[bookmarksKey] ?: "") == expected }

    // The reading position

    @Test
    fun swipingSavesTheHadith_andTheAppReopensThere() {
        seed()
        launchAt(1).use {
            swipe(1); swipe(2); swipe(3)
            waitStored { it[lastPageKey] == "4" }
        }
        reopenAt(4).close()
    }

    @Test
    fun swipingBackSavesTheHadithToo() {
        seed()
        launchAt(10).use {
            swipe(10, forward = false)
            waitStored { it[lastPageKey] == "9" }
        }
    }

    // The place in a long hadith: hadith 12

    private fun page(hadith: Int = 12) = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
        hasAnyDescendant(hadithHeading(hadith))

    private fun scrolled(hadith: Int = 12): Float =
        rule.onNode(page(hadith)).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    /** Scroll the page down by [pixels], and return where it then is. */
    private fun scrollDown(pixels: Float = 1500f): Float {
        rule.onNode(page()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, pixels) }
        rule.waitForIdle()
        return scrolled().also { assertTrue("scrolled to $it", it > 500f) }
    }

    private fun assertStillAt(place: Float, hadith: Int = 12) {
        rule.waitUntil(timeoutMillis = 10_000) { rule.onAllNodes(page(hadith)).fetchSemanticsNodes().size == 1 }
        rule.waitForIdle()
        assertEquals("the place in the hadith", place, scrolled(hadith), 3f)
    }

    private fun openLongHadith(): ActivityScenario<MainActivity> {
        seed()
        return launchAt(11).also { swipe(11) }
    }

    @Test
    fun thePlace_isKept_whenTheScreenIsMadeAgain() {   // as turning the phone does
        openLongHadith().use {
            val place = scrollDown()
            it.recreate()
            assertStillAt(place)
        }
    }

    @Test
    fun thePlace_isKept_whenTheThemeChanges_andThePanelStaysOpen() {
        openLongHadith().use {
            val place = scrollDown()
            openAppearancePanel()
            rule.onNodeWithText(string(R.string.theme_sepia)).performClick()
            assertThemeIs(R.string.theme_sepia)
            Espresso.pressBack()   // closes the panel
            assertStillAt(place)
        }
    }

    @Test
    fun thePlace_isKept_afterSearchAndBack() {
        openLongHadith().use {
            val place = scrollDown()
            openSearch()
            it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
            assertStillAt(place)
        }
    }

    @Test
    fun thePlace_isKept_afterASearchResultAndBackTwice() {
        openLongHadith().use {
            val place = scrollDown()
            openSearch()
            type("40")
            rule.onNode(hadithRow(40)).performClick()
            waitForHadith(40)
            it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
            it.onActivity { activity -> activity.onBackPressedDispatcher.onBackPressed() }
            assertStillAt(place)
        }
    }

    @Test
    fun thePlace_isKept_whenTheTextSizeChanges() {
        // of the whole page: what can be scrolled and the screen's height
        fun part() = rule.onNode(page()).fetchSemanticsNode().let { node ->
            node.config[SemanticsProperties.VerticalScrollAxisRange].run { value() / (maxValue() + node.size.height) }
        }
        openLongHadith().use {
            scrollDown()
            val before = part()
            openAppearancePanel()
            for (size in listOf(38f, 17f, 23f)) {
                rule.onNodeWithContentDescription(string(R.string.common_font_size))
                    .performSemanticsAction(SemanticsActions.SetProgress) { set -> set(size) }
                waitStored { saved -> saved[floatPreferencesKey("font_size")] == size }
                rule.waitForIdle()
                assertEquals("the part of the page above, in $size sp", before, part(), 0.02f)
            }
        }
    }

    @Test
    fun anotherHadith_opensAtItsTop() {
        openLongHadith().use {
            scrollDown()
            swipe(12, forward = false)
            it.recreate()
            assertStillAt(0f, hadith = 11)
        }
    }

    // The bookmark button on the hadith page

    @Test
    fun bookmarkButton_addsTheNewestFirst_andASecondTapRemoves() {
        seed()
        launchAt(1).use {
            rule.onNodeWithContentDescription(string(R.string.common_add_to_bookmarks)).performClick()
            bookmarksSaved("1")
            swipe(1)
            rule.onNodeWithContentDescription(string(R.string.common_add_to_bookmarks)).performClick()
            bookmarksSaved("2,1")
            rule.onNodeWithContentDescription(string(R.string.common_remove_from_bookmarks)).performClick()
            bookmarksSaved("1")
        }
    }

    // The bookmarks screen

    private fun openBookmarksScreen() = openFromMenu(string(R.string.common_bookmarks))

    @Test
    fun bookmarksScreen_listsAll_andATapOpensThatHadith() {
        seed { it[bookmarksKey] = "57,12,5,4,3" }
        launchAt(1).use {
            openBookmarksScreen()
            // the list of five, not the reader behind it
            val list = rule.onNode(SemanticsMatcher("a list of 5") { it.config.getOrNull(SemanticsProperties.CollectionInfo)?.rowCount == 5 })
            for (n in listOf(57, 12, 5, 4, 3)) list.performScrollToNode(hadithRow(n))
            list.performScrollToNode(hadithRow(12))
            rule.onNode(hadithRow(12)).performClick()
            waitForHadith(12)
        }
    }

    @Test
    fun bookmarksScreen_removesOneAtOnce_andUndoPutsItBackInItsPlace() {
        seed { it[bookmarksKey] = "57,12,5" }
        launchAt(1).use {
            openBookmarksScreen()
            rule.onAllNodesWithContentDescription(string(R.string.common_remove_from_bookmarks))[1].performClick()
            bookmarksSaved("57,5")
            rule.onNodeWithText(string(R.string.common_undo)).performClick()
            bookmarksSaved("57,12,5")
            rule.waitForIdle()
            assertBookmarkRows(57, 12, 5)
        }
    }

    @Test
    fun bookmarksScreen_clearsAll() {
        seed { it[bookmarksKey] = "57,12,5" }
        launchAt(1).use {
            openBookmarksScreen()
            rule.onNodeWithContentDescription(string(R.string.common_clear_all)).performClick()
            rule.onNodeWithText(string(R.string.common_clear)).performClick()
            bookmarksSaved("")
            rule.onNodeWithText(string(R.string.bookmarks_none_yet)).assertExists()
        }
        assertEquals("", stored()[bookmarksKey] ?: "")
    }
}
