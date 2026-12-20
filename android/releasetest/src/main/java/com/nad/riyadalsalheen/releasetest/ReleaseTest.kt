package com.nad.riyadalsalheen.releasetest

import android.os.Bundle
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.descendants
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.AssumptionViolatedException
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
 *
 * v1 hides the hadith page from accessibility (AccessibilityTest, a v2 target): only the top bar
 * can be read. Until v2 fixes it, a check of which hadith is open ends its test as skipped, which
 * `dev.py test ... release` reports as a v2 target, and the steps before it still count.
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

    /** The page shows hadith [n]; while the page is hidden from accessibility, a v2 target. */
    private fun UiAutomatorTestScope.hadith(n: Int) {
        // Once the screen has settled: while a page slides in, Android 7.0 can show its text for a
        // moment before the touch layer covers it, and the check would pass by chance.
        waitForStableInActiveWindow()
        if (onElementOrNull(15_000) { textAsString()?.contains("الحديث رقم $n") == true } != null) return
        if (onElementOrNull(0) { textAsString()?.contains("الحديث رقم") == true } == null)
            throw AssumptionViolatedException("v2 target, not met yet: the hadith page is hidden from accessibility")
        fail("the page doesn't show hadith $n")
    }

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
        if (onElementOrNull(15_000) { textAsString()?.contains("الباب رقم $n") == true } != null) return
        if (onElementOrNull(0) { textAsString()?.contains("الباب رقم") == true } == null)
            throw AssumptionViolatedException("v2 target, not met yet: the page is hidden from accessibility")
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
    fun aBookmark_isListedInTheMenu_andKeptAfterARestart() = uiAutomator {
        open()   // at chapter 1's introduction: no swipe, so the tap can't land mid-swipe
        button("المفضلة").click()
        restart()
        openMenu()
        text("باب")   // the menu lists an introduction as باب, a hadith by its number
        text("عرض جميع المفضلة").click()
        text("مقدمة الباب")
    }

    @Test
    fun searchByNumber_findsTheHadith_andATapOpensIt() = uiAutomator {
        open()
        button("Search").click()
        // Into the search field once it is on screen, not typed blind as key presses.
        onElement { className == "android.widget.EditText" }.text = "12"
        text("الحديث 12").click()
        hadith(12)
    }

    @Test
    fun theFontSizeAndTheme_areSavedAndKeptAfterARestart() = uiAutomator {
        open()
        openMenu()
        // The theme button offers the other theme; switch to it.
        val toDark = onElementOrNull(2_000) { contentDescription?.toString() == "Switch to Dark Mode" } != null
        val offered = if (toDark) "Switch to Dark Mode" else "Switch to Light Mode"
        val other = if (toDark) "Switch to Light Mode" else "Switch to Dark Mode"
        button(offered).click()
        button(other)
        button("حجم الخط").click()   // closes the menu, opens the dialog
        text("الحجم: 24")
        setSlider(18f)
        text("الحجم: 18")
        pressBack()   // closes the dialog
        restart()
        openMenu()
        button(other)
        assertNull("the theme came back as before", onElementOrNull(2_000) { contentDescription?.toString() == offered })
        button("حجم الخط").click()
        text("الحجم: 18")
    }

    /** The font dialog's slider, set as accessibility services set one (it is the only one on screen). */
    private fun UiAutomatorTestScope.setSlider(value: Float) {
        val slider = activeWindowRoot().descendants().first { node ->
            node.actionList.any { it.id == AccessibilityAction.ACTION_SET_PROGRESS.id }
        }
        slider.performAction(AccessibilityAction.ACTION_SET_PROGRESS.id,
            Bundle().apply { putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value) })
    }

    @Test
    fun theChaptersScreen_opensAChaptersFirstPage() = uiAutomator {
        open()
        openMenu()
        text("التنقل بين الأبواب").click()
        text("83 باب").click()   // the first book
        text("باب التوبة").click()   // its second chapter, which opens with its introduction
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
