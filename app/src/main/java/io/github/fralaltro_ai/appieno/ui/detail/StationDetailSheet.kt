package io.github.fralaltro_ai.appieno.ui.detail

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.fralaltro_ai.appieno.domain.model.LiveStationInfo
import io.github.fralaltro_ai.appieno.domain.model.StationDetail
import io.github.fralaltro_ai.appieno.ui.components.BrandBadge
import io.github.fralaltro_ai.appieno.ui.components.Formatters
import io.github.fralaltro_ai.appieno.ui.components.PriceText
import io.github.fralaltro_ai.appieno.ui.components.SmallBadge
import io.github.fralaltro_ai.appieno.ui.components.openNavigation
import io.github.fralaltro_ai.appieno.ui.theme.PriceExpensive
import io.github.fralaltro_ai.appieno.ui.theme.PriceMedium
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StationDetailSheet(
    detail: StationDetail,
    preferredNavPackage: String?,
    liveInfo: LiveStationInfo?,
    isLoadingLive: Boolean,
    liveError: String?,
    onToggleFavorite: () -> Unit,
    onCheckLive: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val station = detail.station
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        .withZone(ZoneId.of("Europe/Rome"))

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                BrandBadge(
                    brand = station.bandiera,
                    isWhitePump = station.isWhitePump,
                    size = 44.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = station.displayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = station.bandiera,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (detail.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Preferito",
                        tint = if (detail.isFavorite) PriceExpensive else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = station.fullAddress,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "Coordinate MIMIT: %.5f, %.5f", station.lat, station.lon),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (station.gestore.isNotBlank()) {
                Text(
                    text = "Gestore: ${station.gestore}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (station.isHighway) {
                SmallBadge(
                    text = "AUTOSTRADA",
                    containerColor = PriceMedium.copy(alpha = 0.16f),
                    contentColor = PriceMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val opened = context.openNavigation(
                            lat = station.lat,
                            lon = station.lon,
                            label = station.displayName,
                            preferredPackage = preferredNavPackage
                        )
                        if (!opened) {
                            Toast.makeText(context, "Nessuna app per le indicazioni", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Indicazioni")
                }

                OutlinedButton(
                    onClick = {
                        val osmLink = "https://www.openstreetmap.org/?mlat=${station.lat}&mlon=${station.lon}#map=16/${station.lat}/${station.lon}"
                        val lines = detail.prices.joinToString("\n") { p ->
                            val mode = if (p.isSelf) "Self" else "Servito"
                            "- ${p.descCarburante} ($mode): ${Formatters.formatPricePlain(p.price)} €/L"
                        }
                        val shareText = "${station.displayName}\n${station.fullAddress}\n\n$lines\n\nMappa: $osmLink"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Condividi distributore"))
                    }
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Condividi")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
            Text("Prezzi locali (MIMIT alle 8:00)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))

            val grouped = detail.prices.groupBy { it.descCarburante }
            if (grouped.isEmpty()) {
                Text(
                    text = "Nessun prezzo registrato per questo impianto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                grouped.forEach { (fuelName, rows) ->
                    val selfPrice = rows.firstOrNull { it.isSelf }
                    val servedPrice = rows.firstOrNull { !it.isSelf }
                    val latestTime = rows.maxOfOrNull { it.updatedAtMillis } ?: 0L

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fuelName, style = MaterialTheme.typography.titleSmall)
                                if (latestTime > 0L) {
                                    Text(
                                        text = dateFormatter.format(Instant.ofEpochMilli(latestTime)),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SELF", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (selfPrice != null) {
                                        PriceText(price = selfPrice.price, fontSize = 18.sp)
                                    } else {
                                        Text("—", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SERVITO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (servedPrice != null) {
                                        PriceText(price = servedPrice.price, fontSize = 18.sp)
                                    } else {
                                        Text("—", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onCheckLive,
                enabled = !isLoadingLive,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoadingLive) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Verifica live in corso...")
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Verifica scheda live MIMIT")
                }
            }
            Text(
                text = "Invia solo idImpianto (${station.idImpianto}), nessuna coordinata GPS.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (liveError != null) {
                Text(
                    text = liveError,
                    style = MaterialTheme.typography.bodySmall,
                    color = PriceExpensive,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (liveInfo != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Scheda live MIMIT",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (liveInfo.lastUpdatedText != null) {
                            Text(
                                text = "Aggiornato: ${liveInfo.lastUpdatedText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        liveInfo.prices.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${p.descCarburante} (${if (p.isSelf) "Self" else "Servito"})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                PriceText(price = p.price, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
