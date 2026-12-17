package gdn.stieglitz.rapport.ui.overview

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime

/** Chips for the period presets; "Custom" opens a date range picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodPicker(choice: PeriodChoice, today: LocalDate, onSelect: (PeriodChoice) -> Unit, modifier: Modifier = Modifier) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PeriodPreset.entries.forEach { preset ->
            val selected = choice.preset == preset
            FilterChip(
                selected = selected,
                onClick = { if (preset == PeriodPreset.CUSTOM) showPicker = true else onSelect(PeriodChoice(preset)) },
                label = { Text(stringResource(preset.label)) },
                leadingIcon = if (preset == PeriodPreset.CUSTOM) {
                    { Icon(Icons.Outlined.DateRange, contentDescription = null, modifier = Modifier.padding(0.dp)) }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(),
            )
        }
    }
    if (showPicker) {
        CustomRangeDialog(
            initial = choice.custom,
            today = today,
            onDismiss = { showPicker = false },
            onConfirm = {
                showPicker = false
                onSelect(PeriodChoice(PeriodPreset.CUSTOM, it))
            },
        )
    }
}

@get:StringRes
val PeriodPreset.label: Int
    get() = when (this) {
        PeriodPreset.THIS_WEEK -> R.string.period_this_week
        PeriodPreset.LAST_WEEK -> R.string.period_last_week
        PeriodPreset.LAST_30_DAYS -> R.string.period_last_30_days
        PeriodPreset.CUSTOM -> R.string.period_custom
    }

/** The Material date picker works in UTC milliseconds at midnight. */
private fun LocalDate.toPickerMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun Long.toPickerDate(): LocalDate = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomRangeDialog(initial: DateRange?, today: LocalDate, onDismiss: () -> Unit, onConfirm: (DateRange) -> Unit) {
    val todayMillis = today.toPickerMillis()
    val selectable = remember(todayMillis) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
        }
    }
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initial?.start?.toPickerMillis(),
        initialSelectedEndDateMillis = initial?.endInclusive?.toPickerMillis(),
        selectableDates = selectable,
    )
    val start = state.selectedStartDateMillis
    val end = state.selectedEndDateMillis ?: start
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = start != null,
                onClick = { if (start != null && end != null) onConfirm(DateRange(start.toPickerDate(), end.toPickerDate())) },
            ) { Text(stringResource(R.string.action_apply)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DateRangePicker(state = state, title = {
            Text(stringResource(R.string.period_custom_title), modifier = Modifier.padding(start = 24.dp, top = 16.dp))
        })
    }
}
