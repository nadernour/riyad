package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The text size, the theme and the open sections: applied at once, saved, and kept after a restart. */
@RunWith(AndroidJUnit4::class)
class SettingsTest : AppTest() {

    private val fontKey = floatPreferencesKey("font_size")
    private val themeKey = stringPreferencesKey("theme")

    private fun setSlider(value: Float) =
        rule.onNodeWithContentDescription(string(R.string.common_font_size))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(value) }

    /** The hadith page draws its text in [size] sp, and none in [not]. */
    private fun assertHadithTextIn(size: Float, not: Float) {
        rule.waitForIdle()
        assertTrue("hadith text in $size sp", rule.onAllNodes(hadithTextIn(size)).fetchSemanticsNodes().isNotEmpty())
        assertTrue("no hadith text in $not sp", rule.onAllNodes(hadithTextIn(not)).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun fontSize_isAppliedToTheText_savedAndKeptAfterARestart() {
        seed()
        launchAt(1).use {
            assertHadithTextIn(23f, not = 38f)
            openAppearancePanel()
            assertSliderAt(23f)
            setSlider(38f)
            waitStored { it[fontKey] == 38f }
            Espresso.pressBack()   // closes the panel
            assertHadithTextIn(38f, not = 23f)
        }
        reopenAt(1).use {
            assertHadithTextIn(38f, not = 23f)
            openAppearancePanel()
            assertSliderAt(38f)
        }
    }

    @Test
    fun aSavedSizeBelowTheSmallest_becomesTheSmallest() {
        seed { it[fontKey] = 14f }
        launchAt(1).use { assertHadithTextIn(17f, not = 14f) }
    }

    @Test
    fun theTheme_followsThePhone_untilOneIsChosen_whichIsKept() {
        seed()
        launchAt(1).use {
            openAppearancePanel()
            assertThemeIs(phonesTheme)
            assertTrue("nothing saved yet", stored()[themeKey] == null)
            for ((label, name) in listOf(
                R.string.theme_light to "LIGHT", R.string.theme_dark to "DARK", R.string.theme_gruvbox to "GRUVBOX",
                R.string.theme_black to "BLACK", R.string.theme_sepia to "SEPIA"
            )) {
                rule.onNodeWithText(string(label)).performClick()
                assertThemeIs(label)
                waitStored { it[themeKey] == name }
            }
        }
        reopenAt(1).use {
            openAppearancePanel()
            assertThemeIs(R.string.theme_sepia)
        }
    }

    // The sections, on hadith 1, which has all three

    private fun heading(label: Int) = rule.onAllNodesWithText(string(label)).onFirst()

    private fun assertSection(label: Int, open: Boolean) {
        val state = string(if (open) R.string.common_open else R.string.common_closed)
        heading(label).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))
    }

    @Test
    fun sections_startWithTheNarratorClosed_showingTheName() {
        seed()
        launchAt(1).use {
            assertSection(R.string.hadith_word_meanings_heading, open = true)
            assertSection(R.string.hadith_benefits_heading, open = true)
            assertSection(R.string.hadith_narrator_biography_heading, open = false)
            heading(R.string.hadith_narrator_biography_heading).assert(hasText("عمر", substring = true))
        }
    }

    @Test
    fun aSection_openedOrClosed_staysSoOnEveryHadith_andAfterARestart() {
        seed()
        launchAt(1).use {
            heading(R.string.hadith_word_meanings_heading).performScrollTo().performClick()
            assertSection(R.string.hadith_word_meanings_heading, open = false)
            heading(R.string.hadith_narrator_biography_heading).performScrollTo().performClick()
            assertSection(R.string.hadith_narrator_biography_heading, open = true)
            waitStored {
                it[booleanPreferencesKey("section_open_MEANINGS")] == false &&
                        it[booleanPreferencesKey("section_open_NARRATORS")] == true
            }
            // the tap was the button's alone: the top bar is still there
            rule.onNodeWithContentDescription(string(R.string.common_menu)).assertIsDisplayed()
        }
        reopenAt(1).use {
            assertSection(R.string.hadith_word_meanings_heading, open = false)
            assertSection(R.string.hadith_benefits_heading, open = true)
            assertSection(R.string.hadith_narrator_biography_heading, open = true)
        }
    }
}
