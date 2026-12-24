package com.nad.riyadalsalheen.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.nad.riyadalsalheen.R

val NotoSansFontFamily = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.noto_sans_arabic_medium, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic_bold, FontWeight.Bold)
)

/** The book's own text. Not a variable font: Android 7 ignores a variable font's weights. */
val NotoNaskhFontFamily = FontFamily(
    Font(R.font.noto_naskh_arabic, FontWeight.Normal),
    Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold)
)

private val baseline = Typography()

val Typography = Typography(
    displayLarge = baseline.displayLarge.copy(fontFamily = NotoSansFontFamily),
    displayMedium = baseline.displayMedium.copy(fontFamily = NotoSansFontFamily),
    displaySmall = baseline.displaySmall.copy(fontFamily = NotoSansFontFamily),
    headlineLarge = baseline.headlineLarge.copy(fontFamily = NotoSansFontFamily),
    headlineMedium = baseline.headlineMedium.copy(fontFamily = NotoSansFontFamily),
    headlineSmall = baseline.headlineSmall.copy(fontFamily = NotoSansFontFamily),
    titleLarge = baseline.titleLarge.copy(fontFamily = NotoSansFontFamily),
    titleMedium = baseline.titleMedium.copy(fontFamily = NotoSansFontFamily),
    titleSmall = baseline.titleSmall.copy(fontFamily = NotoSansFontFamily),
    bodyLarge = baseline.bodyLarge.copy(fontFamily = NotoSansFontFamily),
    bodyMedium = baseline.bodyMedium.copy(fontFamily = NotoSansFontFamily),
    bodySmall = baseline.bodySmall.copy(fontFamily = NotoSansFontFamily),
    labelLarge = baseline.labelLarge.copy(fontFamily = NotoSansFontFamily),
    labelMedium = baseline.labelMedium.copy(fontFamily = NotoSansFontFamily),
    labelSmall = baseline.labelSmall.copy(fontFamily = NotoSansFontFamily),
)
