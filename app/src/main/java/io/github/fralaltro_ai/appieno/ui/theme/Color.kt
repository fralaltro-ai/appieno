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

/** Price levels. Every colour reaches 4.5:1 on the surfaces of its theme: see ThemeContrastTest. */
@Immutable
data class PriceColors(val cheap: Color, val medium: Color, val expensive: Color) {
    operator fun get(tier: PriceTier): Color = when (tier) {
        PriceTier.CHEAP -> cheap
        PriceTier.MEDIUM -> medium
        PriceTier.EXPENSIVE -> expensive
    }
}

val LightPriceColors = PriceColors(Color(0xFF0F7043), Color(0xFF855300), Color(0xFFB3261E))
val DarkPriceColors = PriceColors(Color(0xFF5BD69A), Color(0xFFF0B429), Color(0xFFFF9385))

internal val LocalPriceColors = staticCompositionLocalOf { LightPriceColors }

val MaterialTheme.priceColors: PriceColors
    @Composable
    @ReadOnlyComposable
    get() = LocalPriceColors.current

/** The price sign of a station: dark in both themes, so the key price looks the same everywhere. */
@Immutable
data class TotemColors(val container: Color) {
    val content: Color = Cream
    val label: Color = Color(0xFFC2B8AD)
    val cheap: Color = DarkPriceColors.cheap
}

val LightTotemColors = TotemColors(Ink)
val DarkTotemColors = TotemColors(Color(0xFF2F2A26))

internal val LocalTotemColors = staticCompositionLocalOf { LightTotemColors }

val MaterialTheme.totemColors: TotemColors
    @Composable
    @ReadOnlyComposable
    get() = LocalTotemColors.current
