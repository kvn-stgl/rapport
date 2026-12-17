package gdn.stieglitz.rapport.domain

import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** The totals of the running week as of [loadedAt]; all the home screen widget knows. */
data class WeekSnapshot(
    /** The whole week, including the days still ahead. */
    val week: DateRange,
    val count: Int,
    val duration: Duration,
    /** Null when no activity has a distance or calories. */
    val distanceMeters: Double?,
    val kcal: Double?,
    /** Active minutes of each of the seven days. */
    val minutesPerDay: List<Long>,
    val loadedAt: Instant,
)

/** Reads the week that contains [now]. */
suspend fun loadWeekSnapshot(source: ActivitySource, now: Instant, firstDayOfWeek: DayOfWeek, zone: TimeZone): WeekSnapshot {
    val start: LocalDate = startOfWeek(now.toLocalDateTime(zone).date, firstDayOfWeek)
    val week = DateRange(start, start.plus(DatePeriod(days = 6)))
    val (from, to) = week.toInstants(zone)
    val summary = summarize(deduplicate(source.activities(from, to)), week, zone)
    return WeekSnapshot(
        week = week,
        count = summary.count,
        duration = summary.totalDuration,
        distanceMeters = summary.totalDistanceMeters,
        kcal = summary.totalKcal,
        minutesPerDay = summary.days.map { it.totalDuration.inWholeMinutes },
        loadedAt = now,
    )
}
