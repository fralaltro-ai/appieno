package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle

/** Fuel price with tabular numerals and a smaller raised third decimal, as on station signs. */
@Composable
fun PriceText(
    price: Double,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.headlineSmall
) {
    val formatted = Formatters.price(price, appLocale())
    val text = buildAnnotatedString {
        append(formatted.dropLast(1))
        withStyle(SpanStyle(fontSize = style.fontSize * 0.62f, baselineShift = BaselineShift(0.28f))) {
            append(formatted.last())
        }
        withStyle(SpanStyle(fontSize = style.fontSize * 0.6f, fontWeight = FontWeight.Medium)) {
            append("\u00A0€")
        }
    }
    Text(
        text = text,
        color = color,
        style = style.copy(fontFeatureSettings = "tnum"),
        maxLines = 1,
        modifier = modifier
    )
}
