package io.github.fralaltro_ai.appieno.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.fralaltro_ai.appieno.domain.model.PriceTier

// Brand colours, taken from the logo. Orange on a light background is a fill, never a text colour.
val Ink = Color(0xFF1C1917)
val Cream = Color(0xFFFFF4E0)
val Orange = Color(0xFFFF7A1A)

/** Price levels. Every colour reaches 4.5:1 on the surfaces of its theme. */
@Immutable
data class PriceColors(val cheap: Color, val medium: Color, val expensive: Color) {
    operator fun get(tier: PriceTier): Color = when (tier) {
        PriceTier.CHEAP -> cheap
        PriceTier.MEDIUM -> medium
        PriceTier.EXPENSIVE -> expensive
    }
}

val LightPriceColors = PriceColors(Color(0xFF187A4B), Color(0xFF8F5A00), Color(0xFFB3372B))
val DarkPriceColors = PriceColors(Color(0xFF4CC38A), Color(0xFFF0B429), Color(0xFFFF8A7A))

internal val LocalPriceColors = staticCompositionLocalOf { LightPriceColors }

val MaterialTheme.priceColors: PriceColors
    @Composable
    @ReadOnlyComposable
    get() = LocalPriceColors.current
