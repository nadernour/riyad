package com.nad.riyadalsalheen

import androidx.compose.ui.test.onAllNodesWithContentDescription
import org.junit.Assert.assertTrue
import androidx.compose.ui.semantics.SemanticsNode
import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.content.pm.PackageInfoCompat
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.nad.riyadalsalheen.data.dataStore
import com.nad.riyadalsalheen.model.arabic
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.AssumptionViolatedException
import org.junit.Rule
import org.junit.rules.TestRule
import org.junit.runners.model.Statement
import kotlin.math.abs

/**
 * A behaviour v1 gets wrong and v2 must fix. While it fails, the test is
 * reported as skipped with the reason, not as a failure, so a new failure can't hide among these;
 * `dev.py test` lists them as v2 targets. Once v2 passes it, remove the mark.
 */
@Target(AnnotationTarget.FUNCTION)
annotation class V2Target

/**
 * What the tests that run the whole app share: the saved settings, starting the app at a
 * hadith, swiping, the menu, search. Each test starts from the settings it writes, and clears them after.
 */
@OptIn(ExperimentalTestApi::class)
abstract class AppTest {

    @get:Rule(order = 0)
    val v2Targets = TestRule { base, description ->
        if (description.getAnnotation(V2Target::class.java) == null) base
        else object : Statement() {
            override fun evaluate() {
                try {
                    base.evaluate()
                } catch (e: Throwable) {
                    throw AssumptionViolatedException("v2 target, not met yet: ${e.message}", e)
                }
            }
        }
    }

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    val context: Context = ApplicationProvider.getApplicationContext()
    fun string(id: Int, vararg args: Any): String = context.getString(id, *args)

    val bookmarksKey = stringPreferencesKey("bookmarks")
    /** The last page read, by its key: "87" for hadith 87, "c9" for chapter 9's introduction. */
    val lastPageKey = stringPreferencesKey("reading_progress")

    val appVersion = PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))

    /** Replace the settings with [block]'s, as v2 saves them; [v1]: as v1 saved them, to be converted. */
    fun seed(v1: Boolean = false, block: (MutablePreferences) -> Unit = {}) = runBlocking {
        context.dataStore.edit {
            it.clear()
            if (!v1) it[longPreferencesKey("app_version")] = appVersion
            block(it)
        }
    }

    @After
    fun clearSettings() = runBlocking { context.dataStore.edit { it.clear() }; Unit }

    fun stored(): Preferences = runBlocking { context.dataStore.data.first() }

    /** Wait until the app has saved what [check] looks for. */
    fun waitStored(check: (Preferences) -> Boolean) =
        rule.waitUntil(timeoutMillis = 10_000) { check(stored()) }

    fun hadithHeading(n: Int) = SemanticsMatcher("hadith $n's heading") { node ->
        startsWithNumber(node, n) && SemanticsActions.OnClick !in node.config
    }

    /** Hadith [n] in a list: a search result or a bookmark. */
    fun hadithRow(n: Int) = SemanticsMatcher("hadith $n's row") { node ->
        startsWithNumber(node, n) && SemanticsActions.OnClick in node.config
    }

    private fun startsWithNumber(node: SemanticsNode, n: Int) =
        node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text.startsWith("${n.arabic()} ") }

    /** The bookmarks screen lists these hadith, in this order. */
    fun assertBookmarkRows(vararg ids: Int) {
        val tops = ids.map { rule.onNode(hadithRow(it)).fetchSemanticsNode().boundsInRoot.top }
        assertTrue("bookmarks ${ids.toList()} at $tops", tops.zipWithNext().all { (a, b) -> a < b })
    }

    fun waitForHadith(n: Int) {
        rule.waitUntilAtLeastOneExists(hadithHeading(n), timeoutMillis = 15_000)
        rule.onNode(hadithHeading(n)).assertIsDisplayed()
    }

    /** Chapter [n]'s introduction is on screen. */
    fun waitForIntro(n: Int) {
        rule.waitUntilAtLeastOneExists(hasText(string(R.string.common_chapter_number, n.arabic())), timeoutMillis = 15_000)
        rule.onNodeWithText(string(R.string.common_chapter_number, n.arabic())).assertIsDisplayed()
    }

    /**
     * Save hadith [n] as the last one read (keeping the other settings), start the app, and wait
     * for it: the tests don't rely on where a fresh app opens.
     */
    fun launchAt(n: Int): ActivityScenario<MainActivity> {
        runBlocking { context.dataStore.edit { it[lastPageKey] = "$n" } }
        return reopenAt(n)
    }

    /** Start the app with the settings as they are, and wait until it shows hadith [n]. */
    fun reopenAt(n: Int): ActivityScenario<MainActivity> =
        ActivityScenario.launch(MainActivity::class.java).also { waitForHadith(n) }

    /**
     * A slow drag from the middle of the screen across 0.4 of its width: right to left, a finger
     * moving right goes forward. The page must then settle on the next hadith, the old one gone.
     */
    fun swipe(from: Int, forward: Boolean = true) {
        rule.onRoot().performTouchInput {
            val step = width * 0.4f / 20 * (if (forward) 1 else -1)
            down(center)
            repeat(20) { moveBy(Offset(step, 0f), 20) }
            up()
        }
        waitForHadith(if (forward) from + 1 else from - 1)
        assertNotShown(rule.onAllNodes(hadithHeading(from)))
    }

    /** None of these nodes is on screen (they may not exist at all). */
    fun assertNotShown(nodes: SemanticsNodeInteractionCollection) {
        if (nodes.fetchSemanticsNodes().isNotEmpty()) nodes[0].assertIsNotDisplayed()
    }

    fun openMenu() {
        rule.onNodeWithContentDescription(string(R.string.common_menu)).performClick()
        rule.waitForIdle()
    }

    /** The menu is closed: the calligraphy at its top is not on screen. */
    fun assertMenuClosed() = assertNotShown(rule.onAllNodesWithContentDescription(string(R.string.app_name)))

    /** The panel with the text size and the theme, over the hadith page. */
    fun openAppearancePanel() {
        rule.onNodeWithContentDescription(string(R.string.common_text_and_theme)).performClick()
        rule.waitForIdle()
    }

    /** The open panel's slider stands at [size]. */
    fun assertSliderAt(size: Float) {
        val info = rule.onNodeWithContentDescription(string(R.string.common_font_size))
            .fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals("the slider", size, info.current, 0.01f)
    }

    /** The open panel marks this theme, and no other, as the one in use. */
    fun assertThemeIs(label: Int) {
        rule.onNodeWithText(string(label)).assertIsSelected()
        rule.onAllNodes(isSelected()).assertCountEquals(1)
    }

    /** The theme that follows the phone, before the reader chooses one. */
    val phonesTheme get() = if (systemIsDark) R.string.theme_dark else R.string.theme_light

    /** Open a screen from the menu, which closes. */
    fun openFromMenu(label: String) {
        openMenu()
        rule.onNodeWithText(label).performClick()
        rule.waitForIdle()
        assertMenuClosed()
    }

    fun openSearch() {
        rule.onNodeWithContentDescription(string(R.string.common_search)).performClick()
        rule.waitForIdle()
    }

    fun type(text: String) {
        rule.onNode(hasSetTextAction()).performTextInput(text)
        rule.waitForIdle()
    }

    val systemIsDark
        get() = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES

    /**
     * The hadith's own text, in [size] sp: with a line height of 1.95 times its size, which tells
     * it from the interface's text; the title and the commentary have sizes of their own.
     */
    fun hadithTextIn(size: Float) = SemanticsMatcher("the hadith text in $size sp") { node ->
        val layouts = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val style = layouts.firstOrNull()?.layoutInput?.style
        style != null && style.fontSize.value == size && abs(style.lineHeight.value - size * 1.95f) < 0.01f
    }
}
