package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.ui.theme.Motion

/** One choice out of a few, all in sight: fuels, tabs, distances. */
@Composable
fun <T> SegmentedSelector(
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> String
) {
    val colors = MaterialTheme.colorScheme
    // Large text does not fit in equal parts of the width: the row scrolls instead of cutting the words.
    val scrolls = LocalDensity.current.fontScale.let { it > 1.5f || it * choices.size > 5.2f }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainerHighest)
            .then(if (scrolls) Modifier.horizontalScroll(rememberScrollState()) else Modifier)
            .selectableGroup()
    ) {
        choices.forEach { choice ->
            val isSelected = choice == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) colors.secondaryContainer else Color.Transparent,
                animationSpec = Motion.effects(),
                label = "segment"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .then(if (scrolls) Modifier else Modifier.weight(1f))
                    .clip(CircleShape)
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(choice) }
                    .heightIn(min = 48.dp)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(container)
                    .heightIn(min = 40.dp)
                    .padding(horizontal = if (scrolls) 16.dp else 4.dp)
            ) {
                Text(
                    text = label(choice),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.onSecondaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
