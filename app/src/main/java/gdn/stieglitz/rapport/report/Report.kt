package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.ExerciseSummary
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.PeriodComparison
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.PeriodSummary
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.comparedWith
import gdn.stieglitz.rapport.domain.exerciseSummaries
import gdn.stieglitz.rapport.domain.filtered
import gdn.stieglitz.rapport.domain.loadPrevious
import gdn.stieglitz.rapport.domain.without
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Everything a report shows, independent of the output format. Pure Kotlin (iOS later):
 * renderers only lay it out.
 */
data class Report(
    val summary: PeriodSummary,
    val level: DetailLevel,
    val zone: TimeZone,
    val generatedAt: Instant,
    /** Shown in the header; empty for none. */
    val name: String,
    /** Free text from the export screen; empty for none. */
    val comment: String,
    val filter: ActivityFilter,
    val maxHeartRate: Int,
    /** One entry per activity for [DetailLevel.DETAILED], else empty. */
    val details: List<ActivityDetail>,
    /** Heart rate could not be read for some activities (rate limit, revoked permission). */
    val heartRateIncomplete: Boolean = false,
    /** Against the period before; null when there is nothing to compare with. */
    val comparison: PeriodComparison? = null,
    /** Renderers leave out every figure that is not in here. */
    val fields: Set<ReportField> = ReportField.ALL,
    /** Weekdays in the day chart come with their date. */
    val chartDates: Boolean = false,
)

data class ActivityDetail(
    val activity: Activity,
    val heartRate: HeartRateCurve,
    /** Time per zone, index 0 = below zone 1; empty without heart rate data. */
    val zones: List<Duration>,
    val exercises: List<ExerciseSummary>,
)

/** Options chosen on the export screen. */
data class ReportOptions(
    val level: DetailLevel,
    val name: String,
    val comment: String,
    val filter: ActivityFilter,
    val maxHeartRate: Int,
    val fields: Set<ReportField> = ReportField.ALL,
    val chartDates: Boolean = false,
    /** Left out without a note in the report, which is given to others; the comparison leaves them out too. */
    val excluded: Exclusions = Exclusions.NONE,
)

/**
 * Assembles a [Report] from loaded period data. For the detailed level it reads the heart
 * rate of each activity, and then the totals of [compareWith] (null: no comparison).
 */
suspend fun buildReport(
    data: PeriodData,
    options: ReportOptions,
    source: ActivitySource,
    zone: TimeZone,
    now: Instant,
    compareWith: DateRange? = null,
): Report {
    // Like the overview: selections that do not occur in this period are dropped, so a filter
    // from another period cannot empty the report
    val all = data.summary.activities
    val filter = options.filter.restrictTo(all.map { it.type }.toSet(), all.mapNotNull { it.sourceApp }.toSet())
    val summary = data.filtered(filter, zone).without(options.excluded, zone, data.duplicates)
    var readHeartRate = OptionalData.HEART_RATE !in data.access.missingOptional
    var heartRateIncomplete = false
    val details = if (options.level == DetailLevel.DETAILED) {
        summary.activities.map { activity ->
            // Heart rate is extra: when Health Connect refuses (quota, permission revoked),
            // the report goes on without it instead of failing as a whole
            val samples: List<HeartRateSample> = if (readHeartRate) {
                try {
                    source.heartRate(activity.start, activity.end)
                } catch (_: SourceException) {
                    readHeartRate = false
                    heartRateIncomplete = true
                    emptyList()
                }
            } else {
                emptyList()
            }
            ActivityDetail(
                activity = activity,
                heartRate = HeartRateCurve.of(samples, activity.start, activity.end, options.maxHeartRate),
                zones = if (samples.isEmpty()) emptyList() else HeartRateZones.timeInZones(samples, options.maxHeartRate),
                exercises = exerciseSummaries(activity.segments),
            )
        }
    } else {
        emptyList()
    }
    // Last, because the details matter more if Health Connect's call quota runs out
    val previous = compareWith?.let { loadPrevious(source, summary.range, it, data.access, now, zone, options.excluded) }
    return Report(
        summary = summary,
        level = options.level,
        zone = zone,
        generatedAt = now,
        name = options.name.trim(),
        comment = options.comment.trim(),
        filter = filter,
        maxHeartRate = options.maxHeartRate,
        details = details,
        heartRateIncomplete = heartRateIncomplete,
        comparison = previous?.let { summary.comparedWith(it.filtered(filter, zone), now.toLocalDateTime(zone).date) },
        fields = options.fields,
        chartDates = options.chartDates,
    )
}
