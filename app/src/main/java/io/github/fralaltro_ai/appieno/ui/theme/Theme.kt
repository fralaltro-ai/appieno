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
// primaryContainer is the orange of the one main action of a screen, secondaryContainer marks a selection.
internal val LightColorScheme = lightColorScheme(
    primary = Ink,
    onPrimary = Cream,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    inversePrimary = Orange,
    secondary = Ink,
    onSecondary = Cream,
    secondaryContainer = Ink,
    onSecondaryContainer = Cream,
    tertiary = Ink,
    onTertiary = Cream,
    tertiaryContainer = Color(0xFFE4E1DB),
    onTertiaryContainer = Ink,
    background = Color(0xFFF5F4F1),
    onBackground = Ink,
    surface = Color(0xFFFFFFFF),
    onSurface = Ink,
    surfaceVariant = Color(0xFFE9E6E0),
    onSurfaceVariant = Color(0xFF5C5650),
    surfaceTint = Color(0xFFFFFFFF),
    inverseSurface = Ink,
    inverseOnSurface = Cream,
    error = LightPriceColors.expensive,
    onError = Color.White,
    errorContainer = Color(0xFFFBE3DF),
    onErrorContainer = Color(0xFF5C1610),
    outline = Color(0xFF7A736B),
    outlineVariant = Color(0xFFDDD9D2),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE4E1DB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAF9F7),
    surfaceContainer = Color(0xFFF0EEEA),
    surfaceContainerHigh = Color(0xFFE9E6E0),
    surfaceContainerHighest = Color(0xFFE4E1DB)
)

internal val DarkColorScheme = darkColorScheme(
    primary = Cream,
    onPrimary = Ink,
    primaryContainer = Orange,
    onPrimaryContainer = Ink,
    inversePrimary = Ink,
    secondary = Cream,
    onSecondary = Ink,
    secondaryContainer = Cream,
    onSecondaryContainer = Ink,
    tertiary = Cream,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF2F2A26),
    onTertiaryContainer = Cream,
    background = Color(0xFF12100E),
    onBackground = Cream,
    surface = Color(0xFF1E1A17),
    onSurface = Cream,
    surfaceVariant = Color(0xFF28231F),
    onSurfaceVariant = Color(0xFFC2B8AD),
    surfaceTint = Color(0xFF1E1A17),
    inverseSurface = Cream,
    inverseOnSurface = Ink,
    error = DarkPriceColors.expensive,
    onError = Ink,
    errorContainer = Color(0xFF5C1F18),
    onErrorContainer = Color(0xFFFFDAD4),
    outline = Color(0xFF968C81),
    outlineVariant = Color(0xFF3A342F),
    surfaceBright = Color(0xFF2F2A26),
    surfaceDim = Color(0xFF12100E),
    surfaceContainerLowest = Color(0xFF181412),
    surfaceContainerLow = Color(0xFF1E1A17),
    surfaceContainer = Color(0xFF231E1B),
    surfaceContainerHigh = Color(0xFF28231F),
    surfaceContainerHighest = Color(0xFF2F2A26)
)

// Tags 8, fields and chips 12, cards 16, sheets and dialogs 28. Buttons and selectors are pills.
private val ApPienoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ApPienoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalPriceColors provides if (darkTheme) DarkPriceColors else LightPriceColors,
        LocalTotemColors provides if (darkTheme) DarkTotemColors else LightTotemColors
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            shapes = ApPienoShapes,
            typography = ApPienoTypography,
            content = content
        )
    }
}
