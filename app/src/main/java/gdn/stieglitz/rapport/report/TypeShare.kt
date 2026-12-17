package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.PeriodSummary

/** One segment of the ring chart: a type and its share of the time, 0 to 1. */
data class TypeShare(val type: ActivityType, val share: Float)

/**
 * Shares of the active time per type, for the ring charts in the app and the PDF. Pure Kotlin
 * on purpose (iOS later).
 *
 * Relative to the sum of the types, not to [PeriodSummary.totalDuration]: that one counts
 * overlapping activities once, so the shares would add up to more than the whole ring.
 */
fun typeShares(summary: PeriodSummary): List<TypeShare> {
    val total = summary.types.sumOf { it.totalDuration.inWholeMilliseconds }
    if (total <= 0) return emptyList()
    return summary.types
        .filter { it.totalDuration.isPositive() }
        .map { TypeShare(it.type, it.totalDuration.inWholeMilliseconds.toFloat() / total) }
}
