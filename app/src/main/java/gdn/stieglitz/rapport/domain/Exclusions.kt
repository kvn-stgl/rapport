package gdn.stieglitz.rapport.domain

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** Single activities the user leaves out of reports. The overview still shows them. */
data class Exclusions(
    /** Start by activity id: enough to count those of a period without reading it again. */
    private val startById: Map<String, Instant> = emptyMap(),
) {
    /**
     * Also true when one of its hidden [duplicates] was excluded: which recording of a workout is
     * kept can change with the next sync, and the workout must not come back that way.
     */
    fun contains(activity: Activity, duplicates: List<Activity> = emptyList()): Boolean =
        activity.id in startById || duplicates.any { it.id in startById }

    fun exclude(activity: Activity) = Exclusions(startById + (activity.id to activity.start))

    fun include(activity: Activity, duplicates: List<Activity> = emptyList()) =
        Exclusions(startById - (duplicates.map { it.id } + activity.id).toSet())

    fun countIn(range: DateRange, zone: TimeZone): Int = startById.values.count { it.toLocalDateTime(zone).date in range }

    companion object {
        val NONE = Exclusions()
    }
}

/** This summary without the [excluded] activities; [duplicates] as in [PeriodData.duplicates]. */
fun PeriodSummary.without(excluded: Exclusions, zone: TimeZone, duplicates: Map<String, List<Activity>> = emptyMap()): PeriodSummary {
    val kept = activities.filterNot { excluded.contains(it, duplicates[it.id].orEmpty()) }
    return if (kept.size == activities.size) this else summarize(kept, range, zone)
}
