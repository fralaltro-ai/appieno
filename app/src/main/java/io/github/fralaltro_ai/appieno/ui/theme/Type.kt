package io.github.fralaltro_ai.appieno.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import io.github.fralaltro_ai.appieno.R

// Overpass descends from the lettering of road signs. One variable file, bundled with the app.
@OptIn(ExperimentalTextApi::class)
private val Overpass = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold).map {
        Font(R.font.overpass, weight = it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    }
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = Overpass,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    // Overpass has deep descenders: with the extra space above, the text looks centred in buttons and rows.
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None)
)

val ApPienoTypography = Typography(
    displayLarge = style(48, 64, FontWeight.ExtraBold),
    displayMedium = style(40, 52, FontWeight.ExtraBold),
    displaySmall = style(32, 44, FontWeight.ExtraBold),
    headlineLarge = style(28, 38, FontWeight.Bold),
    headlineMedium = style(26, 36, FontWeight.Bold),
    headlineSmall = style(24, 32, FontWeight.Bold),
    titleLarge = style(20, 28, FontWeight.Bold),
    titleMedium = style(18, 26, FontWeight.Bold),
    titleSmall = style(16, 22, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(15, 22, FontWeight.Normal),
    bodySmall = style(14, 20, FontWeight.Normal),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(14, 20, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.SemiBold)
)
