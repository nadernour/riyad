package com.nad.riyadalsalheen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.model.Book
import com.nad.riyadalsalheen.model.Chapter
import com.nad.riyadalsalheen.model.Hadith
import com.nad.riyadalsalheen.model.HadithPage
import com.nad.riyadalsalheen.model.MatnPiece
import com.nad.riyadalsalheen.model.Role
import com.nad.riyadalsalheen.model.Section
import com.nad.riyadalsalheen.ui.screens.HadithDetailContent
import com.nad.riyadalsalheen.ui.screens.HadithDetailUiState
import com.nad.riyadalsalheen.ui.theme.RiyadalsalheenTheme
import com.nad.riyadalsalheen.model.arabic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * The hadith screen's own touch handling (HadithDetailScreen.kt): one finger moves the pages
 * sideways and the text up and down. Each test plays an exact finger movement, with its timing,
 * on the real screen in the app's theme (right to left), filled with 10 made-up hadiths.
 *
 * The page shown is read from the top bar, which shows the current hadith's book ("Book N");
 * how far a page has scrolled, from where its heading ("N Title N", the number before the title)
 * sits on screen.
 *
 * These tests say how the screen should behave. Right to left, the next hadith comes in from
 * the left, so a finger moving right goes forward.
 */
@RunWith(AndroidJUnit4::class)
class HadithTouchTest {

    @get:Rule
    val rule = createComposeRule()

    private val count = 10

    /** Hadith [n], on the pager's page n - 1. */
    private fun details(n: Int) = HadithPage(
        Hadith(id = n, chapterId = n, title = "Title $n", searchText = "", text = ""),
        Chapter(n, n, "Chapter $n"),
        Book(n, "Book $n"),
        matn = listOf(MatnPiece(Role.NARRATION, (1..lines).joinToString("\n") { "Hadith $n, line $it" })),
        meanings = emptyList(), benefits = List(benefits) { "Benefit $n" }, sharedBenefits = emptyList(),
        benefitsShared = false, crossRef = null, narrators = emptyList()
    )

    /** Where a settled page's title ends on the right (right to left, where it starts), measured when the screen first shows. */
    private var titleRight = 0.dp

    private val toggled = mutableListOf<Section>()
    private var lines = 80
    private var benefits = 1
    private var openSections by mutableStateOf(emptySet<Section>())

    private fun show(start: Int = 1, open: Set<Section> = emptySet()) {
        openSections = open
        rule.setContent {
            RiyadalsalheenTheme(AppTheme.LIGHT) {
                HadithDetailContent(
                    uiState = HadithDetailUiState(initPage = start - 1, pageCount = count, openSections = openSections),
                    getPage = { details(it + 1) },
                    loadAndGetPage = { details(it + 1) },
                    onToggleSection = { toggled += it }
                )
            }
        }
        titleRight = titleX(start)
    }

    /** The hadith whose book the top bar names, also when the bar has moved out of sight. */
    private fun page(): Int {
        rule.waitForIdle()
        return (1..count).firstOrNull {
            rule.onAllNodesWithText("Book $it").fetchSemanticsNodes().isNotEmpty()
        } ?: 0
    }

    private fun heading(n: Int) = "${n.arabic()} Title $n"

    private fun titleX(n: Int): Dp {
        rule.waitForIdle()
        val node = rule.onNodeWithText(heading(n)).fetchSemanticsNode()
        return with(rule.density) { (node.positionInRoot.x + node.size.width).toDp() }
    }

    /**
     * The pages have come to rest on hadith [n]: the top bar shows it, its title is where a
     * settled page's title sits, and neither neighbour shows any part of itself.
     */
    private fun assertSettledOn(n: Int) {
        assertEquals("the page shown", n, page())
        assertNear(titleRight, titleX(n), slack = 1.dp, what = "hadith $n's title across the screen")
        for (m in listOf(n - 1, n + 1).filter { it in 1..count }) {
            val nodes = rule.onAllNodesWithText(heading(m))
            if (nodes.fetchSemanticsNodes().isNotEmpty()) nodes[0].assertIsNotDisplayed()
        }
    }

    /**
     * Where hadith n's title sits, from the top of the screen, even when it has scrolled out of
     * sight (positionInRoot is not clipped to the screen, as getBoundsInRoot is).
     */
    private fun titleTop(n: Int): Dp {
        rule.waitForIdle()
        val y = rule.onNodeWithText(heading(n)).fetchSemanticsNode().positionInRoot.y
        return with(rule.density) { y.toDp() }
    }

    /**
     * Press in the middle, move by (fx of the width, fy of the height) in [steps] equal moves
     * [stepMs] apart, lift.
     */
    private fun drag(fx: Float, fy: Float, steps: Int, stepMs: Long) =
        rule.onRoot().performTouchInput {
            down(center)
            moves(fx, fy, steps, stepMs)
            up()
        }

    private fun TouchInjectionScope.moves(fx: Float, fy: Float, steps: Int, stepMs: Long) =
        repeat(steps) { moveBy(Offset(width * fx / steps, height * fy / steps), stepMs) }

    private fun heightDp(): Dp = rule.onRoot().getBoundsInRoot().let { it.bottom - it.top }

    private fun assertNear(expected: Dp, actual: Dp, slack: Dp, what: String) =
        assertTrue("$what: expected about $expected, got $actual", abs((actual - expected).value) <= slack.value)

    // Sideways: turning pages

    @Test
    fun slowDragPastAThird_turnsToTheNextHadith() {
        show(1)
        drag(0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(2)
    }

    @Test
    fun slowDragUnderAThird_springsBack() {
        show(1)
        drag(0.2f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(1)
    }

    @Test
    fun slowDragTheOtherWay_turnsToThePreviousHadith() {
        show(5)
        drag(-0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(4)
    }

    @Test
    fun shortQuickFlick_turnsThePage() {
        show(1)
        drag(0.15f, 0f, steps = 4, stepMs = 10)
        assertSettledOn(2)
    }

    @Test
    fun backFromTheFirstHadith_staysThere() {
        show(1)
        drag(-0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(1)
    }

    @Test
    fun onFromTheLastHadith_staysThere() {
        show(count)
        drag(0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(count)
    }

    // Up and down: scrolling the text

    @Test
    fun slowVerticalDrag_scrollsTheTextWithTheFinger() {
        show(1)
        val before = titleTop(1)
        drag(0f, -0.3f, steps = 30, stepMs = 50)
        assertSettledOn(1)
        assertNear(before - heightDp() * 0.3f, titleTop(1), slack = 24.dp, what = "title after a slow drag")
    }

    @Test
    fun quickVerticalFlick_keepsGlidingAfterTheFingerLifts() {
        show(1)
        val before = titleTop(1)
        drag(0f, -0.2f, steps = 4, stepMs = 10)
        val moved = before - titleTop(1)
        assertTrue("glided $moved for a ${heightDp() * 0.2f} flick", moved > heightDp() * 0.3f)
    }

    @Test
    fun aTouch_stopsTheGlide() {
        show(1)
        rule.mainClock.autoAdvance = false
        drag(0f, -0.2f, steps = 4, stepMs = 10)
        rule.mainClock.advanceTimeBy(100)
        val gliding = titleTop(1)
        rule.mainClock.advanceTimeBy(50)
        assertTrue("the text still glides when the touch comes", titleTop(1) < gliding)
        rule.onRoot().performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(50)
        val stopped = titleTop(1)
        rule.mainClock.advanceTimeBy(500)
        assertNear(stopped, titleTop(1), slack = 1.dp, what = "the title under a resting finger")
        rule.onRoot().performTouchInput { up() }
        rule.mainClock.autoAdvance = true
    }

    // Both at once

    @Test
    fun mostlySidewaysDrag_turnsThePageWithoutScrolling() {
        show(1)
        val before = titleTop(1)
        drag(0.4f, 0.05f, steps = 20, stepMs = 50)
        assertSettledOn(2)
        assertNear(before, titleTop(1), slack = 2.dp, what = "hadith 1's title")
    }

    @Test
    fun onceThePageIsTurning_upAndDownDoesNotScroll() {
        show(1)
        val before = titleTop(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0.15f, 0f, steps = 10, stepMs = 30)
            moves(0f, -0.2f, steps = 10, stepMs = 30)
            up()
        }
        assertSettledOn(1)
        assertNear(before, titleTop(1), slack = 2.dp, what = "hadith 1's title")
    }

    // Human fingers: not straight lines

    @Test
    fun aLittleBackThenFarForward_turnsToTheNextHadith() {
        show(5)
        rule.onRoot().performTouchInput {
            down(center)
            moves(-0.05f, 0f, steps = 5, stepMs = 30)
            moves(0.45f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(6)
    }

    @Test
    fun forwardThenAllTheWayBack_staysOnTheSameHadith() {
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0.25f, 0f, steps = 10, stepMs = 30)
            moves(-0.25f, 0f, steps = 10, stepMs = 30)
            up()
        }
        assertSettledOn(1)
    }

    @Test
    fun aLittleUpThenSideways_turnsThePage() {
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0f, -0.05f, steps = 5, stepMs = 30)
            moves(0.4f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(2)
    }

    @Test
    fun aLittleDownThenSideways_turnsThePage() {
        show(5)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0f, 0.05f, steps = 5, stepMs = 30)
            moves(-0.4f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(4)
    }

    @Test
    fun curvedSideways_turnsThePage() {
        // An arc: up a little while starting sideways, down again by the end.
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0.2f, -0.06f, steps = 10, stepMs = 30)
            moves(0.2f, 0.06f, steps = 10, stepMs = 30)
            up()
        }
        assertSettledOn(2)
    }

    @Test
    fun wobblySideways_turnsThePageWithoutScrolling() {
        show(1)
        val before = titleTop(1)
        rule.onRoot().performTouchInput {
            down(center)
            // Each step drifts up or down by half its sideways length.
            val step = width * 0.02f
            repeat(20) { i -> moveBy(Offset(step, if (i % 2 == 0) step / 2 else -step / 2), 30) }
            up()
        }
        assertSettledOn(2)
        assertNear(before, titleTop(1), slack = 8.dp, what = "hadith 1's title")
    }

    @Test
    fun wobblyUp_scrollsTheTextAndKeepsThePage() {
        show(1)
        val before = titleTop(1)
        rule.onRoot().performTouchInput {
            down(center)
            // Each step drifts sideways by half its upward length.
            val step = height * 0.01f
            repeat(30) { i -> moveBy(Offset(if (i % 2 == 0) step / 2 else -step / 2, -step), 50) }
            up()
        }
        assertSettledOn(1)
        assertNear(before - heightDp() * 0.3f, titleTop(1), slack = 48.dp, what = "title after a wobbly drag up")
    }

    @Test
    fun scrollUpThenSideways_turnsThePage() {
        // A clear scroll first, then the same finger goes on sideways.
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0f, -0.2f, steps = 10, stepMs = 30)
            moves(0.4f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(2)
    }

    // Past half the width: stock turns the page there, so only the scroll keeping the finger fails these.

    @Test
    fun aLittleUpThenFarSideways_turnsThePage() {
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0f, -0.05f, steps = 5, stepMs = 30)
            moves(0.7f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(2)
    }

    @Test
    fun scrollUpThenFarSideways_turnsThePage() {
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0f, -0.2f, steps = 10, stepMs = 30)
            moves(0.7f, 0f, steps = 20, stepMs = 30)
            up()
        }
        assertSettledOn(2)
    }

    @Test
    fun swipeWhileTheTextStillGlides_turnsThePage() {
        show(1)
        rule.mainClock.autoAdvance = false
        drag(0f, -0.2f, steps = 4, stepMs = 10)
        rule.mainClock.advanceTimeBy(100)
        val gliding = titleTop(1)
        rule.mainClock.advanceTimeBy(50)
        assertTrue("the text still glides when the swipe starts", titleTop(1) < gliding)
        drag(0.7f, 0f, steps = 20, stepMs = 30)
        rule.mainClock.autoAdvance = true
        assertSettledOn(2)
    }

    // Cancelled by Android: nothing the finger did counts.

    @Test
    fun dragPastAThirdThenCancelled_staysOnTheSameHadith() {
        show(1)
        rule.onRoot().performTouchInput {
            down(center)
            moves(0.4f, 0f, steps = 20, stepMs = 30)
            cancel()
        }
        assertSettledOn(1)
    }

    @Test
    fun pressThenCancelled_doesNothing() {
        show(1)
        val before = titleTop(1)
        rule.onRoot().performTouchInput {
            down(center)
            cancel()
        }
        assertSettledOn(1)
        assertNear(before, titleTop(1), slack = 1.dp, what = "title after a cancelled press")
    }

    // The top bar moves with the text

    /** Where the bar's book name sits, even out of sight. */
    private fun barTop(n: Int = 1): Dp {
        rule.waitForIdle()
        val y = rule.onNodeWithText("Book $n").fetchSemanticsNode().positionInRoot.y
        return with(rule.density) { y.toDp() }
    }

    /** A slow drag, which leaves nothing gliding when the finger lifts. */
    private fun slowly(dy: Dp) = drag(0f, dy / heightDp(), steps = 30, stepMs = 50)

    @Test
    fun theBar_followsTheFinger_upAndDown_andStaysPartWay() {
        show(1)
        val (bar, title) = barTop() to titleTop(1)
        slowly((-50).dp)
        val moved = title - titleTop(1)
        assertTrue("scrolled $moved", moved > 20.dp && moved < 55.dp)
        assertNear(bar - moved, barTop(), slack = 1.dp, what = "the bar, moved as the text")
        slowly(70.dp)
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar, back")
    }

    @Test
    fun theBar_hides_andAScrollUpAnywhereBringsItBack() {
        show(1)
        val bar = barTop()
        slowly((-300).dp)
        rule.onNodeWithText("Book 1").assertIsNotDisplayed()
        slowly(120.dp)
        assertTrue("still down the page", titleTop(1) < 0.dp)
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar, back")
    }

    @Test
    fun theBar_hidesOnAQuickFlick_andReturnsAtTheTop() {
        show(1)
        val (bar, title) = barTop() to titleTop(1)
        drag(0f, -0.2f, steps = 4, stepMs = 10)
        rule.onNodeWithText("Book 1").assertIsNotDisplayed()
        repeat(3) { drag(0f, 0.4f, steps = 4, stepMs = 10) }
        assertNear(title, titleTop(1), slack = 1.dp, what = "the title, at the top again")
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar, back")
    }

    @Test
    fun anotherHadith_showsTheBar_alsoOneLeftPartWay() {
        show(1)
        val bar = barTop()
        slowly((-300).dp)
        drag(0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(2)
        assertNear(bar, barTop(2), slack = 1.dp, what = "the bar on the next hadith")
        slowly((-300).dp)
        drag(-0.4f, 0f, steps = 20, stepMs = 50)
        assertSettledOn(1)
        assertTrue("still down the page", titleTop(1) < 0.dp)
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar on the hadith left part way")
    }

    @Test
    fun aPageMadeShorter_showsTheBar() {
        lines = 1
        benefits = 60   // open, they make the page long; closed, it fits the screen
        show(1, open = setOf(Section.BENEFITS))
        val bar = barTop()
        slowly((-200).dp)
        rule.onNodeWithText("Book 1").assertIsNotDisplayed()
        openSections = emptySet()
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar, back")
    }

    // Taps

    @Test
    fun aTapOnTheText_leavesTheBar() {
        show(1)
        val bar = barTop()
        rule.onRoot().performTouchInput { click(center) }
        assertNear(bar, barTop(), slack = 1.dp, what = "the bar")
    }

    @Test
    fun aTapBesideTheBarsButtons_doesNotReachTheTextUnderTheBar() {
        benefits = 60   // enough to scroll their heading up to the bar
        show(1, open = setOf(Section.BENEFITS))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val heading = rule.onAllNodesWithText(context.getString(R.string.hadith_benefits_heading))[0]
        val button = rule.onNodeWithContentDescription(context.getString(R.string.common_search))
            .fetchSemanticsNode().boundsInRoot
        // the bar's lower edge: under the button (48 dp), still in the bar (64 dp)
        val edge = Offset(button.center.x, button.bottom + with(rule.density) { 4.dp.toPx() })
        heading.performScrollTo()
        // scrolled without the finger, which leaves the bar where it is
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText(heading(1))) and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, heading.fetchSemanticsNode().boundsInRoot.center.y - edge.y) }
        rule.waitForIdle()
        val bounds = heading.fetchSemanticsNode().boundsInRoot
        assertTrue("the heading $bounds is under $edge", edge.y in bounds.top..bounds.bottom)
        rule.onRoot().performTouchInput { click(edge) }
        rule.waitForIdle()
        assertEquals(emptyList<Section>(), toggled)
    }

    @Test
    fun tapOnASectionHeading_togglesItAlone() {
        show(1)
        val heading = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.hadith_benefits_heading)
        rule.onAllNodesWithText(heading)[0].performScrollTo().performTouchInput { click() }
        assertEquals(listOf(Section.BENEFITS), toggled)
    }
}
