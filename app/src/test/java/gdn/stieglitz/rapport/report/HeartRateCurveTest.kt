package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeartRateCurveTest {
    private val start = at("2026-12-08T07:00")
    private val end = start + 30.minutes

    @Test
    fun `gaps split the curve and the axis is rounded`() {
        val samples = (0 until 60).map { HeartRateSample(start + (it * 5).seconds, 120 + it % 7) } +
            (0 until 60).map { HeartRateSample(start + 20.minutes + (it * 5).seconds, 150) }
        val curve = HeartRateCurve.of(samples, start, end, zoneMaxBpm = 190)
        assertEquals(2, curve.runs.size)
        assertEquals(0, curve.minBpm % 10)
        assertEquals(150, curve.maxBpm)
        assertTrue(curve.runs.flatten().all { it.position in 0f..1f })
        assertEquals(curve.minBpm, curve.gridBpm.first())
    }

    @Test
    fun `dense data is reduced`() {
        val samples = (0 until 1800).map { HeartRateSample(start + it.seconds, 130) }
        assertTrue(HeartRateCurve.of(samples, start, end, 190).runs.single().size <= 400)
    }

    @Test
    fun `no samples, no curve`() {
        assertTrue(HeartRateCurve.of(emptyList(), start, end, 190).isEmpty)
    }
}
