package gdn.stieglitz.rapport.domain

import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlin.time.DurationUnit
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus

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
)

/** Compares two summaries; null when nothing was recorded [before], as there is nothing to compare with. */
fun PeriodSummary.comparedWith(before: PeriodSummary): PeriodComparison? {
    if (before.count == 0) return null
    return PeriodComparison(
        previous = before.range,
        count = count - before.count,
        durationPercent = percentChange(before.totalDuration.toDouble(DurationUnit.SECONDS), totalDuration.toDouble(DurationUnit.SECONDS)),
        distancePercent = percentChange(before.totalDistanceMeters, totalDistanceMeters),
        kcalPercent = percentChange(before.totalKcal, totalKcal),
    )
}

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
 * Reads the summary of an earlier period to compare with, or null when there is none to trust.
 * The comparison is an extra: if it cannot be read, the overview and the report go on without it.
 */
suspend fun loadPrevious(
    source: ActivitySource,
    previous: DateRange,
    access: SourceAccess,
    today: LocalDate,
    zone: TimeZone,
): PeriodSummary? {
    // Without access to the history the older days may be missing, which would look like progress
    if (access.historyLimited && previous.start < today.minus(DatePeriod(days = 30))) return null
    return try {
        val (from, to) = previous.toInstants(zone)
        summarize(deduplicate(source.activities(from, to)), previous, zone)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}
