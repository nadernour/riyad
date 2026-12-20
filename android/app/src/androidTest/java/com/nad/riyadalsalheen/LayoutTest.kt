package com.nad.riyadalsalheen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/** How the hadith page lays out its text on the screen it is on. */
@RunWith(AndroidJUnit4::class)
class LayoutTest : AppTest() {

    private val rootWidth get() = rule.onRoot().fetchSemanticsNode().size.width

    /** Of the pages drawn (the one shown and its neighbours), the node on screen. */
    private fun onScreen(matcher: SemanticsMatcher): SemanticsNode =
        rule.onAllNodes(matcher).fetchSemanticsNodes().first { it.positionInRoot.x.let { x -> x >= 0 && x < rootWidth } }

    /** The commentary's text: drawn with a line height of 1.6 times its size, the last text on the page. */
    private val commentary = SemanticsMatcher("the commentary text") { node ->
        val layouts = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        val style = layouts.firstOrNull()?.layoutInput?.style
        style != null && abs(style.lineHeight.value - style.fontSize.value * 1.6f) < 0.01f
    }

    @Test
    fun theLastLine_endsAboveTheNavigationBar() {
        // On Android 7, v1's last lines stay under the navigation buttons.
        seed()
        launchAt(1).use { scenario ->
            rule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
                        hasAnyDescendant(hasText("الحديث رقم 1"))
            ).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 1_000_000f) }
            rule.waitForIdle()
            var bar = 0
            scenario.onActivity { a ->
                bar = ViewCompat.getRootWindowInsets(a.window.decorView)!!
                    .getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            }
            val last = onScreen(commentary)
            val bottom = last.positionInRoot.y + last.size.height
            val barTop = rule.onRoot().fetchSemanticsNode().size.height - bar
            assertTrue("the text ends at $bottom px, the navigation bar starts at $barTop px", bottom <= barTop)
        }
    }
}
