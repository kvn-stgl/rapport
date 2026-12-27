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
    /** Hidden duplicates by the id of the activity shown instead, for the developer mode. */
    val duplicates: Map<String, List<Activity>> = emptyMap(),
)

// Without climbing: a climb says nothing about the walks of the period
private val walkLike = setOf(ActivityType.WALKING, ActivityType.RUNNING, ActivityType.HIKING, ActivityType.WHEELCHAIR)

/** Reads, deduplicates and summarizes the activities of [range]. */
suspend fun loadPeriod(source: ActivitySource, range: DateRange, zone: TimeZone): PeriodData {
    val access = source.access()
    val (from, to) = range.toInstants(zone)
    val groups = groupDuplicates(source.activities(from, to))
    val summary = summarize(groups.map { it.kept }, range, zone)
    val stepsWithoutWalks = summary.activities.none { it.type in walkLike } &&
        OptionalData.STEPS !in access.missingOptional &&
        (source.steps(from, to) ?: 0L) > 0L
    val duplicates = groups.filter { it.hidden.isNotEmpty() }.associate { it.kept.id to it.hidden }
    return PeriodData(summary, access, stepsWithoutWalks, duplicates)
}
