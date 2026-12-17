package gdn.stieglitz.rapport.testing

import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityMetrics
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** Synthetic test data only. Never put real health data into tests. */
val BERLIN = TimeZone.of("Europe/Berlin")

fun at(iso: String, zone: TimeZone = BERLIN): Instant = LocalDateTime.parse(iso).toInstant(zone)

fun activity(
    start: String,
    length: Duration = 45.minutes,
    type: ActivityType = ActivityType.STRENGTH,
    id: String = "$type@$start",
    metrics: ActivityMetrics = ActivityMetrics(),
    title: String? = null,
): Activity {
    val s = at(start)
    return Activity(id = id, type = type, start = s, end = s + length, title = title, metrics = metrics)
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

    override suspend fun heartRate(from: Instant, to: Instant) = heartRate.filter { it.time >= from && it.time < to }

    override suspend fun steps(from: Instant, to: Instant): Long? = if (OptionalData.STEPS in access.missingOptional) null else steps
}
