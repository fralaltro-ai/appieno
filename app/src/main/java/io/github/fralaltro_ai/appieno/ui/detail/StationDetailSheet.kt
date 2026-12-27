package io.github.fralaltro_ai.appieno.ui.detail

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.FuelPrice
import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.NetworkError
import io.github.fralaltro_ai.appieno.domain.model.StationDetail
import io.github.fralaltro_ai.appieno.domain.util.NavigationUriBuilder
import io.github.fralaltro_ai.appieno.ui.components.BrandBadge
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.PriceText
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.Tag
import io.github.fralaltro_ai.appieno.ui.components.Totem
import io.github.fralaltro_ai.appieno.ui.components.TotemPrice
import io.github.fralaltro_ai.appieno.ui.components.appLocale
import io.github.fralaltro_ai.appieno.ui.components.displayName
import io.github.fralaltro_ai.appieno.ui.components.messageRes
import io.github.fralaltro_ai.appieno.ui.components.openNavigation
import io.github.fralaltro_ai.appieno.ui.components.priceAge
import io.github.fralaltro_ai.appieno.ui.components.serviceLabelRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailSheet(
    detail: StationDetail,
    activeFuel: FuelCategory,
    preferredNavPackage: String?,
    liveInfo: LiveStationInfo?,
    isLoadingLive: Boolean,
    liveError: NetworkError?,
    onToggleFavorite: () -> Unit,
    onCheckLive: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val locale = appLocale()
    val station = detail.station
    val name = station.displayName(context)
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    val scrollState = rememberScrollState()
    // The answer to the live check appears at the bottom, usually below the visible part.
    LaunchedEffect(liveInfo, liveError) {
        if (liveInfo != null || liveError != null) scrollState.animateScrollTo(scrollState.maxValue)
    }

    // Never half open: the answer to the live check would arrive below the edge of the screen.
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 4.dp)
        ) {
            BrandBadge(brand = station.bandiera, isWhitePump = station.isWhitePump, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                Text(station.bandiera, style = MaterialTheme.typography.bodySmall, color = secondary)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
            }
        }

        val noApp = stringResource(R.string.directions_no_app)
        val address = NavigationUriBuilder.postalAddress(station)
        val openDirections = { destination: String? ->
            if (!context.openNavigation(station.lat, station.lon, name, preferredNavPackage, destination)) {
                Toast.makeText(context, noApp, Toast.LENGTH_LONG).show()
            }
        }

        // Only this part scrolls: the station's name and the actions stay in sight.
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
            val shown = detail.prices.bestFor(activeFuel)
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = station.fullAddress,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 12.dp)
                )
                if (station.gestore.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.station_operator, station.gestore),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary
                    )
                }
                if (station.isHighway) {
                    Tag(stringResource(R.string.road_highway), modifier = Modifier.padding(top = 8.dp))
                }
                if (shown != null) {
                    Totem(modifier = Modifier.padding(top = 16.dp)) {
                        TotemPrice(
                            title = shown.descCarburante,
                            notes = listOf(
                                stringResource(serviceLabelRes(shown.isSelf)),
                                resources.priceAge(shown.updatedAtMillis)
                            ),
                            price = shown.price
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.prices_reported),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .semantics { heading() }
                )
                Text(
                    text = stringResource(R.string.prices_reported_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary
                )
            }

            if (detail.prices.isEmpty()) {
                Text(
                    text = stringResource(R.string.prices_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = secondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
            // A fuel whose only price is already in the totem is not repeated.
            val others = detail.prices.groupBy { it.descCarburante }.filterValues { it != listOf(shown) }
            others.entries.forEachIndexed { index, (fuel, prices) ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FuelPriceRow(fuel, prices)
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                OutlinedButton(onClick = onCheckLive, enabled = !isLoadingLive, modifier = Modifier.fillMaxWidth()) {
                    if (isLoadingLive) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text(stringResource(R.string.live_check))
                    }
                }
                Text(
                    text = stringResource(R.string.live_check_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (liveError != null) {
                    Text(
                        text = stringResource(liveError.messageRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (liveInfo != null) {
                    Text(
                        text = liveInfo.lastUpdatedMillis
                            ?.let { stringResource(R.string.live_updated, Formatters.dateTime(it, locale)) }
                            ?: stringResource(R.string.live_title),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                    )
                    liveInfo.prices.forEach { price ->
                        Row(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = "${price.descCarburante} • ${stringResource(serviceLabelRes(price.isSelf))}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            PriceText(price = price.price, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                // Only Google Maps receives the address, and it does not know every one of them.
                if (address != null && preferredNavPackage == null) {
                    TextButton(
                        onClick = { openDirections(null) },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(stringResource(R.string.directions_coordinates))
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
        ) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (detail.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(
                        if (detail.isFavorite) R.string.favorite_remove else R.string.favorite_add
                    ),
                    tint = if (detail.isFavorite) MaterialTheme.colorScheme.error else secondary
                )
            }
            IconButton(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, shareText(context, detail))
                    context.startActivity(Intent.createChooser(send, null))
                }
            ) {
                Icon(Icons.Filled.Share, stringResource(R.string.action_share), tint = secondary)
            }
            PrimaryActionButton(
                text = stringResource(R.string.directions),
                icon = painterResource(R.drawable.ic_route),
                onClick = { openDirections(address) },
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
        }
    }
}

/** The lowest price of the chosen fuel: special blends only where there is nothing else. */
private fun List<FuelPrice>.bestFor(fuel: FuelCategory): FuelPrice? =
    filter { it.fuelCategory == fuel }.minWithOrNull(compareBy({ it.isSpecial }, { it.price }))

@Composable
private fun FuelPriceRow(fuel: String, prices: List<FuelPrice>) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(fuel, style = MaterialTheme.typography.titleSmall)
            Text(
                text = LocalResources.current.priceAge(prices.maxOf { it.updatedAtMillis }),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        prices.sortedByDescending { it.isSelf }.distinctBy { it.isSelf }.forEach { price ->
            Column(horizontalAlignment = Alignment.End) {
                PriceText(price = price.price, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = stringResource(serviceLabelRes(price.isSelf)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun shareText(context: Context, detail: StationDetail): String {
    val station = detail.station
    val prices = detail.prices.joinToString("\n") {
        val service = context.getString(serviceLabelRes(it.isSelf))
        "${it.descCarburante} ($service): ${Formatters.price(it.price, context.appLocale)} €"
    }
    val map = "https://www.openstreetmap.org/?mlat=${station.lat}&mlon=${station.lon}#map=16/${station.lat}/${station.lon}"
    return listOf("${station.displayName(context)}\n${station.fullAddress}", prices, map)
        .filter { it.isNotBlank() }
        .joinToString("\n\n")
}
