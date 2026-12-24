package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** How the hadith page lays out its text on the screen it is on. */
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
}
