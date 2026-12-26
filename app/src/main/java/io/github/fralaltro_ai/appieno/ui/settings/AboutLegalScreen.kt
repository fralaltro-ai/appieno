package io.github.fralaltro_ai.appieno.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R

private class Section(@StringRes val title: Int, @StringRes val body: Int, vararg val links: Pair<String, String>)

private val SECTIONS = listOf(
    Section(
        R.string.about_data_title,
        R.string.about_data_body,
        "Osservaprezzi Carburanti" to "https://carburanti.mise.gov.it/ospzSearch/home",
        "MIMIT Open Data" to "https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti",
        "IODL 2.0" to "https://www.dati.gov.it/iodl/2.0/"
    ),
    Section(
        R.string.about_privacy_title,
        R.string.about_privacy_body,
        "Privacy policy" to "$SOURCE_CODE_URL/blob/main/PRIVACY_POLICY.md"
    ),
    Section(
        R.string.about_maps_title,
        R.string.about_maps_body,
        "© OpenStreetMap contributors" to "https://www.openstreetmap.org/copyright",
        // Required by the FOSSGIS terms of use.
        "OpenStreetMap: fix the map" to "https://www.openstreetmap.org/fixthemap",
        "OpenFreeMap" to "https://openfreemap.org",
        "© OpenMapTiles" to "https://www.openmaptiles.org",
        "Photon" to "https://photon.komoot.io",
        "OSRM" to "https://project-osrm.org",
        "FOSSGIS" to "https://routing.openstreetmap.de/about.html"
    ),
    Section(R.string.about_brands_title, R.string.about_brands_body),
    Section(
        R.string.about_license_title,
        R.string.about_license_body,
        "GNU GPL 3.0" to "https://www.gnu.org/licenses/gpl-3.0.html",
        "Third-party notices" to "$SOURCE_CODE_URL/blob/main/app/src/main/assets/THIRD_PARTY_NOTICES.txt",
        "GitHub" to SOURCE_CODE_URL
    )
)

@Composable
fun AboutLegalScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
            }
            Text(
                text = stringResource(R.string.about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
        }
        SECTIONS.forEachIndexed { index, section ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = stringResource(section.title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                    .semantics { heading() }
            )
            Text(
                text = stringResource(section.body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            )
            section.links.forEach { (label, url) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.Underline),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        // A device without a browser throws: there is nothing better to do than ignore it.
                        .clickable(role = Role.Button) { runCatching { uriHandler.openUri(url) } }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}
