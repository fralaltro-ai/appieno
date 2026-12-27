package io.github.fralaltro_ai.appieno.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.fralaltro_ai.appieno.R
import io.github.fralaltro_ai.appieno.ui.components.appLocale

@Composable
internal fun SettingsGroup(
    @StringRes title: Int,
    @StringRes note: Int? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp)) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() }
            )
            if (note != null) {
                Text(
                    text = stringResource(note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(shape = MaterialTheme.shapes.medium) { Column(content = content) }
    }
}

/** Title with its current value; a null [onClick] makes the row read-only. */
@Composable
internal fun SettingRow(title: String, value: String, onClick: (() -> Unit)?) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        RowTexts(title, value)
    }
}

@Composable
private fun RowTexts(title: String, value: String) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun SwitchSetting(
    @StringRes title: Int,
    @StringRes note: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) { RowTexts(stringResource(title), stringResource(note)) }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun <T> ChoiceSetting(
    @StringRes title: Int,
    choices: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    SettingRow(stringResource(title), label(selected)) { isOpen = true }
    if (!isOpen) return

    AlertDialog(
        onDismissRequest = { isOpen = false },
        title = { Text(stringResource(title), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(modifier = Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = choice == selected, role = Role.RadioButton) {
                                isOpen = false
                                if (choice != selected) onSelect(choice)
                            }
                            .heightIn(min = 48.dp)
                    ) {
                        RadioButton(selected = choice == selected, onClick = null)
                        Text(label(choice), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { isOpen = false }) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
internal fun NumberSetting(
    @StringRes title: Int,
    value: Double,
    shown: String,
    range: ClosedFloatingPointRange<Double>,
    wholeNumber: Boolean = false,
    onChange: (Double) -> Unit
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    SettingRow(stringResource(title), shown) { isOpen = true }
    if (!isOpen) return

    val pattern = if (wholeNumber) "%.0f" else "%.1f"
    val locale = appLocale()
    var text by rememberSaveable { mutableStateOf(String.format(locale, pattern, value)) }
    val typed = text.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it in range && (!wholeNumber || it % 1.0 == 0.0) }
    AlertDialog(
        onDismissRequest = { isOpen = false },
        title = { Text(stringResource(title), style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                isError = typed == null,
                supportingText = {
                    Text(stringResource(R.string.value_range, range.start.toInt(), range.endInclusive.toInt()))
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (wholeNumber) KeyboardType.Number else KeyboardType.Decimal
                )
            )
        },
        confirmButton = {
            TextButton(
                enabled = typed != null,
                onClick = {
                    isOpen = false
                    typed?.let(onChange)
                }
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = { isOpen = false }) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
