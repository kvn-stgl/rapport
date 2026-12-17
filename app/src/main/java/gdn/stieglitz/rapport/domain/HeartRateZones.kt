package gdn.stieglitz.rapport.domain

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.ZERO

/**
 * The five common heart rate zones as a share of the maximum heart rate:
 * 1: 50-60 %, 2: 60-70 %, 3: 70-80 %, 4: 80-90 %, 5: 90 % and above.
 * Samples below 50 % count as no zone.
 */
object HeartRateZones {
    const val COUNT = 5
    private val lowerBounds = doubleArrayOf(0.5, 0.6, 0.7, 0.8, 0.9)

    /** Used until the user sets their own maximum heart rate in the settings. */
    const val DEFAULT_MAX_BPM = 190

    /** Zone 1 to 5 for [bpm], or 0 below zone 1. */
    fun zoneOf(bpm: Int, maxBpm: Int): Int {
        val share = bpm.toDouble() / maxBpm
        return lowerBounds.indexOfLast { share >= it } + 1
    }

    /** The lowest bpm of each zone 1 to 5. */
    fun lowerBpm(maxBpm: Int): List<Int> = lowerBounds.map { (it * maxBpm).roundToInt() }

    /**
     * Time spent in each zone (index 0 = below zone 1, 1..5 = zones). Each sample counts until
     * the next one, capped at [maxGap] so a dropped sensor does not inflate a zone.
     */
    fun timeInZones(samples: List<HeartRateSample>, maxBpm: Int, maxGap: Duration = Duration.parse("30s")): List<Duration> {
        val result = MutableList(COUNT + 1) { ZERO }
        samples.sortedBy { it.time }.zipWithNext { a, b ->
            val gap = (b.time - a.time).coerceAtMost(maxGap)
            val zone = zoneOf(a.bpm, maxBpm)
            result[zone] = result[zone] + gap
        }
        return result
    }
}
