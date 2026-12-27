package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale

/**
 * Monogram of a brand, in the neutral colours of the app: no logo and no brand colour.
 * Independent stations have an outline instead of a fill.
 */
@Composable
fun BrandBadge(
    brand: String,
    isWhitePump: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val shape = MaterialTheme.shapes.small
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (isWhitePump) Modifier.border(1.dp, colors.outline, shape)
                else Modifier.background(colors.surfaceContainerHighest)
            )
            // The brand or the name is always written beside it.
            .clearAndSetSemantics {}
    ) {
        Text(
            text = if (isWhitePump) "PB" else monogram(brand),
            style = MaterialTheme.typography.labelMedium.copy(
                // It must fit the badge whatever the text size of the phone.
                fontSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
            ),
            color = colors.onSurface,
            maxLines = 1
        )
    }
}

private fun monogram(brand: String): String {
    // Whole words only: "ip" or "erg" also hide inside unrelated names.
    val words = brand.lowercase(Locale.ROOT).split(NON_WORD).filter { it.isNotEmpty() }
    fun named(vararg names: String) = names.any { it in words }
    return when {
        named("eni", "agip") -> "EN"
        named("q8", "q8easy") -> "Q8"
        named("totalerg", "total", "erg") -> "TE"
        named("ip", "api") -> "IP"
        named("esso") -> "ES"
        named("tamoil") -> "TM"
        named("shell") -> "SH"
        named("repsol") -> "RP"
        named("beyfin") -> "BF"
        named("enercoop", "conad", "coop") -> "CO"
        named("retitalia") -> "RI"
        else -> words.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    }
}

private val NON_WORD = Regex("[^\\p{L}\\p{N}]+")
