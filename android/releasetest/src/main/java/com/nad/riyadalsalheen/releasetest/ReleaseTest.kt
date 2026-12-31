package com.nad.riyadalsalheen.releasetest

import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.descendants
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The release build's main journeys, on the APK as uploaded to Play (`dev.py test all release`
 * installs it first). UI Automator drives the app from outside, by what the screen shows, so the
 * minified code is tested as users get it. The app's own tests (app/src/androidTest) cover each
 * behaviour in detail on the debug build; these only show that minifying broke none of them.
 *
 * Each test starts the app with its data cleared, as on a first install.
 */
@RunWith(AndroidJUnit4::class)
class ReleaseTest {

    private val app = "com.nad.riyadalsalheen"

    @Before
    fun clearTheApp() = uiAutomator { device.executeShellCommand("pm clear $app"); Unit }

    /** Start the app and wait for its top bar (the menu button), on the hadith page. */
    private fun UiAutomatorTestScope.open() {
        startApp(app)
        onElement(15_000) { contentDescription?.toString() == "القائمة" }
    }

    /** Close the app completely and open it again, so it shows what it saved. */
    private fun UiAutomatorTestScope.restart() {
        device.executeShellCommand("am force-stop $app")
        open()
    }

    private fun UiAutomatorTestScope.hadith(n: Int) {
        waitForStableInActiveWindow()
        if (onElementOrNull(15_000) { textAsString()?.startsWith("${n.arabic()} ") == true } == null)
            fail("the page doesn't show hadith $n")
    }

    private fun Int.arabic() = toString().map { '٠' + (it - '0') }.joinToString("")

    private fun UiAutomatorTestScope.text(t: String) = onElement { textAsString() == t }

    private fun UiAutomatorTestScope.button(description: String) =
        onElement { contentDescription?.toString() == description }

    /** A slow drag across 0.4 of the screen: a finger moving right goes forward (right to left). */
    private fun UiAutomatorTestScope.swipeForward() {
        val (w, h) = device.displayWidth to device.displayHeight
        device.swipe((w * 0.3).toInt(), h / 2, (w * 0.7).toInt(), h / 2, 80)
    }

    private fun UiAutomatorTestScope.openMenu() = button("القائمة").click()

    /** Chapter [n]'s introduction is on screen. */
    private fun UiAutomatorTestScope.intro(n: Int) {
        waitForStableInActiveWindow()
        if (onElementOrNull(15_000) { textAsString()?.contains("الباب رقم ${n.arabic()}") == true } == null)
            fail("the page doesn't show chapter $n's introduction")
    }

    @Test
    fun swiping_movesThroughTheHadiths_andTheAppReopensAtTheLastOne() = uiAutomator {
        open()
        intro(1)   // a fresh install opens at the start: chapter 1's introduction
        swipeForward()
        hadith(1)
        swipeForward()
        hadith(2)
        restart()
        hadith(2)
    }

    @Test
    fun aBookmark_isListed_andKeptAfterARestart() = uiAutomator {
        open()   // at chapter 1's introduction: no swipe, so the tap can't land mid-swipe
        button("إضافة إلى المفضلة").click()
        restart()
        openMenu()
        text("المفضلة").click()
        button("إزالة من المفضلة")   // the bookmark's own button
    }

    @Test
    fun searchByNumber_findsTheHadith_andATapOpensIt() = uiAutomator {
        open()
        button("بحث").click()
        // Into the search field once it is on screen, not typed blind as key presses.
        onElement { className == "android.widget.EditText" }.text = "12"
        onElement { textAsString()?.startsWith("١٢ ") == true }.click()
        button("القائمة")   // on the hadith page, not the result's row
        hadith(12)
    }

    @Test
    fun theFontSizeAndTheme_areSavedAndKeptAfterARestart() = uiAutomator {
        open()
        button("حجم الخط والمظهر").click()
        assertEquals(23f, slider().rangeInfo.current, 0.01f)
        text("ورقي").click()
        setSlider(38f)
        waitForStableInActiveWindow()
        pressBack()   // closes the panel
        restart()
        button("حجم الخط والمظهر").click()
        waitForStableInActiveWindow()
        assertEquals(38f, slider().rangeInfo.current, 0.01f)
        assertTrue("the theme was kept", activeWindowRoot().descendants().any { node ->
            (node.isChecked || node.isSelected) &&
                    (listOf(node) + node.descendants()).any { it.text?.toString() == "ورقي" }
        })
    }

    /** The text size's slider, the only one on screen. */
    private fun UiAutomatorTestScope.slider(): AccessibilityNodeInfo {
        button("حجم الخط")
        return activeWindowRoot().descendants().first { node ->
            node.actionList.any { it.id == AccessibilityAction.ACTION_SET_PROGRESS.id }
        }
    }

    /** Set as accessibility services set one. */
    private fun UiAutomatorTestScope.setSlider(value: Float) {
        slider().performAction(AccessibilityAction.ACTION_SET_PROGRESS.id,
            Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value) })
    }

    @Test
    fun theChaptersScreen_opensAChaptersFirstPage() = uiAutomator {
        open()
        openMenu()
        text("الأبواب").click()
        text("باب التوبة").click()   // the open book's second chapter, which opens with its introduction
        intro(2)
    }

    @Test
    fun theAboutScreen_opens_andBackReturns() = uiAutomator {
        open()
        openMenu()
        text("حول التطبيق").click()
        text("عن الكتاب")
        pressBack()
        button("القائمة")   // back on the hadith page
    }
}
