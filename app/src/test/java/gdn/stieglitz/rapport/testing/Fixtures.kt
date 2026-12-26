package gdn.stieglitz.rapport.testing

import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityMetrics
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.Exercise
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.Segment
import gdn.stieglitz.rapport.domain.SegmentKind
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant

/** Synthetic test data only. Never put real health data into tests. */
val BERLIN = TimeZoneContext.System.get("Europe/Berlin")

fun at(iso: String, zone: TimeZone = BERLIN): Instant = LocalDateTime.parse(iso).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)

fun activity(
    start: String,
    length: Duration = 45.minutes,
    type: ActivityType = ActivityType.STRENGTH,
    id: String = "$type@$start",
    metrics: ActivityMetrics = ActivityMetrics(),
    title: String? = null,
    sourceApp: String? = null,
    notes: String? = null,
): Activity {
    val s = at(start)
    return Activity(
        id = id,
        type = type,
        start = s,
        end = s + length,
        title = title,
        metrics = metrics,
        sourceApp = sourceApp,
        notes = notes,
    )
}

/** In-memory [ActivitySource] with call recording. */
class FakeActivitySource(
    var availability: SourceAvailability = SourceAvailability.AVAILABLE,
    var access: SourceAccess = SourceAccess(canReadActivities = true, missingOptional = emptySet(), historyLimited = false),
    var activities: List<Activity> = emptyList(),
    var heartRate: List<HeartRateSample> = emptyList(),
    var steps: Long? = null,
    var failWith: SourceException.Reason? = null,
    /** Thrown by the next activities() call only. */
    var throwOnce: Throwable? = null,
) : ActivitySource {
    val activityQueries = mutableListOf<Pair<Instant, Instant>>()

    override suspend fun availability() = availability

    override suspend fun access(): SourceAccess {
        failWith?.let { throw SourceException(it) }
        return access
    }

    override suspend fun activities(from: Instant, to: Instant): List<Activity> {
        failWith?.let { throw SourceException(it) }
        throwOnce?.let {
            throwOnce = null
            throw it
        }
        activityQueries += from to to
        return activities.filter { it.start >= from && it.start < to }
    }

    /** Thrown by heartRate() after this many successful calls; null for never. */
    var heartRateFailsAfter: Int? = null
    private var heartRateCalls = 0

    override suspend fun heartRate(from: Instant, to: Instant): List<HeartRateSample> {
        heartRateFailsAfter?.let { if (heartRateCalls >= it) throw SourceException(SourceException.Reason.RATE_LIMITED) }
        heartRateCalls++
        return heartRate.filter { it.time >= from && it.time < to }
    }

    override suspend fun steps(from: Instant, to: Instant): Long? = if (OptionalData.STEPS in access.missingOptional) null else steps
}

/** A plausible week (7 to 13 December 2026) for screenshots and report tests. */
fun sampleWeek(): List<Activity> = listOf(
    activity(
        "2026-12-07T18:05",
        62.minutes,
        ActivityType.STRENGTH,
        title = "Upper body",
        metrics = ActivityMetrics(activeKcal = 310.0, avgHeartRate = 112, maxHeartRate = 151),
    ).copy(sourceApp = "com.google.android.apps.fitness", segments = strengthSets(at("2026-12-07T18:10"))),
    activity(
        "2026-12-08T07:10",
        34.minutes,
        ActivityType.RUNNING,
        metrics = ActivityMetrics(
            distanceMeters = 6120.0,
            activeKcal = 402.0,
            avgHeartRate = 148,
            maxHeartRate = 171,
            avgSpeedMetersPerSecond = 3.0,
            steps = 5400,
        ),
    ).copy(sourceApp = "com.fitbit.FitbitMobile"),
    activity(
        "2026-12-09T12:30",
        48.minutes,
        ActivityType.WALKING,
        metrics = ActivityMetrics(distanceMeters = 3950.0, activeKcal = 180.0, steps = 5200, avgHeartRate = 96),
    ).copy(sourceApp = "com.fitbit.FitbitMobile"),
    activity(
        "2026-12-10T18:00",
        75.minutes,
        ActivityType.STRENGTH,
        title = "Legs",
        metrics = ActivityMetrics(activeKcal = 380.0, avgHeartRate = 118, maxHeartRate = 162),
    ).copy(sourceApp = "com.google.android.apps.fitness"),
    activity(
        "2026-12-12T09:15",
        95.minutes,
        ActivityType.CYCLING,
        metrics = ActivityMetrics(
            distanceMeters = 31800.0,
            activeKcal = 640.0,
            avgHeartRate = 131,
            maxHeartRate = 166,
            avgSpeedMetersPerSecond = 5.6,
            elevationGainMeters = 310.0,
            avgPowerWatts = 168.0,
        ),
    ).copy(sourceApp = "com.fitbit.FitbitMobile"),
    activity(
        "2026-12-13T16:00",
        55.minutes,
        ActivityType.WALKING,
        metrics = ActivityMetrics(distanceMeters = 4600.0, activeKcal = 210.0, steps = 6100),
    ).copy(sourceApp = "com.fitbit.FitbitMobile"),
)

/** The week before [sampleWeek]: one activity fewer, a bit shorter and slower. */
fun samplePreviousWeek(): List<Activity> = sampleWeek().drop(1).map {
    it.copy(
        id = "${it.id}-before",
        start = it.start - 7.days,
        end = it.end - 7.days - 6.minutes,
        metrics = it.metrics.copy(
            distanceMeters = it.metrics.distanceMeters?.times(1.04),
            activeKcal = it.metrics.activeKcal?.times(0.94),
        ),
    )
}

private fun strengthSets(start: Instant): List<Segment> {
    val plan = listOf(
        Exercise.BENCH_PRESS to 10,
        Exercise.BENCH_PRESS to 8,
        Exercise.BENCH_PRESS to 8,
        Exercise.LAT_PULL_DOWN to 12,
        Exercise.LAT_PULL_DOWN to 10,
        Exercise.SHOULDER_PRESS to 10,
    )
    return plan.flatMapIndexed { i, (exercise, reps) ->
        val s = start + (i * 4).minutes
        listOf(
            Segment(s, s + 1.minutes, SegmentKind.EXERCISE, exercise, reps),
            Segment(s + 1.minutes, s + 3.minutes, SegmentKind.REST),
        )
    }
}

/** A heart rate trace for an activity: warm-up, effort with waves, cool-down. */
fun sampleHeartRate(activity: Activity): List<HeartRateSample> {
    val total = (activity.end - activity.start).inWholeSeconds
    return (0 until total step 10).map { s ->
        val x = s.toDouble() / total
        val base = 95 + 60 * kotlin.math.sin(kotlin.math.PI * x)
        val wave = 8 * kotlin.math.sin(s / 40.0)
        HeartRateSample(activity.start + s.seconds, (base + wave).toInt())
    }
}
