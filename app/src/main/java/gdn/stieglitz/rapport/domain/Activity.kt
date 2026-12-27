package gdn.stieglitz.rapport.domain

import kotlin.time.Duration
import kotlin.time.Instant

/**
 * One recorded activity (an exercise session in Health Connect).
 *
 * Pure model without Android types, so it can move to a multiplatform module later.
 */
data class Activity(
    /** Stable id from the data source. */
    val id: String,
    val type: ActivityType,
    val start: Instant,
    val end: Instant,
    /** Title set by the recording app, if any. */
    val title: String? = null,
    val notes: String? = null,
    /** Package name (Android) or bundle id (iOS) of the app that recorded it. */
    val sourceApp: String? = null,
    val metrics: ActivityMetrics = ActivityMetrics(),
    val segments: List<Segment> = emptyList(),
    val laps: List<Lap> = emptyList(),
    /** How the data source stored it, for the developer mode. */
    val record: SourceRecord? = null,
    /** The exact sport within [type], when the source tells more than the type does. */
    val sport: Sport? = null,
) {
    /** Wall-clock time between start and end. */
    val elapsed: Duration get() = end - start

    /** Time actually exercised: the active duration when known, otherwise the elapsed time. */
    val duration: Duration get() = metrics.activeDuration ?: elapsed
}

/** Properties of the stored record as the data source reports them, not interpreted. */
data class SourceRecord(
    /** The source's own number of the activity type, before it is mapped to an [ActivityType]. */
    val exerciseType: Int,
    /** The source's own number of each segment's type. */
    val segmentTypes: List<Int>,
    val lastModified: Instant,
    /** How it was recorded, e.g. by hand. */
    val recordingMethod: Int,
    val device: String?,
    val clientRecordId: String?,
    val clientRecordVersion: Long,
)

/**
 * Values aggregated over the activity's time range. A null value means "no data", which is
 * different from zero: a gym session has no distance, a walk without a watch has no heart rate.
 */
data class ActivityMetrics(
    val activeDuration: Duration? = null,
    val distanceMeters: Double? = null,
    val activeKcal: Double? = null,
    val totalKcal: Double? = null,
    val steps: Long? = null,
    val avgHeartRate: Long? = null,
    val minHeartRate: Long? = null,
    val maxHeartRate: Long? = null,
    val elevationGainMeters: Double? = null,
    val avgSpeedMetersPerSecond: Double? = null,
    val avgPowerWatts: Double? = null,
) {
    /** Calories shown in summaries: active calories, or total calories when only those exist. */
    val kcal: Double? get() = activeKcal ?: totalKcal
}

/** A part of an activity, e.g. one set of a strength exercise, an interval or a pause. */
data class Segment(
    val start: Instant,
    val end: Instant,
    val kind: SegmentKind,
    /** Set when [kind] is [SegmentKind.EXERCISE] and the app reported which one. */
    val exercise: Exercise? = null,
    /** 0 when not reported. */
    val repetitions: Int = 0,
)

/** A lap, e.g. one pool length or one kilometer split. */
data class Lap(val start: Instant, val end: Instant, val lengthMeters: Double? = null)

/** One heart rate measurement. */
data class HeartRateSample(
    val time: Instant,
    val bpm: Int,
    /** The app that wrote it, often not the one that recorded the activity. */
    val sourceApp: String? = null,
)

/** Elapsed time minus the [SegmentKind.PAUSE] segments (clipped to the activity). Rest counts as active. */
fun activeDuration(start: Instant, end: Instant, segments: List<Segment>): Duration {
    val paused = segments.filter { it.kind == SegmentKind.PAUSE }
        .map { minOf(it.end, end) - maxOf(it.start, start) }
        .filter { it.isPositive() }
        .fold(Duration.ZERO, Duration::plus)
    return (end - start - paused).coerceAtLeast(Duration.ZERO)
}
