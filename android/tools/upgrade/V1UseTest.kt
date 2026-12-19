package com.nad.riyadalsalheen

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nad.riyadalsalheen.data.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The first half of the upgrade test (`dev.py test`): v1, used as a user would, leaves its
 * settings behind for v2 to find (UpgradeFromV1Test checks them after v2 is installed over it).
 *
 * Not part of the app's tests: dev.py copies this file into v1's code (commit V1_COMMIT) and
 * builds it there, so it always runs against v1 and never has to follow v2's changes. It stands
 * alone, not on AppTest, whose @After would clear the settings it leaves.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class V1UseTest {

    @get:Rule
    val rule = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun stored(): Preferences = runBlocking { context.dataStore.data.first() }

    private fun waitForHadith(n: Int) =
        rule.waitUntilAtLeastOneExists(hasText("الحديث رقم $n"), timeoutMillis = 15_000)

    private fun swipeForward() = rule.onRoot().performTouchInput {
        val step = width * 0.4f / 20
        down(center)
        repeat(20) { moveBy(Offset(step, 0f), 20) }
        up()
    }

    @Test
    fun useTheApp() {
        // The user has read up to hadith 152, the last whose v1 id is also its number in the book.
        runBlocking { context.dataStore.edit { it[intPreferencesKey("reading_progress")] = 152 } }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForHadith(152)
            rule.onNodeWithContentDescription("المفضلة").performClick()   // bookmark 152
            swipeForward()
            waitForHadith(153)   // v1's 153 is the book's 154
            rule.onNodeWithContentDescription("المفضلة").performClick()   // bookmark 153

            rule.onNodeWithContentDescription("القائمة").performClick()
            rule.waitForIdle()
            val systemIsDark = context.resources.configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            // The theme button offers the other theme: switch away from the system's.
            rule.onNodeWithContentDescription(if (systemIsDark) "Switch to Light Mode" else "Switch to Dark Mode")
                .performClick()
            rule.onNodeWithContentDescription("حجم الخط").performClick()   // closes the menu, opens the dialog
            rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
                .performSemanticsAction(SemanticsActions.SetProgress) { it(28f) }
            Espresso.pressBack()   // closes the dialog

            rule.waitUntil(timeoutMillis = 10_000) {
                val s = stored()
                s[intPreferencesKey("reading_progress")] == 153 &&
                        s[stringPreferencesKey("bookmarks")] == "153,152" &&
                        s[floatPreferencesKey("font_size")] == 28f &&
                        s[booleanPreferencesKey("SYSTEM_THEME")] == false
            }
        }
    }
}
