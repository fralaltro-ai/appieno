package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.ui.theme.Motion
import io.github.fralaltro_ai.appieno.ui.theme.totemColors

/** Dark panel that looks like the price sign of a station. It holds the key price of a screen. */
@Composable
fun Totem(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.totemColors
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.container,
        contentColor = colors.content,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            content = content
        )
    }
}

/** A price in large digits, with what it refers to on its left. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TotemPrice(
    title: String,
    notes: List<String>,
    price: Double,
    modifier: Modifier = Modifier,
    priceColor: Color = Color.Unspecified
) {
    val colors = MaterialTheme.totemColors
    // With very large text the price goes below its title instead of squeezing it.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            notes.forEach { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        AnimatedContent(
            targetState = price,
            transitionSpec = { fadeIn(Motion.effects()) togetherWith fadeOut(Motion.effects()) },
            label = "price"
        ) {
            PriceText(price = it, color = priceColor, style = MaterialTheme.typography.displayMedium)
        }
    }
}
