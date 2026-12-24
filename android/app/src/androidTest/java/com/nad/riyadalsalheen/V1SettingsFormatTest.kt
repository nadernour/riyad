package com.nad.riyadalsalheen

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import com.nad.riyadalsalheen.model.arabic

/**
 * v1's saved settings, in the exact form v1 stores them: what v2 must read to carry a user's
 * settings over. The keys and the file are spelled out here, not taken from the app's code, so
 * renaming one in the app fails this test.
 *
 * v1 keeps them in the Preferences DataStore "settings" (files/datastore/settings.preferences_pb):
 *   SYSTEM_THEME      Boolean  true: follow the system; false: the opposite of it. Missing: true.
 *   font_size         Float    14 to 30. Missing: 24.
 *   bookmarks         String   v1 hadith ids, newest first, comma-separated: "12,7,300". Missing: none.
 *   reading_progress  Int      the v1 hadith id read last. Missing: 1.
 *
 * v1's hadith ids are v2's numbers up to 152, and differ from 153 on (153 is v2's 154; 300 is
 * 303; 1893 is 1898), so the tests use ids on both sides of that line.
 *
 * Each test writes the settings as v1 would, starts the app and reads them back off the screen,
 * where v2 shows the book's numbers: v1's 153 must open hadith 154 and be listed as 154.
 */
@RunWith(AndroidJUnit4::class)
class V1SettingsFormatTest : AppTest() {

    private val systemTheme = booleanPreferencesKey("SYSTEM_THEME")
    private val fontSize = floatPreferencesKey("font_size")
    private val bookmarks = stringPreferencesKey("bookmarks")
    private val readingProgress = intPreferencesKey("reading_progress")

    /** The menu lists these bookmarks, in this order (it shows the three newest). */
    private fun assertMenuBookmarks(vararg ids: Int) {
        val tops = ids.map { rule.onNodeWithText(it.arabic()).fetchSemanticsNode().boundsInRoot.top }
        assertTrue("bookmarks ${ids.toList()} at $tops", tops.zipWithNext().all { (a, b) -> a < b })
    }

    private fun assertNotListed(text: String) =
        assertTrue("$text is not listed", rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty())

    private val themeOppositeThePhone get() = if (systemIsDark) R.string.theme_light else R.string.theme_dark

    @Test
    fun theSettingsAreInFilesDatastoreSettings() {
        seed(v1 = true) { it[fontSize] = 18f }
        val file = File(context.filesDir, "datastore/settings.preferences_pb")
        assertTrue("$file exists", file.exists())
        assertTrue("$file holds font_size", String(file.readBytes(), Charsets.ISO_8859_1).contains("font_size"))
    }

    @Test
    fun readsTheLastHadithRead() {
        seed(v1 = true) { it[readingProgress] = 153 }
        reopenAt(154).close()
    }

    @Test
    fun readsTheFontSize() {
        seed(v1 = true) { it[fontSize] = 18f }
        launchAt(1).use { openTextPanel(); assertSliderAt(18f) }
    }

    @Test
    fun readsTheBookmarksNewestFirst() {
        seed(v1 = true) { it[bookmarks] = "1893,152,153" }
        launchAt(1).use { openMenu(); assertMenuBookmarks(1898, 152, 154) }
    }

    @Test
    fun skipsBookmarksThatAreNotHadiths() {
        seed(v1 = true) { it[bookmarks] = "300,abc,99999,152" }
        launchAt(1).use {
            openMenu()
            assertMenuBookmarks(303, 152)
            assertNotListed("٣٠٠")
            assertNotListed("٩٩٩٩٩")
            assertNotListed("abc")
        }
    }

    @Test
    fun followsTheSystemThemeWhenSystemThemeIsTrue() {
        seed(v1 = true) { it[systemTheme] = true }
        launchAt(1).use { openTextPanel(); assertThemeIs(phonesTheme) }
        assertEquals("no theme chosen", null, stored()[stringPreferencesKey("theme")])
    }

    @Test
    fun showsTheOppositeOfTheSystemThemeWhenSystemThemeIsFalse() {
        seed(v1 = true) { it[systemTheme] = false }
        launchAt(1).use { openTextPanel(); assertThemeIs(themeOppositeThePhone) }
    }

    @Test
    fun withNothingSaved_startsAtChapter1sIntroductionInTheDefaultSizeFollowingTheSystem() {
        seed(v1 = true)
        ActivityScenario.launch(MainActivity::class.java).use {
            waitForIntro(1)
            openTextPanel()
            assertThemeIs(phonesTheme)
            assertSliderAt(23f)
        }
    }

    @Test
    fun readsAllFourTogether() {
        seed(v1 = true) {
            it[readingProgress] = 300
            it[fontSize] = 28f
            it[bookmarks] = "300,152"
            it[systemTheme] = false
        }
        reopenAt(303).use {
            openTextPanel()
            assertThemeIs(themeOppositeThePhone)
            assertSliderAt(28f)
            Espresso.pressBack()   // closes the panel
            rule.waitForIdle()
            openMenu()
            assertMenuBookmarks(303, 152)
        }
    }
}
