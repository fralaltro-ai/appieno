package io.github.fralaltro_ai.appieno.ui.explore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.domain.model.GeocodingResult
import io.github.fralaltro_ai.appieno.domain.model.Station
import io.github.fralaltro_ai.appieno.ui.theme.PriceExpensive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePlannerSheet(
    originLabel: String,
    destQuery: String,
    corridorKm: Double,
    localResults: List<Station>,
    photonResults: List<GeocodingResult>,
    isPhotonSearching: Boolean,
    photonError: String?,
    isCalculatingRoute: Boolean,
    routeError: String?,
    onQueryChange: (String) -> Unit,
    onCorridorChange: (Double) -> Unit,
    onSearchPhoton: () -> Unit,
    onSelectDestination: (lat: Double, lon: Double, label: String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Trova sul percorso",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Partenza: $originLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = destQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Destinazione (comune, via o impianto)", maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (destQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Pulisci")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))
            Text(
                text = "Deviazione massima dal percorso",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                listOf(1.0, 2.0, 5.0).forEach { km ->
                    val label = "${km.toInt()} km"
                    FilterChip(
                        selected = corridorKm == km,
                        onClick = { onCorridorChange(km) },
                        label = { Text(label) }
                    )
                }
            }

            if (isCalculatingRoute) {
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Calcolo percorso in corso...", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (routeError != null) {
                Text(
                    text = routeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = PriceExpensive,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (destQuery.trim().length >= 2) {
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    if (localResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "Impianti locali (${localResults.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        items(localResults, key = { it.idImpianto }) { station ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isCalculatingRoute) {
                                        onSelectDestination(
                                            station.lat,
                                            station.lon,
                                            station.comune.ifBlank { station.displayName }
                                        )
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(station.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    station.fullAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            HorizontalDivider()
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onSearchPhoton,
                            enabled = !isPhotonSearching && !isCalculatingRoute,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (isPhotonSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text("Ricerca su OpenStreetMap...")
                            } else {
                                Text("Cerca destinazione su OpenStreetMap (Photon)")
                            }
                        }
                        if (photonError != null) {
                            Text(
                                text = photonError,
                                style = MaterialTheme.typography.bodySmall,
                                color = PriceExpensive,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    if (photonResults.isNotEmpty()) {
                        item {
                            Text(
                                text = "Risultati OpenStreetMap (Photon)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                            )
                        }
                        items(photonResults) { res ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !isCalculatingRoute) {
                                        onSelectDestination(res.lat, res.lon, res.displayName)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(res.displayName, style = MaterialTheme.typography.titleSmall)
                                if (res.subtitle.isNotBlank()) {
                                    Text(
                                        res.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Calcolo percorso gratuito tramite OSRM (OpenStreetMap), senza chiavi API. Offline usa corridoio in linea d'aria.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
