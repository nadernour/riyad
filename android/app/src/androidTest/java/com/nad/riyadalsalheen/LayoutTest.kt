package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** How the hadith page lays out its text on the screen it is on. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class LayoutTest : AppTest() {

    private val rootWidth get() = rule.onRoot().fetchSemanticsNode().size.width

    /** Of the pages drawn (the one shown and its neighbours), the node on screen. */
    private fun onScreen(matcher: SemanticsMatcher): SemanticsNode =
        rule.onAllNodes(matcher).fetchSemanticsNodes().first { it.positionInRoot.x.let { x -> x >= 0 && x < rootWidth } }

    /** The share button, the last thing on the page. */
    private val shareButton = hasText(string(R.string.hadith_share, string(R.string.common_the_hadith)))

    @Test
    fun theEndOfThePage_endsAboveTheNavigationBar() {
        // On Android 7, v1's last lines stay under the navigation buttons.
        seed()
        launchAt(1).use { scenario ->
            rule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
                        hasAnyDescendant(hadithHeading(1))
            ).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 1_000_000f) }
            rule.waitForIdle()
            var bar = 0
            scenario.onActivity { a ->
                bar = ViewCompat.getRootWindowInsets(a.window.decorView)!!
                    .getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            }
            val last = onScreen(shareButton)
            val bottom = last.positionInRoot.y + last.size.height
            val barTop = rule.onRoot().fetchSemanticsNode().size.height - bar
            assertTrue("the page ends at $bottom px, the navigation bar starts at $barTop px", bottom <= barTop)
        }
    }

    @Test
    fun theTextIsNoWiderThanAComfortableLine() {
        seed()
        launchAt(1).use {
            val width = with(rule.density) { onScreen(hadithTextIn(23f)).size.width.toDp() }
            assertTrue("the text is $width wide", width <= 680.dp)
        }
    }

    @Test
    fun theLastSearchResult_scrollsClearOfTheKeyboard() {
        seed()
        launchAt(1).use { scenario ->
            openSearch()
            type("الصبر")
            rule.waitUntilAtLeastOneExists(hadithRow(25), timeoutMillis = 10_000)
            var keyboardTop = 0
            rule.waitUntil(timeoutMillis = 10_000) {
                scenario.onActivity {
                    val view = it.window.decorView
                    val insets = ViewCompat.getRootWindowInsets(view)!!
                    keyboardTop = view.height - insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                }
                rule.waitForIdle()
                keyboardTop < rule.onRoot().fetchSemanticsNode().size.height * 0.9
            }
            val list = rule.onNode(hasScrollToIndexAction())
            fun position() = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
            while (position().run { value() < maxValue() }) {
                list.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 5000f) }
                rule.waitForIdle()
            }
            val end = rule.onAllNodes(hasClickAction() and hasAnyAncestor(hasScrollToIndexAction()))
                .fetchSemanticsNodes()
                .filter { it.layoutInfo.isPlaced }   // the list keeps some rows it no longer shows
                .maxOf { it.positionInWindow.y + it.size.height }
            assertTrue("the last result ends at $end, the keyboard starts at $keyboardTop", end <= keyboardTop)
        }
    }
}
