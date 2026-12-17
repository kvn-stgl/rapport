package gdn.stieglitz.rapport.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.WeeklyReminder
import gdn.stieglitz.rapport.ui.components.HintCard
import gdn.stieglitz.rapport.ui.currentFmt
import java.time.format.TextStyle
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaDayOfWeek

/** Switch for the weekly reminder and, while it is on, its day and time. */
@Composable
internal fun ReminderSettings(
    reminder: WeeklyReminder,
    canNotify: Boolean,
    onToggle: (Boolean) -> Unit,
    onChange: ((WeeklyReminder) -> WeeklyReminder) -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    // The whole row toggles, so the text is the switch's label for screen readers
    ListItem(
        headlineContent = { Text(stringResource(R.string.reminder_hint), style = MaterialTheme.typography.bodyMedium) },
        trailingContent = { Switch(checked = reminder.enabled, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.toggleable(value = reminder.enabled, role = Role.Switch, onValueChange = onToggle),
    )
    if (!reminder.enabled) return
    if (!canNotify) {
        HintCard(
            Icons.Outlined.NotificationsOff,
            stringResource(R.string.reminder_blocked),
            action = stringResource(R.string.reminder_allow),
            onAction = onOpenNotificationSettings,
        )
    }
    val fmt = currentFmt()
    Text(stringResource(R.string.reminder_day), style = MaterialTheme.typography.labelLarge)
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DayOfWeek.entries.forEach { day ->
            val name = day.toJavaDayOfWeek().getDisplayName(TextStyle.FULL_STANDALONE, fmt.locale)
            FilterChip(
                selected = day == reminder.day,
                onClick = { onChange { it.copy(day = day) } },
                label = {
                    Text(
                        day.toJavaDayOfWeek().getDisplayName(TextStyle.SHORT_STANDALONE, fmt.locale),
                        Modifier.semantics { contentDescription = name },
                    )
                },
            )
        }
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.reminder_time), style = MaterialTheme.typography.labelLarge)
        OutlinedButton(onClick = { picking = true }) {
            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(fmt.time(reminder.time))
        }
    }
    if (picking) {
        TimeDialog(
            reminder.time,
            onDismiss = { picking = false },
            onPick = { time ->
                picking = false
                onChange { it.copy(time = time) }
            },
        )
    }
}

/** Typed input instead of the clock face: it also fits in landscape. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(time: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time), style = MaterialTheme.typography.labelMedium) },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime(state.hour, state.minute)) }, enabled = state.isInputValid) {
                Text(stringResource(android.R.string.ok))
            }
        },
    ) { TimeInput(state) }
}
