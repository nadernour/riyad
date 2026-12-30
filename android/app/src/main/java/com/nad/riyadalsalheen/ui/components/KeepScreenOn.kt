package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** Long enough to study or memorise a hadith without touching the phone. */
val READING_TIME = 10.minutes

/**
 * Keeps the phone's screen on for [READING_TIME] after the last touch, or after the reader comes
 * back to the screen. Then the phone's own timeout takes over, so one left open still turns off.
 */
@Composable
fun Modifier.keepScreenOnWhileReading(): Modifier {
    var touches by remember { mutableIntStateOf(0) }
    var reading by remember { mutableStateOf(true) }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()

    // Starts again when the reader comes back, and collectLatest at each touch: the wait begins anew
    LaunchedEffect(lifecycle) {
        snapshotFlow { touches }.collectLatest {
            reading = true
            delay(READING_TIME)
            reading = false
        }
    }

    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                // Initial pass: sees every touch, and leaves it to the page and the buttons
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                touches++
            }
        }
        .then(if (reading) Modifier.keepScreenOn() else Modifier)
}
