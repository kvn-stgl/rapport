package gdn.stieglitz.rapport.ui.detail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.domain.day
import gdn.stieglitz.rapport.domain.exerciseSummaries
import gdn.stieglitz.rapport.report.TypePalette
import gdn.stieglitz.rapport.ui.AppNames
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.charts.HeartRateChart
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.icon
import gdn.stieglitz.rapport.ui.label
import gdn.stieglitz.rapport.ui.motion.rememberEntrance
import gdn.stieglitz.rapport.ui.motion.revealFromStart
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.flow.update

@Composable
fun DetailScreen(activityId: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val container = (LocalContext.current.applicationContext as RapportApp).container
    val vm: DetailViewModel = viewModel(key = activityId) {
        DetailViewModel(activityId, container.lastLoaded, container.source, container.settings, container.zone())
    }
    val state by vm.state.collectAsStateWithLifecycle()
    val excluded by container.excluded.collectAsStateWithLifecycle()
    when (val s = state) {
        DetailState.Missing -> LaunchedEffect(Unit) { onBack() }

        is DetailState.Ready -> DetailContent(
            s,
            onBack,
            modifier,
            included = !excluded.contains(s.activity, s.duplicates),
            onSetIncluded = { on -> container.excluded.update { it.set(s.activity, on, s.duplicates) } },
        )
    }
}

/** Stateless content, so screenshot tests can render it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    state: DetailState.Ready,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** False when the activity is left out of reports. */
    included: Boolean = true,
    onSetIncluded: (Boolean) -> Unit = {},
) {
    val fmt = currentFmt()
    val activity = state.activity
    val title = activity.title ?: stringResource(activity.type.label)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val width = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            Header(activity, state, fmt, width)
            Metrics(activity, fmt, width)
            HeartRateSection(state, fmt, width)
            InReports(included, onSetIncluded, width)
            Exercises(activity, fmt, width)
            if (activity.laps.isNotEmpty()) {
                SectionCard(stringResource(R.string.detail_laps), width) {
                    activity.laps.forEachIndexed { i, lap ->
                        DetailRow(
                            stringResource(R.string.detail_lap_number, i + 1),
                            listOfNotNull(fmt.duration(lap.end - lap.start), lap.lengthMeters?.let(fmt::distance))
                                .joinToString(stringResource(R.string.list_separator)),
                        )
                    }
                }
            }
            activity.notes?.let { notes ->
                SectionCard(stringResource(R.string.detail_notes), width) { Text(notes, style = MaterialTheme.typography.bodyMedium) }
            }
            if (state.developerMode) RawData(state, width)
        }
    }
}

@Composable
private fun Header(activity: Activity, state: DetailState.Ready, fmt: Fmt, modifier: Modifier) {
    val context = LocalContext.current
    val appNames = remember(context) { AppNames(context.packageManager) }
    val color = Color(TypePalette.argb(activity.type))
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    // A wash of the type color with rings in the corner: the activity's own "cover"
    val background = Brush.linearGradient(listOf(lerp(surface, color, 0.30f), lerp(surface, color, 0.06f)))
    Box(modifier.clip(MaterialTheme.shapes.extraLarge).background(background)) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width, 0f)
            listOf(0.9f, 0.65f, 0.4f).forEachIndexed { i, r ->
                drawCircle(color.copy(alpha = 0.10f + i * 0.04f), size.height * r, center, style = Stroke(size.height * 0.06f))
            }
        }
        Row(
            Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                Icon(activity.type.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(activity.type.label), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(
                        R.string.detail_when,
                        fmt.longDay(activity.day(state.zone)),
                        fmt.time(activity.start, state.zone),
                        fmt.time(activity.end, state.zone),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                activity.sourceApp?.let {
                    Text(
                        stringResource(R.string.detail_recorded_by, appNames.nameOf(it)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InReports(included: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            Modifier.toggleable(included, role = Role.Switch, onValueChange = onChange).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.activity_include), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(if (included) R.string.detail_included else R.string.detail_left_out),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(included, onCheckedChange = null)
        }
    }
}

@Composable
private fun Metrics(activity: Activity, fmt: Fmt, modifier: Modifier) {
    val m = activity.metrics
    val items = buildList {
        add(stringResource(R.string.kpi_time) to fmt.duration(activity.duration))
        if (activity.elapsed - activity.duration >= 1.minutes) {
            add(stringResource(R.string.detail_elapsed) to fmt.duration(activity.elapsed))
        }
        m.distanceMeters?.let { add(stringResource(R.string.kpi_distance) to fmt.distance(it)) }
        m.kcal?.let { add(stringResource(R.string.kpi_calories) to fmt.kcal(it)) }
        m.avgHeartRate?.let { add(stringResource(R.string.detail_avg_hr) to fmt.bpm(it)) }
        m.maxHeartRate?.let { add(stringResource(R.string.detail_max_hr) to fmt.bpm(it)) }
        m.steps?.let { add(stringResource(R.string.data_steps) to fmt.integer(it)) }
        m.avgSpeedMetersPerSecond?.takeIf { it > 0 }?.let {
            if (activity.type.prefersPace) {
                add(stringResource(R.string.detail_pace) to fmt.pace(it))
            } else {
                add(stringResource(R.string.detail_speed) to fmt.speed(it))
            }
        }
        m.elevationGainMeters?.takeIf { it >= 1 }?.let { add(stringResource(R.string.data_elevation) to fmt.distance(it)) }
        m.avgPowerWatts?.let { add(stringResource(R.string.detail_power) to fmt.watts(it)) }
    }
    SectionCard(null, modifier) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            maxItemsInEachRow = 3,
        ) {
            items.forEach { (label, value) ->
                Column(Modifier.widthIn(min = 88.dp)) {
                    Text(value, style = MaterialTheme.typography.titleLarge)
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** On foot, pace (min/km) is the familiar measure; elsewhere speed. */
private val ActivityType.prefersPace: Boolean
    get() = this in setOf(ActivityType.RUNNING, ActivityType.WALKING, ActivityType.HIKING, ActivityType.WHEELCHAIR)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HeartRateSection(state: DetailState.Ready, fmt: Fmt, modifier: Modifier) {
    if (!state.heartRateAllowed) return
    val samples = state.heartRate
    if (samples != null && samples.isEmpty()) return
    SectionCard(stringResource(R.string.detail_heart_rate), modifier) {
        if (samples == null) {
            Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) { LoadingIndicator() }
            return@SectionCard
        }
        val activity = state.activity
        val reveal = rememberEntrance(samples, durationMillis = 1400)
        HeartRateChart(
            samples,
            activity.start,
            activity.end,
            state.maxHeartRate,
            description = stringResource(
                R.string.detail_hr_chart_description,
                fmt.bpm(activity.metrics.avgHeartRate ?: samples.map { it.bpm }.average().toLong()),
                fmt.bpm(activity.metrics.maxHeartRate ?: samples.maxOf { it.bpm }.toLong()),
            ),
            modifier = Modifier.revealFromStart { reveal.value },
        )
        HorizontalDivider()
        val zones = remember(samples, state.maxHeartRate) { HeartRateZones.timeInZones(samples, state.maxHeartRate) }
        val total = zones.fold(Duration.ZERO, Duration::plus)
        val bounds = HeartRateZones.lowerBpm(state.maxHeartRate)
        for (zone in HeartRateZones.COUNT downTo 1) {
            val share = if (total.isPositive()) (zones[zone] / total).toFloat() else 0f
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    stringResource(R.string.detail_zone, zone),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.widthIn(min = 64.dp),
                )
                Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    Box(
                        Modifier.fillMaxWidth(
                            share * reveal.value,
                        ).height(10.dp).clip(CircleShape).background(Color(TypePalette.zones[zone])),
                    )
                }
                Text(fmt.duration(zones[zone]), style = MaterialTheme.typography.labelMedium, modifier = Modifier.widthIn(min = 64.dp))
            }
        }
        Text(
            stringResource(R.string.detail_zones_basis, state.maxHeartRate, bounds.first()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Exercises(activity: Activity, fmt: Fmt, modifier: Modifier) {
    val exercises = remember(activity) { exerciseSummaries(activity.segments) }
    if (exercises.isEmpty()) return
    SectionCard(stringResource(R.string.detail_exercises), modifier) {
        exercises.forEach { e ->
            val parts = buildList {
                add(pluralStringResource(R.plurals.sets, e.sets, e.sets))
                if (e.repetitions > 0) add(pluralStringResource(R.plurals.repetitions, e.repetitions, e.repetitions))
                add(fmt.duration(e.duration))
            }
            DetailRow(
                e.exercise?.let {
                    stringResource(it.label)
                } ?: stringResource(R.string.detail_unnamed_exercise),
                parts.joinToString(stringResource(R.string.list_separator)),
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
