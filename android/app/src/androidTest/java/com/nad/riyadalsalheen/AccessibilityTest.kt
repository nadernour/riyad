package com.nad.riyadalsalheen

import android.view.accessibility.AccessibilityNodeInfo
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

    // v1's touch layer hid the page from accessibility.
    @Test
    fun theHadithPage_isVisibleToAccessibility() {
        seed()
        launchAt(5).use {
            // Compose builds its accessibility tree only once a service connects.
            val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
            var nodes = emptyList<AccessibilityNodeInfo>()
            for (attempt in 1..50) {
                rule.waitForIdle()
                nodes = withText(automation.rootInActiveWindow) { it.startsWith("٥ ") }
                if (nodes.any { it.isVisibleToUser }) break
                Thread.sleep(100)
            }
            assertTrue("hadith 5's heading is visible to accessibility (found ${nodes.size}, " +
                    "visible ${nodes.count { it.isVisibleToUser }})", nodes.any { it.isVisibleToUser })
        }
    }

    // Compose doesn't answer findAccessibilityNodeInfosByText.
    private fun withText(node: AccessibilityNodeInfo?, check: (String) -> Boolean): List<AccessibilityNodeInfo> =
        if (node == null) emptyList()
        else (if (node.text?.toString()?.let(check) == true) listOf(node) else emptyList()) +
                (0 until node.childCount).flatMap { withText(node.getChild(it), check) }
}
