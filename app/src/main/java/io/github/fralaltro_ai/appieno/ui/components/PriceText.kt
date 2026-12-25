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

/** Fuel price with tabular numerals and a smaller raised third decimal, as on station signs. */
@Composable
fun PriceText(
    price: Double,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = 22.sp,
    showCurrency: Boolean = true,
    fontWeight: FontWeight = FontWeight.Bold
) {
    val formatted = Formatters.price(price, appLocale())

    val text = buildAnnotatedString {
        withStyle(SpanStyle(fontSize = fontSize, fontWeight = fontWeight)) {
            append(formatted.dropLast(1))
        }
        withStyle(
            SpanStyle(fontSize = fontSize * 0.62f, fontWeight = fontWeight, baselineShift = BaselineShift(0.28f))
        ) {
            append(formatted.last())
        }
        if (showCurrency) {
            withStyle(SpanStyle(fontSize = fontSize * 0.68f, fontWeight = FontWeight.Medium)) {
                append("\u00A0€")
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
