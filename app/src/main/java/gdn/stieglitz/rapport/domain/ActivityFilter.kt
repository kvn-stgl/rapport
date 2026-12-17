package gdn.stieglitz.rapport.domain

import kotlinx.datetime.TimeZone

/**
 * Restricts which activities the overview and the report include.
 * An empty set means "all" for that dimension.
 */
data class ActivityFilter(
    val types: Set<ActivityType> = emptySet(),
    /** Package names (Android) of the recording apps. */
    val sources: Set<String> = emptySet(),
) {
    val isActive: Boolean get() = types.isNotEmpty() || sources.isNotEmpty()

    fun matches(activity: Activity): Boolean =
        (types.isEmpty() || activity.type in types) && (sources.isEmpty() || activity.sourceApp in sources)

    fun toggle(type: ActivityType) = copy(types = types.toggle(type))

    fun toggle(source: String) = copy(sources = sources.toggle(source))

    /** Drops selections that no longer occur, e.g. after switching to a period without them. */
    fun restrictTo(availableTypes: Set<ActivityType>, availableSources: Set<String>) =
        ActivityFilter(types intersect availableTypes, sources intersect availableSources)

    private fun <T> Set<T>.toggle(value: T): Set<T> = if (value in this) this - value else this + value

    companion object {
        val NONE = ActivityFilter()
    }
}

/** This summary restricted to [filter]. */
fun PeriodSummary.filtered(filter: ActivityFilter, zone: TimeZone): PeriodSummary =
    if (!filter.isActive) this else summarize(activities.filter(filter::matches), range, zone)

fun PeriodData.filtered(filter: ActivityFilter, zone: TimeZone): PeriodSummary = summary.filtered(filter, zone)
