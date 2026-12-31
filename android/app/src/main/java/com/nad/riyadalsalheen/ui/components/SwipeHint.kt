package com.nad.riyadalsalheen.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nad.riyadalsalheen.R
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

/** How long a new reader is left on the first page before the hint. */
private val HINT_AFTER = 10.seconds

/**
 * Tells a new reader, at the bottom of the screen, that a swipe turns the page. Shown when [page]
 * has been open for [HINT_AFTER], if the hint [isNeeded]; a tap or another page closes it.
 */
@Composable
fun SwipeHint(page: Int, isNeeded: () -> Boolean) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(page) {
        visible = false
        if (isNeeded()) {
            delay(HINT_AFTER)
            visible = true
        }
    }

    Box(
        Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            // the arrow moves right three times, then rests
            val arrow = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                repeat(3) {
                    arrow.animateTo(12f, tween(700))
                    arrow.animateTo(0f, tween(500))
                }
            }
            Surface(
                onClick = { visible = false },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.inverseSurface
            ) {
                Row(
                    Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.hadith_swipe_hint),
                        Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Spacer(Modifier.width(24.dp))
                    Icon(
                        ImageVector.vectorResource(R.drawable.ic_swipe_right_24),
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { translationX = arrow.value.dp.toPx() }
                    )
                }
            }
        }
    }
}
