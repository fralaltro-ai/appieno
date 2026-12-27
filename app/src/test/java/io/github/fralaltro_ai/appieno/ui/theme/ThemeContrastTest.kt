package io.github.fralaltro_ai.appieno.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG 2.2: 4.5:1 for text, 3:1 for the shapes that identify a control or its state. */
class ThemeContrastTest {

    private data class Theme(
        val name: String,
        val scheme: ColorScheme,
        val prices: PriceColors,
        val totem: TotemColors
    )

    private val themes = listOf(
        Theme("light", LightColorScheme, LightPriceColors, LightTotemColors),
        Theme("dark", DarkColorScheme, DarkPriceColors, DarkTotemColors)
    )

    private fun ColorScheme.surfaces() = listOf(
        background, surface, surfaceContainerLowest, surfaceContainerLow,
        surfaceContainer, surfaceContainerHigh, surfaceContainerHighest
    )

    @Test
    fun `text is readable on every surface`() = themes.forEach { (name, scheme) ->
        scheme.surfaces().forEachIndexed { i, surface ->
            assertContrast("$name onSurface on surface $i", scheme.onSurface, surface, TEXT)
            assertContrast("$name onSurfaceVariant on surface $i", scheme.onSurfaceVariant, surface, TEXT)
        }
    }

    @Test
    fun `text is readable on filled controls`() = themes.forEach { (name, scheme) ->
        assertContrast("$name main action", scheme.onPrimaryContainer, scheme.primaryContainer, TEXT)
        assertContrast("$name selection", scheme.onSecondaryContainer, scheme.secondaryContainer, TEXT)
        assertContrast("$name primary", scheme.onPrimary, scheme.primary, TEXT)
        assertContrast("$name error", scheme.onErrorContainer, scheme.errorContainer, TEXT)
    }

    @Test
    fun `price levels are readable on the surfaces of rows and sheets`() = themes.forEach { (name, scheme, prices) ->
        listOf(scheme.background, scheme.surface, scheme.surfaceContainerLow).forEachIndexed { i, surface ->
            listOf(prices.cheap, prices.medium, prices.expensive).forEachIndexed { tier, color ->
                assertContrast("$name price $tier on surface $i", color, surface, TEXT)
            }
        }
    }

    @Test
    fun `totem is readable`() = themes.forEach { (name, _, _, totem) ->
        listOf(totem.content, totem.label, totem.cheap).forEachIndexed { i, color ->
            assertContrast("$name totem text $i", color, totem.container, TEXT)
        }
    }

    @Test
    fun `selection and outlines stand out`() = themes.forEach { (name, scheme) ->
        scheme.surfaces().forEachIndexed { i, surface ->
            assertContrast("$name selection on surface $i", scheme.secondaryContainer, surface, SHAPE)
            assertContrast("$name outline on surface $i", scheme.outline, surface, SHAPE)
        }
    }

    private fun assertContrast(what: String, first: Color, second: Color, minimum: Double) {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        val ratio = (lighter + 0.05) / (darker + 0.05)
        assertTrue("$what is %.2f:1, expected at least $minimum:1".format(ratio), ratio >= minimum)
    }

    private companion object {
        const val TEXT = 4.5
        const val SHAPE = 3.0
    }
}
