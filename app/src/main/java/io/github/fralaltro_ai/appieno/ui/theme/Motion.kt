package io.github.fralaltro_ai.appieno.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/**
 * Springs of the Material 3 Expressive scheme, which material3 1.4 keeps internal.
 * With system animations turned off Compose skips them.
 */
object Motion {
    /** Movement and size of small elements. */
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)

    /** Colour and opacity: no overshoot. */
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
}
