package com.nad.riyadalsalheen.ui.components

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Draws a band behind the navigation buttons, over what passes under them, so they stand out.
 * Nothing for a gesture bar, which has no buttons. [sides]: the screen's edges this reaches.
 */
@Composable
fun Modifier.drawBandBehindNavigationButtons(sides: WindowInsetsSides, color: Color = bandColorOverPage()): Modifier {
    val buttons = WindowInsets.tappableElement.only(sides)
    val direction = LocalLayoutDirection.current
    return drawWithContent {
        drawContent()
        val left = buttons.getLeft(this, direction).toFloat()
        val right = buttons.getRight(this, direction).toFloat()
        val bottom = buttons.getBottom(this).toFloat()
        drawRect(color, Offset(0f, size.height - bottom), Size(size.width, bottom))
        drawRect(color, Offset.Zero, Size(left, size.height))
        drawRect(color, Offset(size.width - right, 0f), Size(right, size.height))
    }
}

/** The band over a menu or a panel, whose own colour is enough unless the buttons can't turn dark. */
@Composable
fun bandColorOverPanel() = if (buttonsStayWhite()) GREY_BAND else Color.Transparent

@Composable
private fun bandColorOverPage() = if (buttonsStayWhite()) GREY_BAND else MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)

private val GREY_BAND = Color(0xF2757575)

/** Android before 8 has only white buttons: too faint on a light theme. */
@Composable
private fun buttonsStayWhite() =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.O && MaterialTheme.colorScheme.surface.luminance() > 0.5f

/** For a screen's list, in a Scaffold's [padding]: it reaches the screen's foot, or the keyboard. */
@Composable
fun Modifier.fillAboveKeyboard(padding: PaddingValues): Modifier {
    val direction = LocalLayoutDirection.current
    return padding(
        top = padding.calculateTopPadding(),
        start = padding.calculateStartPadding(direction),
        end = padding.calculateEndPadding(direction)
    ).imePadding()
}

/** Inside such a list: its last row scrolls clear of the navigation bar. */
fun paddingClearOfNavigationBar(padding: PaddingValues) =
    PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp + padding.calculateBottomPadding())
