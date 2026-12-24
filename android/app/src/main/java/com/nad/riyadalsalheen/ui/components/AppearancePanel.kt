package com.nad.riyadalsalheen.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nad.riyadalsalheen.R
import com.nad.riyadalsalheen.model.AppTheme
import com.nad.riyadalsalheen.model.TextSize
import com.nad.riyadalsalheen.ui.theme.NotoNaskhFontFamily
import com.nad.riyadalsalheen.ui.theme.palette
import kotlin.math.roundToInt

private val AppTheme.label
    get() = when (this) {
        AppTheme.LIGHT -> R.string.theme_light
        AppTheme.DARK -> R.string.theme_dark
        AppTheme.SEPIA -> R.string.theme_sepia
        AppTheme.GRUVBOX -> R.string.theme_gruvbox
        AppTheme.BLACK -> R.string.theme_black
    }

/** The text size and the theme, over the page, which changes as they are chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearancePanel(
    fontSize: Float,
    theme: AppTheme,
    onFontSize: (Float) -> Unit,
    onTheme: (AppTheme) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        scrimColor = Color.Transparent,
        contentWindowInsets = { WindowInsets() }
    ) {
        Column(
            modifier = Modifier
                .drawBandBehindNavigationButtons(WindowInsetsSides.Bottom, bandColorOverPanel())
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            PanelLabel(stringResource(R.string.common_font_size))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val label = stringResource(R.string.common_font_size)
                val steps = ((TextSize.MAX - TextSize.MIN) / TextSize.STEP).roundToInt() - 1
                val sliderState = rememberSliderState(fontSize, steps = steps, trackRange = TextSize.MIN..TextSize.MAX)
                Text(SAMPLE, fontFamily = NotoNaskhFontFamily, fontSize = 17.sp)
                Slider(
                    state = sliderState,
                    onValueChange = {
                        sliderState.value = it
                        onFontSize(it)
                    },
                    modifier = Modifier.weight(1f).semantics { contentDescription = label }
                )
                Text(SAMPLE, fontFamily = NotoNaskhFontFamily, fontSize = 30.sp)
            }

            PanelLabel(stringResource(R.string.common_theme), Modifier.padding(top = 12.dp, bottom = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppTheme.entries.forEach { choice ->
                    ThemeChoice(choice, choice == theme, { onTheme(choice) }, Modifier.weight(1f))
                }
            }
        }
    }
}

private const val SAMPLE = "أ"

@Composable
private fun PanelLabel(text: String, modifier: Modifier = Modifier) = Text(
    text = text,
    modifier = modifier,
    style = MaterialTheme.typography.titleSmall,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.onSurfaceVariant
)

/** A theme, drawn in its own colours. */
@Composable
private fun ThemeChoice(theme: AppTheme, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(theme.palette.page, shape)
                .border(
                    if (selected) 3.dp else 1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                SAMPLE,
                color = theme.palette.accent,
                fontFamily = NotoNaskhFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
        }
        Text(
            text = stringResource(theme.label),
            modifier = Modifier.padding(top = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
