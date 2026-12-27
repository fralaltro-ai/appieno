package io.github.fralaltro_ai.appieno.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.domain.model.FuelCategory
import io.github.fralaltro_ai.appieno.ui.components.PrimaryActionButton
import io.github.fralaltro_ai.appieno.ui.components.SegmentedSelector
import io.github.fralaltro_ai.appieno.ui.components.labelRes
import io.github.fralaltro_ai.appieno.ui.theme.Ink

@Composable
fun OnboardingScreen(
    onComplete: (primary: FuelCategory, secondary: FuelCategory?) -> Unit,
    onSkip: () -> Unit
) {
    var primary by rememberSaveable { mutableStateOf(FuelCategory.GPL) }
    var secondary by rememberSaveable { mutableStateOf<FuelCategory?>(FuelCategory.BENZINA) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(Ink)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                TextButton(onClick = onSkip) { Text(stringResource(R.string.onboarding_skip)) }
            }
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() }
            )

            FuelChoice(R.string.fuel_primary, FuelCategory.selectable, primary) {
                primary = it ?: primary
                if (secondary == it) secondary = null
            }
            FuelChoice(
                R.string.fuel_secondary,
                listOf(null) + FuelCategory.selectable.filter { it != primary },
                secondary
            ) { secondary = it }

            Text(
                text = stringResource(R.string.onboarding_location),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                text = stringResource(R.string.onboarding_privacy),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.safety_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PrimaryActionButton(
            text = stringResource(R.string.onboarding_start),
            onClick = { onComplete(primary, secondary) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        )
    }
}

@Composable
private fun FuelChoice(
    @StringRes title: Int,
    choices: List<FuelCategory?>,
    selected: FuelCategory?,
    onSelect: (FuelCategory?) -> Unit
) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 16.dp)
    )
    SegmentedSelector(choices = choices, selected = selected, onSelect = onSelect) { fuel ->
        stringResource(fuel?.labelRes ?: R.string.option_none)
    }
}
