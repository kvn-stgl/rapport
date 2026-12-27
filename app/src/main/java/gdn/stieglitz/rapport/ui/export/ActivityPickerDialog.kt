package gdn.stieglitz.rapport.ui.export

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.day
import gdn.stieglitz.rapport.ui.AppNames
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.label
import gdn.stieglitz.rapport.ui.settings.OptionRow

/** The activities of the period with a check mark on those the report contains; each tap counts at once. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ActivityPickerDialog(
    state: ActivityPicker,
    excluded: Exclusions,
    onInclude: (Activity, Boolean) -> Unit,
    onIncludeAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ready = state as? ActivityPicker.Ready
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_activities)) },
        text = {
            when (state) {
                ActivityPicker.Loading -> {
                    val loading = stringResource(R.string.export_activities_loading)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.semantics { contentDescription = loading })
                    }
                }

                is ActivityPicker.Failed -> Text(stringResource(state.reason.message))

                is ActivityPicker.Ready -> if (state.activities.isEmpty()) {
                    Text(
                        stringResource(R.string.empty_period),
                    )
                } else {
                    Choices(state, excluded, onInclude)
                }
            }
        },
        dismissButton = if (ready != null && ready.activities.any { ready.isExcluded(it, excluded) }) {
            { TextButton(onClick = onIncludeAll) { Text(stringResource(R.string.export_activities_all)) } }
        } else {
            null
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

@Composable
private fun Choices(state: ActivityPicker.Ready, excluded: Exclusions, onInclude: (Activity, Boolean) -> Unit) {
    val fmt = currentFmt()
    val context = LocalContext.current
    val appNames = remember(context) { AppNames(context.packageManager) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.export_activities_hint), style = MaterialTheme.typography.bodySmall)
        // Up to a year of activities: only the visible rows are composed
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(state.activities, key = { it.id }) { activity ->
                val on = !state.isExcluded(activity, excluded)
                val description = listOfNotNull(
                    fmt.day(activity.day(state.zone)),
                    fmt.time(activity.start, state.zone),
                    fmt.duration(activity.duration),
                    activity.sourceApp?.let(appNames::nameOf),
                ).joinToString(stringResource(R.string.list_separator))
                OptionRow(
                    activity.title ?: stringResource(activity.type.label),
                    description,
                    Modifier.toggleable(on, role = Role.Checkbox) { onInclude(activity, it) },
                ) { Checkbox(on, onCheckedChange = null) }
            }
        }
    }
}
