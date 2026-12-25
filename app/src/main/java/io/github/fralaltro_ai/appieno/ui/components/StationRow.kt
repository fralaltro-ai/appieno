package io.github.fralaltro_ai.appieno.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.StationWithPrice
import io.github.fralaltro_ai.appieno.ui.theme.priceColors

/**
 * One station in a list. [compared] is false where prices are not ranked against an area, as in
 * favorites: the price is then neutral and the fuel it refers to is spelled out.
 */
@Composable
fun StationRow(
    item: StationWithPrice,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    compared: Boolean = true,
    showTotalCost: Boolean = false
) {
    val context = LocalContext.current
    val locale = appLocale()
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")

    val distance = item.distanceKm?.let { Formatters.distanceKm(it, locale) }
    val onRoute = item.routeKm?.let { stringResource(R.string.station_on_route, it.toInt(), distance.orEmpty()) }
    val details = buildList {
        if (!compared) add(item.selectedPrice.descCarburante)
        add(stringResource(serviceLabelRes(item.selectedPrice.isSelf)))
        if (distance != null && onRoute == null) add(distance)
        add(context.resources.priceAge(item.selectedPrice.updatedAtMillis))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)
    ) {
        BrandBadge(brand = item.station.bandiera, isWhitePump = item.station.isWhitePump, size = 40.dp)
        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.station.displayName(context),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.station.fullAddress,
                style = small,
                color = secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (onRoute != null) Text(text = onRoute, style = small, color = secondary)
            Text(text = details.joinToString(" · "), style = small, color = secondary)
            if (showTotalCost && item.estimatedTotalCost != null) {
                Text(
                    text = stringResource(R.string.station_total_cost, Formatters.euro(item.estimatedTotalCost, locale)),
                    style = small,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (item.selectedPrice.isSpecial || item.station.isHighway) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    if (item.selectedPrice.isSpecial) Tag(stringResource(R.string.tag_special))
                    if (item.station.isHighway) Tag(stringResource(R.string.road_highway))
                }
            }
        }

        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
            val color = if (compared) {
                MaterialTheme.priceColors[item.priceTier]
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            PriceText(price = item.selectedPrice.price, color = color, fontSize = 24.sp)
            if (compared) {
                Text(
                    text = stringResource(item.priceTier.labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    textAlign = TextAlign.End
                )
            }
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(
                    if (item.isFavorite) R.string.favorite_remove else R.string.favorite_add
                ),
                tint = if (item.isFavorite) MaterialTheme.colorScheme.error else secondary
            )
        }
    }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
