package io.github.fralaltro_ai.appieno.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AboutLegalScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Indietro")
            }
            Text("Informazioni, Privacy e Licenze", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(12.dp))
        LegalCard(
            title = "Fonte Dati Ufficiale (IODL 2.0)",
            body = "Ministero delle Imprese e del Made in Italy – Osservaprezzi Carburanti, licenza IODL 2.0.\n\n" +
                "ApPieno è un'app indipendente e non affiliata al Ministero. I prezzi del rilevamento delle 8:00 possono subire scostamenti infragiornalieri presso il singolo impianto."
        )
        LegalCard(
            title = "Mappe, Geocoding e Percorsi",
            body = "• Mappa: © OpenStreetMap contributors (licenza ODbL).\n" +
                "• Tile vettoriali: OpenFreeMap (utilizzo fair use, nessun download massivo).\n" +
                "• Geocoding opzionale: Photon / Komoot, invocato solo su richiesta esplicita dell'utente.\n" +
                "• Calcolo percorso opzionale: OSRM public server (router.project-osrm.org, dati OpenStreetMap, zero API key), invocato solo su azione esplicita \"Percorso\". In modalità offline usa un corridoio stimato in linea d'aria."
        )
        LegalCard(
            title = "Privacy-by-Design",
            body = "Zero account, zero backend proprietario, zero analytics, zero pubblicità, zero Google Play Services.\n\n" +
                "La posizione GPS è elaborata solo sul dispositivo tramite LocationManager nativo Android e non viene mai inviata a server di terze parti. " +
                "L'unico traffico di rete riguarda il download dei CSV MIMIT, le tile OpenFreeMap e (solo su azione esplicita) la verifica live tramite idImpianto, la ricerca Photon o il calcolo percorso OSRM."
        )
        LegalCard(
            title = "Proprietà Intellettuale & Marchi",
            body = "Nessun logo ufficiale di compagnie petrolifere è incluso nell'app. I badge colorati usano monogrammi geometrici open-source-safe; i nomi delle bandiere provengono a scopo descrittivo dai dataset pubblici MIMIT."
        )
        LegalCard(
            title = "Licenza Open Source",
            body = "ApPieno è software libero distribuito sotto licenza GNU General Public License v3.0 (GPL-3.0). " +
                "Principali librerie: Jetpack Compose, AndroidX, Room, DataStore, WorkManager, OkHttp (Apache-2.0) e MapLibre Native Android (BSD-2-Clause)."
        )
    }
}

@Composable
private fun LegalCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
