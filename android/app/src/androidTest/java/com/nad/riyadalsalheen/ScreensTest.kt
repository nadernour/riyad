package com.nad.riyadalsalheen

import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.hasClickAction
import com.nad.riyadalsalheen.ui.screens.chapterCount
import com.nad.riyadalsalheen.data.repository.BookRepository
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nad.riyadalsalheen.model.Book
import com.nad.riyadalsalheen.model.Chapter
import com.nad.riyadalsalheen.model.MatnPiece
import com.nad.riyadalsalheen.model.Role
import com.nad.riyadalsalheen.model.Hadith
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.Verse
import com.nad.riyadalsalheen.model.IntroPiece
import com.nad.riyadalsalheen.model.IntroPage
import com.nad.riyadalsalheen.model.arabic
import com.nad.riyadalsalheen.ui.screens.sharePage
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Moving between the app's screens, Back, full screen, rotation, and the text a shared hadith carries. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ScreensTest : AppTest() {

    // To each screen and back. Each screen is told by something only it shows.

    @Test
    fun chaptersScreen_opensFromTheMenu_andItsBackButtonReturns() {
        seed()
        launchAt(5).use {
            openFromMenu(string(R.string.common_chapters))
            rule.onNodeWithText(string(R.string.chapters_many, 83.arabic())).assertIsDisplayed()   // the first book, with its chapter count
            rule.onNodeWithContentDescription(string(R.string.common_back)).performClick()
            waitForHadith(5)
        }
    }

    @Test
    fun chaptersScreen_aChapterOpensItsFirstPage() {
        seed()
        launchAt(5).use {
            openFromMenu(string(R.string.common_chapters))
            rule.onNodeWithText("باب التوبة").performClick()   // the open book's second chapter, which opens with its introduction
            waitForIntro(2)
        }
    }

    @Test
    fun chaptersScreen_opensOnTheReadersChapter() {
        seed()
        val repository = BookRepository(context)
        val hadith = repository.getHadith(1000)!!
        val chapter = repository.chapters.first { it.id == hadith.chapterId }.title
        repository.close()
        launchAt(1000).use {
            openFromMenu(string(R.string.common_chapters))
            rule.onNode(hasText(chapter) and isSelected() and hasClickAction()).assertIsDisplayed()
        }
    }

    @Test
    fun chaptersScreen_theFilter_listsTheMatchingChapters_andClearsAgain() {
        seed()
        launchAt(5).use {
            openFromMenu(string(R.string.common_chapters))
            type("التوبه")   // without the dots of ة, as many type it
            rule.onNodeWithText("باب التوبة").assertIsDisplayed()
            assertNotShown(rule.onAllNodesWithText(string(R.string.chapters_many, 83.arabic())))
            rule.onNodeWithContentDescription(string(R.string.common_clear)).performClick()
            rule.onNodeWithText(string(R.string.chapters_many, 83.arabic())).assertIsDisplayed()
            type("ظظظظ")
            rule.onNodeWithText(string(R.string.common_no_results)).assertIsDisplayed()
        }
    }

    @Test
    fun chapterCounts_followArabicGrammar() {
        val counts = listOf(1, 2, 3, 10, 11, 83, 100, 103, 111).map { chapterCount(context.resources, it) }
        assertEquals(
            listOf("باب واحد", "بابان", "٣ أبواب", "١٠ أبواب", "١١ بابًا", "٨٣ بابًا", "١٠٠ باب", "١٠٣ أبواب", "١١١ بابًا"),
            counts
        )
    }

    // The top bar's chapter name

    @Test
    fun theChapterName_dropsDownInFull_backClosesIt_andItsButtonOpensTheChapters() {
        seed()
        launchAt(5).use {
            val button = string(R.string.hadith_show_all_chapters)
            fun tapTheName() = rule.onNode(hasClickLabel(string(R.string.hadith_show_full_chapter_name))).performClick()
            assertNotShown(rule.onAllNodesWithText(button))
            tapTheName()
            rule.onNodeWithText(button).assertIsDisplayed()
            Espresso.pressBack()
            rule.waitForIdle()
            assertNotShown(rule.onAllNodesWithText(button))
            waitForHadith(5)
            tapTheName()
            rule.onNodeWithText(button).performClick()
            rule.onNodeWithText(string(R.string.chapters_many, 83.arabic())).assertIsDisplayed()   // the first book
            Espresso.pressBack()
            waitForHadith(5)
            assertNotShown(rule.onAllNodesWithText(button))
        }
    }

    private fun hasClickLabel(label: String) = SemanticsMatcher("click label $label") {
        it.config.getOrNull(SemanticsActions.OnClick)?.label == label
    }

    @Test
    fun aboutScreen_opensFromTheMenu_andBackReturns() {
        seed()
        launchAt(5).use {
            openFromMenu(string(R.string.common_about_app))
            rule.onNodeWithText(string(R.string.about_the_book)).assertIsDisplayed()   // its first section, about the book
            Espresso.pressBack()
            waitForHadith(5)
        }
    }

    @Test
    fun searchScreen_backReturnsToTheHadith() {
        seed()
        launchAt(5).use {
            openSearch()
            rule.onNode(hasSetTextAction()).assertIsDisplayed()
            Espresso.closeSoftKeyboard()   // so the one Back below is not spent on the keyboard
            Espresso.pressBack()
            waitForHadith(5)
        }
    }

    @Test
    fun bookmarksScreen_backReturnsToTheHadith() {
        seed { it[bookmarksKey] = "3" }
        launchAt(5).use {
            openFromMenu(string(R.string.common_bookmarks))
            rule.onNode(hadithRow(3)).assertIsDisplayed()
            Espresso.pressBack()
            waitForHadith(5)
        }
    }

    @Test
    fun backWithTheMenuOpen_closesTheMenuNotTheApp() {
        seed()
        launchAt(5).use { scenario ->
            openMenu()
            rule.onNodeWithText(string(R.string.common_about_app)).assertIsDisplayed()
            Espresso.pressBackUnconditionally()
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            assertEquals("the app is still open", Lifecycle.State.RESUMED, scenario.state)
            assertMenuClosed()
            waitForHadith(5)
        }
    }

    // Full screen, in the whole app

    @Test
    fun aTap_hidesTheBars_swipingStillTurns_andASecondTapBringsThemBack() {
        seed()
        launchAt(5).use { scenario ->
            fun systemBarsShown(): Boolean {
                var shown = false
                scenario.onActivity { a ->
                    shown = ViewCompat.getRootWindowInsets(a.window.decorView)!!
                        .isVisible(WindowInsetsCompat.Type.systemBars())
                }
                return shown
            }
            rule.onNode(hadithHeading(5)).performTouchInput { click() }
            rule.waitUntil(timeoutMillis = 5_000) { !systemBarsShown() }
            rule.onNodeWithContentDescription(string(R.string.common_menu)).assertIsNotDisplayed()   // the top bar
            swipe(5)
            rule.onNode(hadithHeading(6)).performTouchInput { click() }
            // Not the system bars' return: under test the app's copy of their state stays "hidden"
            // although the system shows them again (seen with dumpsys window on the phone emulator).
            rule.onNodeWithContentDescription(string(R.string.common_menu)).assertIsDisplayed()
            waitForHadith(6)
        }
    }

    // Rotation: the activity is made again, as when the phone turns

    @Test
    fun afterRotation_theSameHadithIsShown() {
        seed()
        launchAt(1).use { scenario ->
            swipe(1); swipe(2); swipe(3)
            scenario.recreate()
            waitForHadith(4)
        }
    }

    @Test
    fun afterRotation_searchKeepsTheWordAndTheResults() {
        seed()
        launchAt(1).use { scenario ->
            openSearch()
            type("12")
            rule.waitUntilAtLeastOneExists(hadithRow(12), timeoutMillis = 10_000)
            scenario.recreate()
            rule.waitUntilAtLeastOneExists(hadithRow(12), timeoutMillis = 10_000)
            rule.onNode(hasSetTextAction()).assert(hasText("12"))
        }
    }

    // The one hadith with a drawing

    @Test
    fun hadith577_showsItsDrawing_andTheNextOneDoesNot() {
        seed()
        launchAt(577).use {
            val drawing = string(R.string.hadith_577_drawing)
            rule.onNodeWithContentDescription(drawing).performScrollTo().assertIsDisplayed()
            swipe(577)
            assertNotShown(rule.onAllNodesWithContentDescription(drawing))
        }
    }

    // Sharing

    @Test
    fun share_sendsTheTitleAsSubjectAndTheTextAlone() {
        var sent: Intent? = null
        val catcher = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) { sent = intent }
        }
        val page = HadithPage(
            Hadith(7, 1, "The title", "", ""), Chapter(1, 1, "Chapter"), Book(1, "Book"),
            matn = listOf(MatnPiece(Role.NARRATION, " Words "), MatnPiece(Role.PROPHET, "and more ")),
            meanings = emptyList(), benefits = emptyList(), sharedBenefits = emptyList(),
            benefitsShared = false, crossRef = null, narrators = emptyList()
        )
        sharePage(catcher as Context, page)
        val share = IntentCompat.getParcelableExtra(sent!!, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals(Intent.ACTION_SEND, share.action)
        assertEquals("text/plain", share.type)
        assertEquals("The title", share.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("Words and more", share.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun share_anIntroduction_sendsTheTitleAsSubjectAndTheTextAlone() {
        var sent: Intent? = null
        val catcher = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) { sent = intent }
        }
        val page = IntroPage(
            Chapter(9, 1, "The chapter"), Book(1, "Book"),
            listOf(
                IntroPiece(" Nawawi said: ", null),
                IntroPiece(" One verse ", Verse("Surah A", 5, 5)),
                IntroPiece("And he said:", null),
                IntroPiece("Three verses", Verse("Surah B", 7, 9))
            )
        )
        sharePage(catcher as Context, page)
        val share = IntentCompat.getParcelableExtra(sent!!, Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("The chapter", share.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals(
            "Nawawi said: ﴿One verse﴾ [Surah A: ٥]\nAnd he said: ﴿Three verses﴾ [Surah B: ٧–٩]",
            share.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}
