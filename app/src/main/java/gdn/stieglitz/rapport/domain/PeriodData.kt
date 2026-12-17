package gdn.stieglitz.rapport.domain

import kotlinx.datetime.TimeZone

/** Everything the overview and the report need about one period. */
data class PeriodData(
    val summary: PeriodSummary,
    val access: SourceAccess,
    /**
     * True when steps were recorded in the period but no walking, running or hiking
     * activity: some apps record walks as steps only, which this app cannot show.
     */
    val stepsWithoutWalks: Boolean,
)

private val walkLike = setOf(ActivityType.WALKING, ActivityType.RUNNING, ActivityType.HIKING)

/** Reads, deduplicates and summarizes the activities of [range]. */
suspend fun loadPeriod(source: ActivitySource, range: DateRange, zone: TimeZone): PeriodData {
    val access = source.access()
    val (from, to) = range.toInstants(zone)
    val activities = deduplicate(source.activities(from, to))
    val summary = summarize(activities, range, zone)
    val stepsWithoutWalks = summary.activities.none { it.type in walkLike } &&
        OptionalData.STEPS !in access.missingOptional &&
        (source.steps(from, to) ?: 0L) > 0L
    return PeriodData(summary, access, stepsWithoutWalks)
}
