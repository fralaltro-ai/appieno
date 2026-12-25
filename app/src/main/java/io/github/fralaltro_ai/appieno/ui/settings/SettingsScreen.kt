package io.github.fralaltro_ai.appieno.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.AppContainer
import io.github.fralaltro_ai.appieno.BuildConfig
import io.github.fralaltro_ai.appieno.data.sync.DailySyncWorker
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.domain.model.UserPreferences
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    onManualSync: () -> Unit,
    isSyncing: Boolean,
    onOpenAboutLegal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by container.preferencesRepository.preferences.collectAsState(initial = UserPreferences())
    val syncInfo by container.syncRepository.observeSyncInfo().collectAsState(initial = null)

    var litersText by remember(prefs.tankLiters) { mutableStateOf(prefs.tankLiters.toString()) }
    var consumptionText by remember(prefs.consumptionKmPerL) {
        mutableStateOf(prefs.consumptionKmPerL.toString().replace('.', ','))
    }

    val navOptions = listOf(
        null to "Chiedi sempre (geo:)",
        "app.organicmaps" to "Organic Maps",
        "net.osmand" to "OsmAnd",
        "com.google.android.apps.maps" to "Google Maps",
        "com.waze" to "Waze",
        "com.generalmagic.magicearth" to "Magic Earth"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Impostazioni", style = MaterialTheme.typography.headlineSmall)

        Spacer(Modifier.height(16.dp))
        Text("Profilo carburanti", style = MaterialTheme.typography.titleSmall)
        Text("Principale", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FuelCategory.selectable.forEach { fuel ->
                FilterChip(
                    selected = prefs.primaryFuel == fuel,
                    onClick = {
                        val nextSecondary = if (prefs.secondaryFuel == fuel) null else prefs.secondaryFuel
                        scope.launch { container.preferencesRepository.setFuelProfile(fuel, nextSecondary) }
                    },
                    label = { Text(fuel.label) }
                )
            }
        }
        Text("Secondario (Bi-Fuel)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = prefs.secondaryFuel == null,
                onClick = { scope.launch { container.preferencesRepository.setFuelProfile(prefs.primaryFuel, null) } },
                label = { Text("Nessuno") }
            )
            FuelCategory.selectable
                .filter { it != prefs.primaryFuel }
                .forEach { fuel ->
                    FilterChip(
                        selected = prefs.secondaryFuel == fuel,
                        onClick = { scope.launch { container.preferencesRepository.setFuelProfile(prefs.primaryFuel, fuel) } },
                        label = { Text(fuel.label) }
                    )
                }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        Text("Calcolo \"Conviene deviare?\"", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = litersText,
                onValueChange = { raw ->
                    litersText = raw.filter { it.isDigit() }
                    val liters = litersText.toIntOrNull()
                    if (liters != null && liters in 5..150) {
                        scope.launch {
                            container.preferencesRepository.setVehicleParams(liters, prefs.consumptionKmPerL)
                        }
                    }
                },
                label = { Text("Litri pieno") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = consumptionText,
                onValueChange = { raw ->
                    consumptionText = raw
                    val cons = raw.replace(',', '.').toDoubleOrNull()
                    if (cons != null && cons in 3.0..50.0) {
                        scope.launch {
                            container.preferencesRepository.setVehicleParams(prefs.tankLiters, cons)
                        }
                    }
                },
                label = { Text("Consumo (km/L)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        Text("Dati ufficiali MIMIT", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (syncInfo != null) {
                "Estrazione: ${syncInfo?.extractionDate ?: "N/D"} · Impianti: ${syncInfo?.stationCount} · Prezzi: ${syncInfo?.priceCount}"
            } else {
                "Nessun dataset scaricato."
            },
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onManualSync,
            enabled = !isSyncing,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isSyncing) "Aggiornamento in corso..." else "Aggiorna dati ora")
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Sync giornaliero su Wi-Fi", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Aggiornamento silenzioso dopo le 08:30 (opzionale).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = prefs.dailyWifiSyncEnabled,
                onCheckedChange = { enabled ->
                    scope.launch { container.preferencesRepository.setDailyWifiSyncEnabled(enabled) }
                    DailySyncWorker.schedule(context, enabled)
                }
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
        Text("App di navigazione preferita", style = MaterialTheme.typography.titleSmall)
        Text(
            "Se l'app scelta non è installata, usa automaticamente l'intent standard geo:.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            navOptions.forEach { (pkg, label) ->
                FilterChip(
                    selected = prefs.preferredNavPackage == pkg,
                    onClick = { scope.launch { container.preferencesRepository.setPreferredNavPackage(pkg) } },
                    label = { Text(label) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Sicurezza alla guida", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Usa ApPieno esclusivamente a veicolo fermo. Le distanze mostrate sono calcolate in linea d'aria.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onOpenAboutLegal,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Informazioni, Privacy e Licenze")
        }

        Text(
            text = "ApPieno v${BuildConfig.VERSION_NAME} · GPL-3.0",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)
        )
    }
}
