package gdn.stieglitz.rapport.domain

import kotlin.time.Duration

/**
 * Removes activities that are the same workout recorded twice, e.g. by a watch app and a
 * phone app. Health Connect deduplicates aggregated values but not sessions.
 *
 * Two activities count as duplicates when their overlap covers at least [minOverlap] of each
 * of them and their types are compatible: the same type, or both from one of the
 * [interchangeable] groups. Any two types count when the overlap covers [sameTimeOverlap] of
 * each, because one person cannot do two workouts at the very same time. Of a duplicate group
 * the one with the most data is kept (see [richness]); ties keep the earlier one. It takes over the
 * type and sport of a hidden recording that names the workout more exactly.
 */
fun deduplicate(activities: List<Activity>, minOverlap: Double = MIN_OVERLAP, sameTimeOverlap: Double = SAME_TIME_OVERLAP): List<Activity> =
    groupDuplicates(activities, minOverlap, sameTimeOverlap).map { it.kept }

/** An activity and the recordings of the same workout that are hidden in favor of it. */
data class DuplicateGroup(val kept: Activity, val hidden: List<Activity> = emptyList())

/** Like [deduplicate], but also tells what was removed. */
fun groupDuplicates(
    activities: List<Activity>,
    minOverlap: Double = MIN_OVERLAP,
    sameTimeOverlap: Double = SAME_TIME_OVERLAP,
): List<DuplicateGroup> {
    val sorted = activities.sortedBy { it.start }
    val groups = mutableListOf<DuplicateGroup>()
    for (candidate in sorted) {
        val index = groups.indexOfFirst { it.kept.isDuplicateOf(candidate, minOverlap, sameTimeOverlap) }
        if (index < 0) {
            groups += DuplicateGroup(candidate)
            continue
        }
        val (kept, hidden) = groups[index]
        groups[index] =
            if (candidate.richness() >
                kept.richness()
            ) {
                DuplicateGroup(candidate, hidden + kept)
            } else {
                DuplicateGroup(kept, hidden + candidate)
            }
    }
    return groups.map { it.copy(kept = it.kept.namedLike(it.hidden)) }
}

/** With the type and sport of the first of [others] that is more exact, else unchanged. */
private fun Activity.namedLike(others: List<Activity>): Activity {
    if (sport != null) return this
    val moreExact = others.filter { it.type in moreExactTypes(type) || (it.type == type && it.sport != null) }
    val name = moreExact.firstOrNull { it.sport != null } ?: moreExact.firstOrNull() ?: return this
    return copy(type = name.type, sport = name.sport)
}

private fun moreExactTypes(type: ActivityType): Set<ActivityType> = when (type) {
    ActivityType.OTHER -> ActivityType.entries.toSet() - ActivityType.OTHER
    ActivityType.WORKOUT -> ActivityType.entries.toSet() - ActivityType.WORKOUT - ActivityType.OTHER
    ActivityType.WALKING -> setOf(ActivityType.WHEELCHAIR)
    ActivityType.HIKING -> setOf(ActivityType.CLIMBING)
    else -> emptySet()
}

private const val MIN_OVERLAP = 0.8
private const val SAME_TIME_OVERLAP = 0.95

/** Types that apps label differently for the same workout. */
private val interchangeable = listOf(
    // Apps disagree on how to label a brisk walk, and not all know a wheelchair or climbing
    setOf(ActivityType.WALKING, ActivityType.HIKING, ActivityType.RUNNING, ActivityType.WHEELCHAIR, ActivityType.CLIMBING),
    // Not every app knows these; many store a general workout instead
    setOf(ActivityType.WORKOUT, ActivityType.ELLIPTICAL, ActivityType.STAIR_CLIMBING, ActivityType.HIIT),
    setOf(ActivityType.OTHER, ActivityType.SKATING),
)

internal fun Activity.isDuplicateOf(
    other: Activity,
    minOverlap: Double = MIN_OVERLAP,
    sameTimeOverlap: Double = SAME_TIME_OVERLAP,
): Boolean {
    val overlap = minOf(end, other.end) - maxOf(start, other.start)
    if (!overlap.isPositive()) return false
    val share = minOf(overlap.ratioOf(elapsed), overlap.ratioOf(other.elapsed))
    val compatible = type == other.type || interchangeable.any { type in it && other.type in it }
    return share >= (if (compatible) minOverlap else sameTimeOverlap)
}

private fun Duration.ratioOf(total: Duration): Double = if (total.isPositive()) this / total else 1.0

/** How much an activity tells: the number of known metrics plus segments and laps. */
private fun Activity.richness(): Int = with(metrics) {
    listOf(
        activeDuration,
        distanceMeters,
        activeKcal,
        totalKcal,
        steps,
        avgHeartRate,
        elevationGainMeters,
        avgSpeedMetersPerSecond,
        avgPowerWatts,
    ).count { it != null }
} + segments.size + laps.size + (if (title != null) 1 else 0)
