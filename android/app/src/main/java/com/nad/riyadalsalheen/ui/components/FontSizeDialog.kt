package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.arabic


@Composable
fun FontSizeDialog(
    fontSize: Float,
    onUpdateFontSize: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.common_font_size), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                val sliderState = rememberSliderState(fontSize, steps = 7, trackRange = 14f..30f)
                Slider(
                    state = sliderState,
                    onValueChange = {
                        sliderState.value = it
                        onUpdateFontSize(it)
                    }
                )
                Text(
                    text = stringResource(R.string.common_size, fontSize.toInt().arabic()),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_ok), style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}