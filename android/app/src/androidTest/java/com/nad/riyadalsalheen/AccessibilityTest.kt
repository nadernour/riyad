package com.nad.riyadalsalheen

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * What accessibility services see: screen readers such as TalkBack, and UI Automator, which the
 * release tests (releasetest/) drive the app with.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityTest : AppTest() {

    /**
     * v1 lays a clickable layer over the whole hadith page to handle swipes and taps itself
     * (HadithDetailScreen), and Android reports everything under it as not visible: only the top
     * bar can be read (found on 2026-12-19). The fix must keep HadithTouchTest passing.
     */
    @Test
    @V2Target
    fun theHadithPage_isVisibleToAccessibility() {
        seed()
        launchAt(5).use {
            rule.waitForIdle()
            val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow
            val nodes = root?.findAccessibilityNodeInfosByText("الحديث رقم 5").orEmpty()
            assertTrue("the hadith number is visible to accessibility (found ${nodes.size}, " +
                    "visible ${nodes.count { it.isVisibleToUser }})", nodes.any { it.isVisibleToUser })
        }
    }
}
