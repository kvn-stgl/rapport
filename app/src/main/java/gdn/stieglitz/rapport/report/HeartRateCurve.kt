package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.HeartRateSample
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * A heart rate curve prepared for drawing, shared by the app and the PDF. Pure Kotlin.
 *
 * @property runs continuous stretches of points; a gap longer than [maxGap] starts a new run.
 * @property minBpm bottom of the y axis, [maxBpm] its top, both rounded to tens.
 */
data class HeartRateCurve(val runs: List<List<Point>>, val minBpm: Int, val maxBpm: Int, val gridBpm: List<Int>) {
    /** @property position 0 at the activity start, 1 at its end. */
    data class Point(val position: Float, val bpm: Int)

    val isEmpty: Boolean get() = runs.isEmpty()

    companion object {
        private val maxGap: Duration = 60.seconds

        /** At most this many points per curve; denser data is averaged into buckets. */
        private const val MAX_POINTS = 400

        fun of(samples: List<HeartRateSample>, start: Instant, end: Instant, zoneMaxBpm: Int): HeartRateCurve {
            val total = (end - start).takeIf { it.isPositive() } ?: return empty(zoneMaxBpm)
            val inRange = samples.filter { it.time in start..end }.sortedBy { it.time }
            if (inRange.isEmpty()) return empty(zoneMaxBpm)

            val runs = mutableListOf<MutableList<HeartRateSample>>()
            inRange.forEach { s ->
                val last = runs.lastOrNull()?.lastOrNull()
                if (last == null || s.time - last.time > maxGap) runs += mutableListOf(s) else runs.last() += s
            }
            val bucket = total / MAX_POINTS
            val points = runs.map { run ->
                run.groupBy { ((it.time - start) / bucket).toInt() }
                    .map { (_, group) ->
                        Point(
                            position = (((group.first().time - start) / total).toFloat()).coerceIn(0f, 1f),
                            bpm = group.map { it.bpm }.average().toInt(),
                        )
                    }
            }
            val lo = (inRange.minOf { it.bpm } / 10 * 10).coerceAtMost((zoneMaxBpm * 0.5).toInt() / 10 * 10)
            val hi = ((inRange.maxOf { it.bpm } + 9) / 10 * 10).coerceAtLeast(lo + 20)
            return HeartRateCurve(points, lo, hi, grid(lo, hi))
        }

        private fun empty(zoneMaxBpm: Int) = HeartRateCurve(emptyList(), zoneMaxBpm / 2, zoneMaxBpm, emptyList())

        private fun grid(lo: Int, hi: Int): List<Int> {
            val step = listOf(10, 20, 30, 40, 50).firstOrNull { (hi - lo) / it <= 4 } ?: 100
            return (lo..hi step step).toList()
        }
    }
}
