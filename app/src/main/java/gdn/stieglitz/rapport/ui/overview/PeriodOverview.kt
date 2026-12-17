package gdn.stieglitz.rapport.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.day
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.icon
import gdn.stieglitz.rapport.ui.label
import kotlinx.datetime.TimeZone

/** The overview of a loaded period. Step 2 shows a plain list; charts follow. */
@Composable
fun PeriodOverview(
    state: OverviewState.Ready,
    @Suppress("UNUSED_PARAMETER") onSelect: (PeriodChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fmt = currentFmt()
    val summary = state.data.summary
    val zone = TimeZone.currentSystemDefault()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Text(fmt.range(state.range), style = MaterialTheme.typography.titleLarge)
            Text(
                pluralStringResource(R.plurals.activity_count, summary.count, summary.count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(summary.activities, key = { it.id }) { activity ->
            ListItem(
                leadingContent = { Icon(activity.type.icon, contentDescription = null) },
                headlineContent = { Text(activity.title ?: stringResource(activity.type.label)) },
                supportingContent = {
                    Text(
                        stringResource(
                            R.string.activity_when_duration,
                            fmt.day(activity.day(zone)),
                            fmt.time(activity.start, zone),
                            fmt.duration(activity.duration),
                        ),
                    )
                },
            )
        }
    }
}
