package gdn.stieglitz.rapport.domain

import kotlin.time.Instant
import kotlinx.datetime.TimeZone

/** Single activities the user leaves out of reports. The overview marks them, but counts them. */
data class Exclusions(private val byId: Map<String, Activity> = emptyMap()) {
    /**
     * True for the excluded recording itself and for any other of the same workout, among them the
     * hidden [duplicates]: the recording app may store it again under a new id, and which recording
     * is kept can change with the next sync. The workout must not come back that way.
     */
    fun contains(activity: Activity, duplicates: List<Activity> = emptyList()): Boolean =
        byId.values.any { it.isSameWorkout(activity, duplicates) }

    /** Keeps only what is needed to recognize the workout, no measured values. */
    fun exclude(activity: Activity) = Exclusions(byId + (activity.id to Activity(activity.id, activity.type, activity.start, activity.end)))

    fun include(activity: Activity, duplicates: List<Activity> = emptyList()) =
        Exclusions(byId.filterValues { !it.isSameWorkout(activity, duplicates) })

    /** [include] or [exclude]. */
    fun set(activity: Activity, included: Boolean, duplicates: List<Activity> = emptyList()) =
        if (included) include(activity, duplicates) else exclude(activity)

    fun countIn(range: DateRange, zone: TimeZone): Int = byId.values.count { it.day(zone) in range }

    private fun Activity.isSameWorkout(activity: Activity, duplicates: List<Activity>) =
        (duplicates + activity).any { it.id == id || isDuplicateOf(it) }

    /** For [restore], four texts per activity. */
    fun save(): List<String> = byId.values.flatMap { listOf(it.id, it.type.name, it.start.toString(), it.end.toString()) }

    companion object {
        val NONE = Exclusions()

        /** Reads what [save] returned. */
        fun restore(saved: List<String>): Exclusions = saved.chunked(4).fold(NONE) { all, (id, type, start, end) ->
            all.exclude(Activity(id, ActivityType.valueOf(type), Instant.parse(start), Instant.parse(end)))
        }
    }
}

/** This summary without the [excluded] activities; [duplicates] as in [PeriodData.duplicates]. */
fun PeriodSummary.without(excluded: Exclusions, zone: TimeZone, duplicates: Map<String, List<Activity>> = emptyMap()): PeriodSummary {
    val kept = activities.filterNot { excluded.contains(it, duplicates[it.id].orEmpty()) }
    return if (kept.size == activities.size) this else summarize(kept, range, zone)
}
