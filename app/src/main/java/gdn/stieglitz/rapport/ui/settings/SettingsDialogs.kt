package gdn.stieglitz.rapport.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.ui.currentFmt
import kotlinx.datetime.LocalTime

internal data class Choice<T>(val value: T, val label: String, val description: String? = null)

/** One of several options; a tap picks it and closes the dialog. */
@Composable
internal fun <T> ChoiceDialog(title: String, choices: List<Choice<T>>, selected: T, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                choices.forEach { choice ->
                    val modifier = Modifier.selectable(choice.value == selected, role = Role.RadioButton) { onPick(choice.value) }
                    OptionRow(choice.label, choice.description, modifier) { RadioButton(choice.value == selected, onClick = null) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Any number of the report's figures; each tap counts at once. */
@Composable
internal fun ReportFieldsDialog(selected: Set<ReportField>, onDismiss: () -> Unit, onToggle: (ReportField, Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_report_fields)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ReportFieldChoices(selected, onToggle)
                Text(
                    stringResource(R.string.settings_report_fields_hint),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
internal fun ReportFieldChoices(selected: Set<ReportField>, onToggle: (ReportField, Boolean) -> Unit) {
    ReportField.entries.forEach { field -> CheckRow(stringResource(field.label), null, field in selected) { onToggle(field, it) } }
}

@Composable
internal fun CheckRow(label: String, description: String?, checked: Boolean, onToggle: (Boolean) -> Unit) {
    OptionRow(label, description, Modifier.toggleable(checked, role = Role.Checkbox, onValueChange = onToggle)) {
        Checkbox(checked, onCheckedChange = null)
    }
}

@Composable
internal fun DetailLevelDialog(selected: DetailLevel, onDismiss: () -> Unit, onPick: (DetailLevel) -> Unit) {
    ChoiceDialog(
        stringResource(R.string.settings_detail_level),
        DetailLevel.entries.map { Choice(it, stringResource(it.label), stringResource(it.description)) },
        selected,
        onDismiss,
        onPick,
    )
}

@Composable
internal fun OptionRow(label: String, description: String?, modifier: Modifier, control: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        control()
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun ReportNameDialog(value: String, onDismiss: () -> Unit, onApply: (String) -> Unit) {
    TextDialog(
        title = stringResource(R.string.settings_report_name),
        value = value,
        filter = { it.take(Settings.REPORT_NAME_MAX_LENGTH) },
        hint = { stringResource(R.string.settings_report_name_hint) },
        onDismiss = onDismiss,
        onApply = onApply,
    )
}

/** Empty means the default. */
@Composable
internal fun MaxHeartRateDialog(value: Int?, onDismiss: () -> Unit, onApply: (Int?) -> Unit) {
    val allowed = Settings.MAX_HEART_RATE_RANGE
    TextDialog(
        title = stringResource(R.string.settings_max_hr),
        value = value?.toString().orEmpty(),
        filter = { it.filter(Char::isDigit).take(3) },
        isValid = ::isMaxHeartRateInput,
        hint = { valid ->
            if (valid) {
                stringResource(R.string.settings_max_hr_hint)
            } else {
                stringResource(R.string.settings_max_hr_invalid, allowed.first, allowed.last)
            }
        },
        placeholder = stringResource(R.string.settings_max_hr_default, currentFmt().bpm(HeartRateZones.DEFAULT_MAX_BPM.toLong())),
        keyboardType = KeyboardType.Number,
        onDismiss = onDismiss,
        onApply = { onApply(it.toIntOrNull()) },
    )
}

internal fun isMaxHeartRateInput(text: String) = text.isEmpty() || text.toIntOrNull() in Settings.MAX_HEART_RATE_RANGE

/**
 * Nothing is stored until "Apply", so an unfinished number never counts. Only a [multiline] text is
 * also kept on back or a tap outside, as it may be long; "Cancel" discards it.
 */
@Composable
internal fun TextDialog(
    title: String,
    value: String,
    filter: (String) -> String,
    hint: @Composable (valid: Boolean) -> String,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
    isValid: (String) -> Boolean = { true },
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    /** Several lines: the enter key then starts a new one instead of applying the text. */
    multiline: Boolean = false,
) {
    var field by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val valid = isValid(field.text)
    val focus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = { if (multiline && valid && field.text != value) onApply(field.text) else onDismiss() },
        title = { Text(title) },
        text = {
            // In here, as the dialog composes its content later than this function
            LaunchedEffect(Unit) { focus.requestFocus() }
            OutlinedTextField(
                value = field,
                onValueChange = { new ->
                    val text = filter(new.text)
                    field = if (text == new.text) new else TextFieldValue(text, TextRange(text.length))
                },
                placeholder = placeholder?.let { { Text(it) } },
                supportingText = { Text(hint(valid)) },
                isError = !valid,
                singleLine = !multiline,
                minLines = if (multiline) 3 else 1,
                maxLines = if (multiline) 6 else 1,
                keyboardOptions = KeyboardOptions(
                    capitalization = if (multiline) KeyboardCapitalization.Sentences else KeyboardCapitalization.Unspecified,
                    keyboardType = keyboardType,
                    imeAction = if (multiline) ImeAction.Default else ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (valid) onApply(field.text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            TextButton(onClick = { onApply(field.text) }, enabled = valid) { Text(stringResource(R.string.action_apply)) }
        },
    )
}

/** Typed input instead of the clock face: it also fits in landscape. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeDialog(time: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time), style = MaterialTheme.typography.labelMedium) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime(state.hour, state.minute)) }, enabled = state.isInputValid) {
                Text(stringResource(R.string.action_apply))
            }
        },
    ) { TimeInput(state) }
}
