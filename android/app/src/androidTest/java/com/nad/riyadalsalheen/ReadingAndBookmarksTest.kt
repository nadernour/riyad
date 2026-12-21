package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import com.nad.riyadalsalheen.model.arabic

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

    // The bookmark button on the hadith page

    @Test
    fun bookmarkButton_addsTheNewestFirst_andASecondTapRemoves() {
        seed()
        launchAt(1).use {
            rule.onNodeWithContentDescription(string(R.string.common_bookmarks)).performClick()
            bookmarksSaved("1")
            swipe(1)
            rule.onNodeWithContentDescription(string(R.string.common_bookmarks)).performClick()
            bookmarksSaved("2,1")
            rule.onNodeWithContentDescription(string(R.string.common_bookmarks)).performClick()
            bookmarksSaved("1")
        }
    }

    // The menu

    @Test
    fun menuShowsTheThreeNewestBookmarks() {
        seed { it[bookmarksKey] = "5,4,3,2,1" }
        launchAt(1).use {
            openMenu()
            val tops = listOf(5, 4, 3).map { rule.onNodeWithText(it.arabic()).fetchSemanticsNode().boundsInRoot.top }
            assertTrue("5, 4, 3 at $tops", tops.zipWithNext().all { (a, b) -> a < b })
            assertTrue("the fourth newest is not listed", rule.onAllNodesWithText("٢").fetchSemanticsNodes().isEmpty())
        }
    }

    @Test
    fun menuBookmark_opensThatHadith() {
        seed { it[bookmarksKey] = "57" }
        launchAt(1).use {
            openMenu()
            rule.onNodeWithText("٥٧").performClick()
            waitForHadith(57)
            assertMenuClosed()
        }
    }

    // The bookmarks screen

    private fun openBookmarksScreen() = openFromMenu(string(R.string.common_show_all_bookmarks))

    @Test
    fun bookmarksScreen_listsAll_andATapOpensThatHadith() {
        seed { it[bookmarksKey] = "57,12,5,4,3" }
        launchAt(1).use {
            openBookmarksScreen()
            // the list of five, not the reader behind it
            val list = rule.onNode(SemanticsMatcher("a list of 5") { it.config.getOrNull(SemanticsProperties.CollectionInfo)?.rowCount == 5 })
            for (n in listOf(57, 12, 5, 4, 3)) list.performScrollToNode(hasText(string(R.string.common_hadith_number, n.arabic())))
            list.performScrollToNode(hasText(string(R.string.common_hadith_number, 12.arabic())))
            rule.onNodeWithText(string(R.string.common_hadith_number, 12.arabic())).performClick()
            waitForHadith(12)
        }
    }

    @Test
    fun bookmarksScreen_removesOne() {
        seed { it[bookmarksKey] = "57,12" }
        launchAt(1).use {
            openBookmarksScreen()
            rule.onAllNodesWithContentDescription(string(R.string.common_remove_from_bookmarks))[0].performClick()
            rule.onNodeWithText(string(R.string.common_remove)).performClick()
            bookmarksSaved("12")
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
            rule.onNodeWithText(string(R.string.bookmarks_no_bookmarked_hadiths)).assertExists()
        }
        assertEquals("", stored()[bookmarksKey] ?: "")
    }
}
