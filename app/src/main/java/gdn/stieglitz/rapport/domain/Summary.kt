package gdn.stieglitz.rapport.domain

import kotlin.time.Duration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Totals over a [DateRange], the numbers behind the overview and the report. */
data class PeriodSummary(
    val range: DateRange,
    val activities: List<Activity>,
    val count: Int,
    /** Active time; time in which two activities overlap counts once. */
    val totalDuration: Duration,
    /** Null when no activity in the period has a distance. */
    val totalDistanceMeters: Double?,
    /** Null when no activity in the period has calories. */
    val totalKcal: Double?,
    /** One entry per day of the range, including days without activities. */
    val days: List<DaySummary>,
    /** One entry per activity type that occurs, longest total duration first. */
    val types: List<TypeSummary>,
)

data class DaySummary(
    val date: LocalDate,
    val activities: List<Activity>,
    /** Duration per type on this day, for the stacked day chart. */
    val durationByType: Map<ActivityType, Duration>,
) {
    val totalDuration: Duration get() = durationByType.values.fold(Duration.ZERO, Duration::plus)
}

data class TypeSummary(val type: ActivityType, val count: Int, val totalDuration: Duration, val totalDistanceMeters: Double?)

/** The calendar day an activity belongs to: the day it started, in [zone]. */
fun Activity.day(zone: TimeZone): LocalDate = start.toLocalDateTime(zone).date

/**
 * Builds the summary of [activities] for [range]. Activities that start outside the range
 * are ignored, so callers may pass a slightly larger read window.
 */
fun summarize(activities: List<Activity>, range: DateRange, zone: TimeZone): PeriodSummary {
    val inRange = activities.filter { it.day(zone) in range }.sortedBy { it.start }
    val byDay = inRange.groupBy { it.day(zone) }

    val days = range.days.map { date ->
        val list = byDay[date].orEmpty()
        DaySummary(
            date = date,
            activities = list,
            durationByType = list.groupBy { it.type }.mapValues { (_, l) -> l.sumOf(Activity::duration) },
        )
    }
    val types = inRange.groupBy { it.type }
        .map { (type, list) ->
            TypeSummary(
                type = type,
                count = list.size,
                totalDuration = list.sumOf(Activity::duration),
                totalDistanceMeters = list.sumOfOrNull { it.metrics.distanceMeters },
            )
        }
        .sortedWith(compareByDescending<TypeSummary> { it.totalDuration }.thenBy { it.type.ordinal })

    return PeriodSummary(
        range = range,
        activities = inRange,
        count = inRange.size,
        totalDuration = (inRange.sumOf(Activity::duration) - overlapTime(inRange)).coerceAtLeast(Duration.ZERO),
        totalDistanceMeters = inRange.sumOfOrNull { it.metrics.distanceMeters },
        totalKcal = inRange.sumOfOrNull { it.metrics.kcal },
        days = days,
        types = types,
    )
}

/**
 * Time in which activities overlap, beyond the first: the sum of their elapsed times minus
 * the length of their union. Zero when nothing overlaps.
 */
internal fun overlapTime(activities: List<Activity>): Duration {
    val sorted = activities.sortedBy { it.start }
    if (sorted.isEmpty()) return Duration.ZERO
    var union = Duration.ZERO
    var currentStart = sorted.first().start
    var currentEnd = sorted.first().end
    for (a in sorted.drop(1)) {
        if (a.start > currentEnd) {
            union += currentEnd - currentStart
            currentStart = a.start
            currentEnd = a.end
        } else if (a.end > currentEnd) {
            currentEnd = a.end
        }
    }
    union += currentEnd - currentStart
    return sorted.sumOf(Activity::elapsed) - union
}

private inline fun <T> Iterable<T>.sumOf(selector: (T) -> Duration): Duration = fold(Duration.ZERO) { acc, t -> acc + selector(t) }

/** Sum of the non-null values, or null if every value is null. */
private inline fun <T> Iterable<T>.sumOfOrNull(selector: (T) -> Double?): Double? = mapNotNull(selector).takeIf { it.isNotEmpty() }?.sum()
