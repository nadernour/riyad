package com.nad.riyadalsalheen.ui.theme

import android.graphics.Color.TRANSPARENT
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.nad.riyadalsalheen.model.AppTheme

/** A theme's five colours; the rest of its scheme is mixed from them. */
class Palette(val page: Color, val ink: Color, val soft: Color, val accent: Color, val line: Color)

val AppTheme.palette
    get() = when (this) {
        AppTheme.LIGHT -> Palette(Color(0xFFFFFFFF), Color(0xFF1B1C1E), Color(0xFF55585E), Color(0xFF0B6E69), Color(0xFFDCDEDF))
        AppTheme.DARK -> Palette(Color(0xFF16181C), Color(0xFFE4E3DF), Color(0xFFA9A8A3), Color(0xFF8FC7C0), Color(0xFF34373D))
        AppTheme.SEPIA -> Palette(Color(0xFFF4EAD5), Color(0xFF3B2A1A), Color(0xFF6A543C), Color(0xFF8C3B1E), Color(0xFFD9C8A6))
        AppTheme.GRUVBOX -> Palette(Color(0xFF282828), Color(0xFFEBDBB2), Color(0xFFBDAE93), Color(0xFFFABD2F), Color(0xFF504945))
        AppTheme.BLACK -> Palette(Color(0xFF000000), Color(0xFFD2D2D2), Color(0xFF9A9A9A), Color(0xFF8AB4E8), Color(0xFF2B2B2B))
    }

private fun colorScheme(theme: AppTheme): ColorScheme = with(theme.palette) {
    fun tint(amount: Float) = lerp(page, accent, amount)
    fun shade(amount: Float) = lerp(page, ink, amount)
    (if (theme.isDark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent,
        onPrimary = page,
        primaryContainer = tint(0.2f),
        onPrimaryContainer = ink,
        inversePrimary = page,
        secondary = soft,
        onSecondary = page,
        secondaryContainer = tint(0.15f),
        onSecondaryContainer = ink,
        tertiary = accent,
        onTertiary = page,
        tertiaryContainer = tint(0.2f),
        onTertiaryContainer = ink,
        background = page,
        onBackground = ink,
        surface = page,
        onSurface = ink,
        surfaceVariant = shade(0.08f),
        onSurfaceVariant = soft,
        surfaceTint = accent,
        inverseSurface = ink,
        inverseOnSurface = page,
        outline = soft,
        outlineVariant = line,
        surfaceBright = shade(0.04f),
        surfaceDim = shade(0.06f),
        surfaceContainerLowest = page,
        surfaceContainerLow = shade(0.02f),
        surfaceContainer = shade(0.04f),
        surfaceContainerHigh = shade(0.06f),
        surfaceContainerHighest = shade(0.08f),
    )
}

@Composable
fun RiyadalsalheenTheme(theme: AppTheme, activity: ComponentActivity? = null, content: @Composable () -> Unit) {
    // The bars' icons follow the app's theme, not the phone's
    LaunchedEffect(theme) {
        val darkScrim = 0x801B1B1B.toInt()
        activity?.enableEdgeToEdge(
            statusBarStyle = if (theme.isDark) SystemBarStyle.dark(TRANSPARENT)
            else SystemBarStyle.light(TRANSPARENT, TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(
                theme.palette.page.copy(alpha = 0.9f).toArgb(), darkScrim
            ) { theme.isDark }
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colorScheme(theme), typography = Typography) {
            Surface(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}
