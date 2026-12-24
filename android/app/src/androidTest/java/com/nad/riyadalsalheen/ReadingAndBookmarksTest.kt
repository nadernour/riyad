package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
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
