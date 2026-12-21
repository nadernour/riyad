package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nad.riyadalsalheen.model.arabic
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The font size and the theme, set from the menu, saved, and kept after a restart. */
@RunWith(AndroidJUnit4::class)
class SettingsTest : AppTest() {

    private val fontKey = floatPreferencesKey("font_size")
    private val themeKey = booleanPreferencesKey("SYSTEM_THEME")

    private fun openFontDialog() {
        openMenu()
        rule.onNodeWithContentDescription(string(R.string.common_font_size)).performClick()
        rule.waitForIdle()
    }

    /** The font dialog's slider: the one control that takes a "set progress" action. */
    private fun setSlider(value: Float) =
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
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
            assertHadithTextIn(24f, not = 18f)
            openFontDialog()
            setSlider(18f)
            rule.onNodeWithText(string(R.string.common_size, 18.arabic())).assertIsDisplayed()
            waitStored { it[fontKey] == 18f }
            Espresso.pressBack()   // closes the dialog
            assertHadithTextIn(18f, not = 24f)
        }
        reopenAt(1).use {
            assertHadithTextIn(18f, not = 24f)
            openFontDialog()
            rule.onNodeWithText(string(R.string.common_size, 18.arabic())).assertIsDisplayed()
        }
    }

    @Test
    fun themeButton_switchesTheThemeAndSavesIt() {
        seed()
        launchAt(1).use {
            openMenu()
            val offered = if (systemIsDark) string(R.string.common_switch_to_light_mode) else string(R.string.common_switch_to_dark_mode)
            val other = if (systemIsDark) string(R.string.common_switch_to_dark_mode) else string(R.string.common_switch_to_light_mode)
            rule.onNodeWithContentDescription(offered).performClick()
            waitStored { it[themeKey] == false }
            rule.onNodeWithContentDescription(other).assertIsDisplayed()
            rule.onNodeWithContentDescription(other).performClick()
            waitStored { it[themeKey] == true }
            rule.onNodeWithContentDescription(offered).assertIsDisplayed()
        }
    }
}
