package gdn.stieglitz.rapport.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.countPerApp
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.debug.KeyValue

/** Developer mode: the activity as Health Connect returned it, and the duplicates hidden behind it. */
@Composable
internal fun RawData(state: DetailState.Ready, modifier: Modifier) {
    SectionCard(stringResource(R.string.debug_raw_data), modifier) {
        rawValues(state.activity).forEach { (key, value) -> KeyValue(key, value) }
        KeyValue("heartRateSamples", state.heartRate?.size.toString())
        // Heart rate is matched by time only, so it may come from other apps than the activity
        state.heartRate?.let { samples -> countPerApp(samples) { it.sourceApp } }?.let { KeyValue("heartRateSourceApps", it) }
    }
    if (state.duplicates.isNotEmpty()) {
        SectionCard(stringResource(R.string.debug_hidden_duplicates), modifier) {
            state.duplicates.forEach { KeyValue(it.sourceApp.toString(), "${it.type} ${it.start} / ${it.end}\n${it.id}") }
        }
    }
}

/** Names and values as in the code, neither translated nor rounded. */
internal fun rawValues(activity: Activity): List<Pair<String, String>> = buildList {
    add("id" to activity.id)
    add("sourceApp" to activity.sourceApp.toString())
    add("type" to activity.type.name)
    add("sport" to activity.sport.toString())
    activity.record?.let { r ->
        add("exerciseType" to r.exerciseType.toString())
        add("recordingMethod" to r.recordingMethod.toString())
        add("device" to r.device.toString())
        add("lastModified" to r.lastModified.toString())
        add("clientRecordId" to r.clientRecordId.toString())
        add("clientRecordVersion" to r.clientRecordVersion.toString())
    }
    add("start" to activity.start.toString())
    add("end" to activity.end.toString())
    with(activity.metrics) {
        add("activeDuration" to activeDuration.toString())
        add("distanceMeters" to distanceMeters.toString())
        add("activeKcal" to activeKcal.toString())
        add("totalKcal" to totalKcal.toString())
        add("steps" to steps.toString())
        add("heartRate avg/min/max" to "$avgHeartRate/$minHeartRate/$maxHeartRate")
        add("elevationGainMeters" to elevationGainMeters.toString())
        add("avgSpeedMetersPerSecond" to avgSpeedMetersPerSecond.toString())
        add("avgPowerWatts" to avgPowerWatts.toString())
    }
    add("segments" to activity.segments.size.toString())
    activity.record?.segmentTypes?.takeIf { it.isNotEmpty() }?.let { types ->
        add("segmentType" to types.groupingBy { it }.eachCount().entries.joinToString { (type, n) -> "$type (x$n)" })
    }
    add("laps" to activity.laps.size.toString())
}
