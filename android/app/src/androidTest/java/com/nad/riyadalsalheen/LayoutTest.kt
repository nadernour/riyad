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
    @V2Target
    fun aLineOfText_holdsAtMost75Characters() {
        // Android's core app quality guidelines (Line_Length): 45 to 75 characters a line,
        // spaces included. Tashkeel marks sit on their letters and take no room, so they are not
        // counted. v1 runs the text across the whole tablet.
        seed()
        launchAt(1).use {
            val layouts = mutableListOf<TextLayoutResult>()
            onScreen(hadithTextIn(24f)).config[SemanticsActions.GetTextLayoutResult].action!!.invoke(layouts)
            val layout = layouts.first()
            val text = layout.layoutInput.text.text
            val longest = (0 until layout.lineCount).maxOf { line ->
                text.substring(layout.getLineStart(line), layout.getLineEnd(line)).trimEnd()
                    .count { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
            }
            assertTrue("the longest line of the hadith holds $longest characters", longest <= 75)
        }
    }

    @Test
    @V2Target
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
