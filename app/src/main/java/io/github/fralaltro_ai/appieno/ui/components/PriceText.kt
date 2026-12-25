package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Renders fuel price in Italian format with tabular numerals and raised smaller third decimal
 * (e.g. 1,74⁹ €).
 */
@Composable
fun PriceText(
    price: Double,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 22.sp,
    showCurrency: Boolean = true,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val formatted = String.format(Locale.ITALY, "%.3f", price)
    val mainPart = if (formatted.length >= 2) formatted.dropLast(1) else formatted
    val thirdDecimal = if (formatted.length >= 2) formatted.last().toString() else ""
    val smallSize = fontSize * 0.62f

    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontSize = fontSize, fontWeight = fontWeight)) {
            append(mainPart)
        }
        if (thirdDecimal.isNotEmpty()) {
            withStyle(
                SpanStyle(
                    fontSize = smallSize,
                    fontWeight = fontWeight,
                    baselineShift = BaselineShift(0.28f)
                )
            ) {
                append(thirdDecimal)
            }
        }
        if (showCurrency) {
            withStyle(SpanStyle(fontSize = fontSize * 0.68f, fontWeight = FontWeight.Medium)) {
                append(" €")
            }
        }
    }

    Text(
        text = text,
        color = color,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        modifier = modifier
    )
}
