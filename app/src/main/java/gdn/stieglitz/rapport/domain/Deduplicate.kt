package gdn.stieglitz.rapport.domain

import kotlin.time.Duration

/**
 * Removes activities that are the same workout recorded twice, e.g. by a watch app and a
 * phone app. Health Connect deduplicates aggregated values but not sessions.
 *
 * Two activities count as duplicates when their overlap covers at least [minOverlap] of each
 * of them and their types are compatible: the same type, or both on foot (walking, hiking,
 * running), since apps disagree on how to label a brisk walk. Any two types count when the
 * overlap covers [sameTimeOverlap] of each, because one person cannot do two workouts at the
 * very same time. Of a duplicate group the one with the most data is kept (see [richness]);
 * ties keep the earlier one.
 */
fun deduplicate(activities: List<Activity>, minOverlap: Double = 0.8, sameTimeOverlap: Double = 0.95): List<Activity> {
    val sorted = activities.sortedBy { it.start }
    val kept = mutableListOf<Activity>()
    for (candidate in sorted) {
        val index = kept.indexOfFirst { it.isDuplicateOf(candidate, minOverlap, sameTimeOverlap) }
        if (index < 0) {
            kept += candidate
        } else if (candidate.richness() > kept[index].richness()) {
            kept[index] = candidate
        }
    }
    return kept
}

private val onFoot = setOf(ActivityType.WALKING, ActivityType.HIKING, ActivityType.RUNNING)

private fun Activity.isDuplicateOf(other: Activity, minOverlap: Double, sameTimeOverlap: Double): Boolean {
    val overlap = minOf(end, other.end) - maxOf(start, other.start)
    if (!overlap.isPositive()) return false
    val share = minOf(overlap.ratioOf(elapsed), overlap.ratioOf(other.elapsed))
    val compatible = type == other.type || (type in onFoot && other.type in onFoot)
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
