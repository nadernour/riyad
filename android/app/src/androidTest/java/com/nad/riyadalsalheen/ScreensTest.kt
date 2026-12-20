package com.nad.riyadalsalheen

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
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.Espresso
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
            openFromMenu("التنقل بين الأبواب")
            rule.onNodeWithText("83 باب").assertIsDisplayed()   // the first book's card, with its chapter count
            rule.onNodeWithContentDescription("رجوع").performClick()
            waitForHadith(5)
        }
    }

    @Test
    fun chaptersScreen_aChapterOpensItsFirstPage() {
        seed()
        launchAt(5).use {
            openFromMenu("التنقل بين الأبواب")
            rule.onNodeWithText("83 باب").performClick()   // opens the first book's chapters
            rule.onNodeWithText("باب التوبة").performClick()   // its second chapter, which opens with its introduction
            waitForIntro(2)
        }
    }

    @Test
    fun aboutScreen_opensFromTheMenu_andBackReturns() {
        seed()
        launchAt(5).use {
            openFromMenu("حول التطبيق")
            rule.onNodeWithText("عن الكتاب").assertIsDisplayed()   // its first section, about the book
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
            openFromMenu("عرض جميع المفضلة")
            rule.onNodeWithText("الحديث 3").assertIsDisplayed()
            Espresso.pressBack()
            waitForHadith(5)
        }
    }

    @Test
    @V2Target
    fun backWithTheMenuOpen_closesTheMenuNotTheApp() {
        seed()
        launchAt(5).use { scenario ->
            openMenu()
            rule.onNodeWithText("حول التطبيق").assertIsDisplayed()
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
            rule.onRoot().performTouchInput { click(center) }
            rule.waitUntil(timeoutMillis = 5_000) { !systemBarsShown() }
            rule.onNodeWithContentDescription("القائمة").assertIsNotDisplayed()   // the top bar
            swipe(5)
            rule.onRoot().performTouchInput { click(center) }
            // Not the system bars' return: under test the app's copy of their state stays "hidden"
            // although the system shows them again (seen with dumpsys window on the phone emulator).
            rule.onNodeWithContentDescription("القائمة").assertIsDisplayed()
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
            rule.waitUntilAtLeastOneExists(hasText("الحديث 12"), timeoutMillis = 10_000)
            scenario.recreate()
            rule.waitUntilAtLeastOneExists(hasText("الحديث 12"), timeoutMillis = 10_000)
            rule.onNode(hasSetTextAction()).assert(hasText("12"))
        }
    }

    // Sharing

    @Test
    fun share_sendsTheTitleAsSubjectAndTheNumberAndText() {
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
        assertEquals("الحديث رقم 7\n\nWords and more", share.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun share_anIntroduction_sendsItAsThePageShowsIt() {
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
            "The chapter\n\nNawawi said: ﴿One verse﴾ [Surah A: 5]\nAnd he said: ﴿Three verses﴾ [Surah B: 7–9]",
            share.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}
