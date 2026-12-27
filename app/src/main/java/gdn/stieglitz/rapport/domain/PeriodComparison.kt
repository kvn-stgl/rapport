package gdn.stieglitz.rapport.domain

import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** How the totals of a period changed against the period before. */
data class PeriodComparison(
    /** The days compared with. */
    val previous: DateRange,
    /** Difference in the number of activities; a percentage of so few would say little. */
    val count: Int,
    /** Changes in percent; null when one of the two periods has no such value. */
    val durationPercent: Int?,
    val distancePercent: Int?,
    val kcalPercent: Int?,
    /** The period is still running, so the last day of [previous] counts only up to the same time. */
    val upToSameTime: Boolean = false,
)

/** Compares two summaries; null when nothing was recorded [before], as there is nothing to compare with. */
fun PeriodSummary.comparedWith(before: PeriodSummary, today: LocalDate): PeriodComparison? {
    if (before.count == 0) return null
    // Total calories include the resting burn, so they say nothing next to active calories
    val sameCalories = calorieKinds().let { it.size == 1 && it == before.calorieKinds() }
    return PeriodComparison(
        previous = before.range,
        count = count - before.count,
        durationPercent = percentChange(before.totalDuration.toDouble(DurationUnit.SECONDS), totalDuration.toDouble(DurationUnit.SECONDS)),
        distancePercent = percentChange(before.totalDistanceMeters, totalDistanceMeters),
        kcalPercent = if (sameCalories) percentChange(before.totalKcal, totalKcal) else null,
        upToSameTime = range.endInclusive >= today,
    )
}

/** True for active, false for total calories; both when the recording apps differ. */
private fun PeriodSummary.calorieKinds(): Set<Boolean> =
    activities.filter { it.metrics.kcal != null }.map { it.metrics.activeKcal != null }.toSet()

private fun percentChange(before: Double?, now: Double?): Int? {
    if (before == null || now == null || before <= 0) return null
    return ((now - before) / before * 100).roundToInt()
}

/**
 * The days to compare [range] with: as many days, directly before it. A week that is still
 * running is compared with the same weekdays of the week before instead.
 */
fun PeriodPreset.previous(range: DateRange): DateRange {
    val back = DatePeriod(days = if (this == PeriodPreset.THIS_WEEK) 7 else range.days.size)
    return DateRange(range.start.minus(back), range.endInclusive.minus(back))
}

/**
 * Reads the summary of [previous] to compare [range] with, or null when there is none to trust.
 * While [range] is still running, only what had ended by the same time of day counts: a
 * workout still to come, or not recorded until it ends, must not look like a decline.
 *
 * The [excluded] activities do not count.
 *
 * The comparison is an extra: if it cannot be read, the overview and the report go on without it.
 */
suspend fun loadPrevious(
    source: ActivitySource,
    range: DateRange,
    previous: DateRange,
    access: SourceAccess,
    now: Instant,
    zone: TimeZone,
    excluded: Exclusions = Exclusions.NONE,
): PeriodSummary? {
    if (range.days.size > MAX_DAYS) return null
    val local = now.toLocalDateTime(zone)
    // Without access to the history the older days may be missing, which would look like progress.
    // The limit is a moment, not midnight, so the 30th day itself may be incomplete too.
    if (access.historyLimited && previous.start <= local.date.minus(DatePeriod(days = 30))) return null
    return try {
        val (from, to) = previous.toInstants(zone)
        val sameTime = local.date.minus(previous.start.daysUntil(range.start), DateTimeUnit.DAY).atTime(local.time)
            .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
        val end = minOf(to, sameTime)
        if (end <= from) return null
        val activities = groupDuplicates(source.activities(from, end))
            .filterNot { excluded.contains(it.kept, it.hidden) }
            .map { it.kept }
        // Only for a running period: in a finished one a workout may go on past midnight
        summarize(if (end < to) activities.filter { it.end <= end } else activities, previous, zone)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

/**
 * A quarter and a bit. Every activity costs a call to Health Connect, and a long period before
 * could use up the quota that the next report needs.
 */
private const val MAX_DAYS = 100
