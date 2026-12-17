package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.ZERO
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class HeartRateZonesTest {
    @Test
    fun zones() {
        assertEquals(0, HeartRateZones.zoneOf(90, 200))
        assertEquals(1, HeartRateZones.zoneOf(100, 200))
        assertEquals(3, HeartRateZones.zoneOf(150, 200))
        assertEquals(5, HeartRateZones.zoneOf(180, 200))
        assertEquals(5, HeartRateZones.zoneOf(230, 200))
        assertEquals(listOf(100, 120, 140, 160, 180), HeartRateZones.lowerBpm(200))
    }

    @Test
    fun `time in zones caps gaps`() {
        val t0 = at("2026-12-08T07:00")
        val samples = listOf(
            HeartRateSample(t0, 150),
            HeartRateSample(t0 + 10.seconds, 150),
            // sensor dropped for five minutes
            HeartRateSample(t0 + 10.seconds + 5.minutes, 170),
            HeartRateSample(t0 + 20.seconds + 5.minutes, 170),
        )
        val zones = HeartRateZones.timeInZones(samples, maxBpm = 200)
        assertEquals(40.seconds, zones[3])
        assertEquals(10.seconds, zones[4])
        assertEquals(ZERO, zones[0])
    }
}
