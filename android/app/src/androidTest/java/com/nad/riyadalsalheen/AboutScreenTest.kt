package com.nad.riyadalsalheen

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.ui.screens.AboutScreen
import com.nad.riyadalsalheen.ui.theme.RiyadalsalheenTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutScreenTest {
    @get:Rule
    val rule = createComposeRule()

    /** A phone where no app can open a link. */
    private class NoBrowser(base: Context) : ContextWrapper(base) {
        var tries = 0
        override fun startActivity(intent: Intent) {
            tries++
            throw ActivityNotFoundException()
        }
    }

    // v1 crashed here
    @Test
    fun gitHubLink_withNoBrowser_keepsTheAppOpen() {
        lateinit var phone: NoBrowser
        rule.setContent {
            RiyadalsalheenTheme(AppTheme.LIGHT) {
                val context = LocalContext.current
                phone = remember { NoBrowser(context) }
                CompositionLocalProvider(LocalContext provides phone) { AboutScreen("2.0.0") {} }
            }
        }
        val link = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.about_github_project)
        rule.onNodeWithText(link).performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("tried to open the link", 1, phone.tries)
        rule.onNodeWithText(link).assertIsDisplayed()
    }
}
