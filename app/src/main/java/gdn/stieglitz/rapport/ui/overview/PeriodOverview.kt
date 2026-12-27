package gdn.stieglitz.rapport.ui.overview

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodComparison
import gdn.stieglitz.rapport.domain.PeriodSummary
import gdn.stieglitz.rapport.domain.TypeSummary
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.report.typeShares
import gdn.stieglitz.rapport.ui.AppNames
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.art.EmptyIllustration
import gdn.stieglitz.rapport.ui.charts.DayBarChart
import gdn.stieglitz.rapport.ui.charts.TypeRing
import gdn.stieglitz.rapport.ui.components.HintCard
import gdn.stieglitz.rapport.ui.components.KpiTile
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.icon
import gdn.stieglitz.rapport.ui.label
import gdn.stieglitz.rapport.ui.motion.LocalPlayedEntrances
import gdn.stieglitz.rapport.ui.motion.rememberEntrance
import gdn.stieglitz.rapport.ui.motion.rising
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus

/** Callbacks of the loaded overview, bundled to keep signatures short. */
class OverviewActions(
    val onSelectPeriod: (PeriodChoice) -> Unit,
    val onToggleType: (ActivityType) -> Unit,
    val onToggleSource: (String) -> Unit,
    val onClearFilter: () -> Unit,
    val onRefresh: () -> Unit,
    val onOpenActivity: (Activity) -> Unit,
    val onOpenHealthConnectSettings: () -> Unit,
    /** Puts an activity into reports (true) or leaves it out. */
    val onSetIncluded: (Activity, Boolean) -> Unit,
    /** Opens the export for the period and filter shown. */
    val onExport: () -> Unit,
)

/** The overview of a loaded period. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodOverview(state: OverviewState.Ready, excluded: Exclusions, actions: OverviewActions, modifier: Modifier = Modifier) {
    val fmt = currentFmt()
    val context = LocalContext.current
    val appNames = remember(context) { AppNames(context.packageManager) }
    val summary = state.summary

    PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = actions.onRefresh, modifier = modifier.fillMaxSize()) {
        val canExport = summary.count > 0
        if (canExport) {
            // Leads straight to the main task: a report of what is on screen
            ExtendedFloatingActionButton(
                onClick = actions.onExport,
                icon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                text = { Text(stringResource(R.string.overview_create_report)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).zIndex(1f),
            )
        }
        // Charts play their entrance once, not again after scrolling back to them
        val played = remember { mutableSetOf<Any>() }
        CompositionLocalProvider(LocalPlayedEntrances provides played) { OverviewList(state, excluded, actions, fmt, appNames) }
    }
}

@Composable
private fun OverviewList(state: OverviewState.Ready, excluded: Exclusions, actions: OverviewActions, fmt: Fmt, appNames: AppNames) {
    val summary = state.summary
    val leftOut = summary.activities.filter { excluded.contains(it, state.data.duplicates[it.id].orEmpty()) }.map { it.id }.toSet()
    val canExport = summary.count > 0
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Room below the last card so the button does not cover it
        contentPadding = PaddingValues(bottom = if (canExport) 96.dp else 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "header") {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(
                    stringResource(R.string.overview_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
                )
                Text(
                    fmt.range(state.range),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                PeriodPicker(state.choice, state.today, actions.onSelectPeriod, Modifier.padding(top = 8.dp))
                FilterRow(state, appNames, actions)
            }
        }
        item(key = "hints") { Hints(state, leftOut.size, actions, Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 16.dp)) }

        if (summary.count == 0) {
            item(key = "empty") { EmptyPeriod(state.filter.isActive, actions.onClearFilter) }
            return@LazyColumn
        }
        item(key = "kpis") { Kpis(summary, state.comparison, fmt, Modifier.widthIn(max = MAX_WIDTH).padding(16.dp)) }
        item(key = "chart") {
            SectionCard(stringResource(R.string.overview_per_day), Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 16.dp)) {
                val grow = rememberEntrance(summary.days, id = "bars", durationMillis = 1100)
                DayBarChart(
                    summary.days,
                    fmt,
                    progress = { grow.value },
                    description = summary.days.count { it.activities.isNotEmpty() }.let { activeDays ->
                        pluralStringResource(
                            R.plurals.overview_chart_description,
                            activeDays,
                            fmt.duration(summary.totalDuration),
                            activeDays,
                        )
                    },
                )
                Legend(summary.types.map { it.type })
            }
        }
        item(key = "types") {
            SectionCard(stringResource(R.string.overview_by_type), Modifier.widthIn(max = MAX_WIDTH).padding(16.dp)) {
                TypeRingFor(summary, fmt, Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp))
                summary.types.forEach { TypeRow(it, summary, fmt) }
            }
        }
        summary.days.asReversed().filter { it.activities.isNotEmpty() }.forEach { day ->
            item(key = "day-${day.date}") {
                Text(
                    fmt.longDay(day.date),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(
                        max = MAX_WIDTH,
                    ).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp).semantics {
                        heading()
                    },
                )
            }
            items(day.activities.asReversed(), key = { it.id }) { activity ->
                ActivityRow(
                    activity,
                    activity.id !in leftOut,
                    state,
                    fmt,
                    appNames,
                    actions,
                    Modifier.widthIn(max = MAX_WIDTH).padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

private val MAX_WIDTH = 720.dp

@Composable
private fun FilterRow(state: OverviewState.Ready, appNames: AppNames, actions: OverviewActions) {
    val types = state.availableTypes
    val sources = state.availableSources
    if (types.size < 2 && sources.size < 2) return
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (types.size >= 2) {
            types.forEach { type ->
                FilterChip(
                    selected = type in state.filter.types,
                    onClick = { actions.onToggleType(type) },
                    label = { Text(stringResource(type.label)) },
                    leadingIcon = { Icon(type.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
            }
        }
        if (sources.size >= 2) {
            sources.forEach { source ->
                FilterChip(
                    selected = source in state.filter.sources,
                    onClick = { actions.onToggleSource(source) },
                    label = { Text(appNames.nameOf(source)) },
                )
            }
        }
    }
}

@Composable
private fun Hints(state: OverviewState.Ready, leftOut: Int, actions: OverviewActions, modifier: Modifier) {
    val access = state.data.access
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.height(4.dp))
        if (access.missingOptional.isNotEmpty()) {
            HintCard(
                Icons.Outlined.Lock,
                stringResource(
                    R.string.hint_missing_permissions,
                    access.missingOptional.sortedBy {
                        it.ordinal
                    }.map { stringResource(it.label) }.joinToString(),
                ),
                action = stringResource(R.string.connect_open_settings),
                onAction = actions.onOpenHealthConnectSettings,
            )
        }
        if (access.historyLimited && state.range.start < state.today.minus(DatePeriod(days = 30))) {
            HintCard(Icons.Outlined.History, stringResource(R.string.hint_history_limited))
        }
        if (state.data.stepsWithoutWalks) {
            HintCard(Icons.AutoMirrored.Outlined.DirectionsWalk, stringResource(R.string.hint_steps_without_walks))
        }
        if (leftOut > 0) {
            HintCard(Icons.Outlined.VisibilityOff, pluralStringResource(R.plurals.overview_left_out, leftOut, leftOut))
        }
    }
}

private val OptionalData.label: Int
    get() = when (this) {
        OptionalData.HEART_RATE -> R.string.data_heart_rate
        OptionalData.DISTANCE -> R.string.data_distance
        OptionalData.CALORIES -> R.string.data_calories
        OptionalData.STEPS -> R.string.data_steps
        OptionalData.SPEED -> R.string.data_speed
        OptionalData.POWER -> R.string.data_power
        OptionalData.ELEVATION -> R.string.data_elevation
    }

@Composable
private fun Kpis(summary: PeriodSummary, comparison: PeriodComparison?, fmt: Fmt, modifier: Modifier) {
    val dash = stringResource(R.string.value_none)
    val tiles = listOf(
        Triple(pluralStringResource(R.plurals.kpi_activities, summary.count), fmt.integer(summary.count.toLong()), Icons.Outlined.Tag),
        Triple(stringResource(R.string.kpi_time), fmt.duration(summary.totalDuration), Icons.Outlined.Schedule),
        Triple(stringResource(R.string.kpi_distance), summary.totalDistanceMeters?.let(fmt::distance) ?: dash, Icons.Outlined.Route),
        Triple(stringResource(R.string.kpi_calories), summary.totalKcal?.let(fmt::kcal) ?: dash, Icons.Outlined.LocalFireDepartment),
    )
    // In the order of the tiles
    val changes = comparison?.let { c ->
        listOf(fmt.change(c.count)) + listOf(c.durationPercent, c.distancePercent, c.kcalPercent).map { it?.let(fmt::changePercent) }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (label, value, icon) ->
                    val index = tiles.indexOfFirst { it.first == label }
                    val rise = rememberEntrance(summary, id = "kpi-$index", durationMillis = 600, delayMillis = index * 70)
                    KpiTile(label, value, icon, Modifier.weight(1f).rising { rise.value }, change = changes?.get(index))
                }
            }
        }
        if (comparison != null) {
            Text(
                fmt.comparedWith(comparison),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun TypeRingFor(summary: PeriodSummary, fmt: Fmt, modifier: Modifier) {
    val shares = remember(summary) { typeShares(summary) }
    // Activities without any duration: an empty ring would only say "0 min"
    if (shares.isEmpty()) return
    val sweep = rememberEntrance(shares, id = "ring", durationMillis = 1200, delayMillis = 150)
    val description = shares.map { s ->
        "${stringResource(s.type.label)} ${stringResource(R.string.percent, fmt.decimal(s.share * 100.0, 0))}"
    }.joinToString()
    TypeRing(
        shares,
        value = fmt.duration(summary.totalDuration),
        label = stringResource(R.string.kpi_time),
        description = stringResource(R.string.overview_share_description, description),
        modifier = modifier,
        progress = { sweep.value },
    )
}

@Composable
private fun Legend(types: List<ActivityType>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        types.sortedBy { it.ordinal }.forEach { type ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(TypePalette.argb(type))))
                Text(stringResource(type.label), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun TypeRow(type: TypeSummary, summary: PeriodSummary, fmt: Fmt) {
    val share = if (summary.totalDuration.isPositive()) (type.totalDuration / summary.totalDuration).toFloat().coerceIn(0f, 1f) else 0f
    val fill = rememberEntrance(summary, id = "type-${type.type}", durationMillis = 900, delayMillis = 250)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(type.type.icon, contentDescription = null, tint = Color(TypePalette.argb(type.type)))
            // Name left, figures right; with large fonts the figures move below the name
            // instead of squeezing it into a broken word
            FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.padding(end = 12.dp)) {
                    Text(stringResource(type.type.label), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        pluralStringResource(R.plurals.activity_count, type.count, type.count),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(fmt.duration(type.totalDuration), style = MaterialTheme.typography.bodyLarge)
                    type.totalDistanceMeters?.let {
                        Text(
                            fmt.distance(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            Box(Modifier.fillMaxWidth(share * fill.value).height(6.dp).clip(CircleShape).background(Color(TypePalette.argb(type.type))))
        }
    }
}

@Composable
private fun ActivityRow(
    activity: Activity,
    included: Boolean,
    state: OverviewState.Ready,
    fmt: Fmt,
    appNames: AppNames,
    actions: OverviewActions,
    modifier: Modifier,
) {
    val color = if (included) Color(TypePalette.argb(activity.type)) else MaterialTheme.colorScheme.outline
    // A menu rather than a swipe: a swipe looks like deleting, and nothing is deleted here
    var menu by remember { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.activity_more),
                    onLongClick = { menu = true },
                    onClick = { actions.onOpenActivity(activity) },
                )
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(activity.type.icon, contentDescription = null, tint = color)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    activity.title ?: stringResource(activity.type.label),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (included) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val details = listOfNotNull(
                    fmt.time(activity.start, state.zone),
                    fmt.duration(activity.duration),
                    activity.metrics.distanceMeters?.let(fmt::distance),
                    activity.metrics.avgHeartRate?.let(fmt::bpm),
                )
                Text(
                    details.joinToString(stringResource(R.string.list_separator)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                activity.sourceApp?.let {
                    Text(appNames.nameOf(it), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                }
                if (!included) {
                    Text(
                        stringResource(R.string.activity_left_out),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            if (!included) Icon(Icons.Outlined.VisibilityOff, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (included) R.string.activity_leave_out else R.string.activity_include)) },
                leadingIcon = {
                    Icon(if (included) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, contentDescription = null)
                },
                onClick = {
                    menu = false
                    actions.onSetIncluded(activity, !included)
                },
            )
        }
    }
}

@Composable
private fun EmptyPeriod(filtered: Boolean, onClearFilter: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        EmptyIllustration(Modifier.widthIn(max = 240.dp))
        Text(stringResource(if (filtered) R.string.empty_filtered else R.string.empty_period), style = MaterialTheme.typography.bodyLarge)
        if (filtered) TextButton(onClick = onClearFilter) { Text(stringResource(R.string.action_clear_filter)) }
    }
}
