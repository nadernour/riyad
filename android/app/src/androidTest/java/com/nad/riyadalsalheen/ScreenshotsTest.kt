package com.nad.riyadalsalheen

import android.os.ParcelFileDescriptor
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nad.riyadalsalheen.model.AppTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Not a check: it takes a picture of each main screen, for `dev.py screenshots`, which passes the
 * folder on the device to save them in. Without a folder it is skipped.
 */
@RunWith(AndroidJUnit4::class)
class ScreenshotsTest : AppTest() {

    private val folder = InstrumentationRegistry.getArguments().getString("screenshots")

    @Before
    fun onlyForDevPy() = assumeTrue("run by dev.py screenshots", folder != null)

    @Test fun light() = everyScreen(AppTheme.LIGHT)
    @Test fun dark() = everyScreen(AppTheme.DARK)

    private fun everyScreen(theme: AppTheme) {
        seed {
            it[stringPreferencesKey("theme")] = theme.name
            it[bookmarksKey] = "c1,1"
        }
        fun picture(name: String) = takePicture("${theme.name.lowercase()}-$name")
        launchAt(1).use {
            picture("1-hadith")
            openMenu()
            picture("2-menu")
            closeWithBack()
            openFromMenu(string(R.string.common_chapters))
            picture("3-chapters")
            closeWithBack()
            openSearch()
            type("12")
            Espresso.closeSoftKeyboard()
            picture("4-search")
            closeWithBack()
            openFromMenu(string(R.string.common_bookmarks))
            picture("5-bookmarks")
            closeWithBack()
            openFromMenu(string(R.string.common_about_app))
            picture("6-about")
            closeWithBack()
            openAppearancePanel()
            picture("7-appearance-panel")
        }
    }

    private fun closeWithBack() {
        Espresso.pressBack()
        rule.waitForIdle()
    }

    private fun takePicture(name: String) {
        rule.waitForIdle()
        Thread.sleep(1000)   // the system's bars and the keyboard move on their own
        val command = "screencap -p $folder/$name.png"
        val output = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
        ParcelFileDescriptor.AutoCloseInputStream(output).use { it.readBytes() }   // returns once the file is written
    }
}
