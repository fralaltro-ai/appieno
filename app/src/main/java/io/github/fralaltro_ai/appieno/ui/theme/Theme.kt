package io.github.fralaltro_ai.appieno.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Every role is set: the Material defaults are purple and would show up in chips and menus.
private val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Cream,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    inversePrimary = Orange,
    secondary = Ink,
    onSecondary = Cream,
    secondaryContainer = Color(0xFFFFE3CC),
    onSecondaryContainer = Ink,
    tertiary = Ink,
    onTertiary = Cream,
    tertiaryContainer = Color(0xFFFFE3CC),
    onTertiaryContainer = Ink,
    background = Color(0xFFFAF6EE),
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0xFFF4EEE3),
    onSurfaceVariant = Color(0xFF6B625A),
    surfaceTint = Color(0xFFFFFFFF),
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    error = LightPriceColors.expensive,
    onError = Color.White,
    errorContainer = Color(0xFFFBE3DF),
    onErrorContainer = Color(0xFF5C1610),
    outline = Color(0xFF8C8276),
    outlineVariant = Color(0xFFE6DFD3),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEDE6D9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFDF9),
    surfaceContainer = Color(0xFFFAF6EE),
    surfaceContainerHigh = Color(0xFFF4EEE3),
    surfaceContainerHighest = Color(0xFFEDE6D9)
)

private val DarkColorScheme = darkColorScheme(
    primary = Orange,
    onPrimary = Ink,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    inversePrimary = Ink,
    secondary = Orange,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF4A2C14),
    onSecondaryContainer = Cream,
    tertiary = Orange,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF4A2C14),
    onTertiaryContainer = Cream,
    background = Color(0xFF141110),
    onBackground = Cream,
    surface = Color(0xFF1F1B18),
    onSurface = Cream,
    surfaceVariant = Color(0xFF2A2521),
    onSurfaceVariant = Color(0xFFB5AAA0),
    surfaceTint = Color(0xFF1F1B18),
    inverseSurface = Cream,
    inverseOnSurface = Ink,
    error = DarkPriceColors.expensive,
    onError = Ink,
    errorContainer = Color(0xFF5C1F18),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = Color(0xFF8F857B),
    outlineVariant = Color(0xFF38312C),
    surfaceBright = Color(0xFF352F2A),
    surfaceDim = Color(0xFF141110),
    surfaceContainerLowest = Color(0xFF1F1B18),
    surfaceContainerLow = Color(0xFF1F1B18),
    surfaceContainer = Color(0xFF1F1B18),
    surfaceContainerHigh = Color(0xFF2A2521),
    surfaceContainerHighest = Color(0xFF352F2A)
)

private val ApPienoShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ApPienoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalPriceColors provides if (darkTheme) DarkPriceColors else LightPriceColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            shapes = ApPienoShapes,
            typography = ApPienoTypography,
            content = content
        )
    }
}
