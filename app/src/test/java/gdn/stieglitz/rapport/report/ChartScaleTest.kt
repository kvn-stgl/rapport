package gdn.stieglitz.rapport.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartScaleTest {
    @Test
    fun `round steps that cover the maximum`() {
        assertEquals(ChartScale(15, listOf(0, 15)), ChartScale.forMinutes(0))
        assertEquals(ChartScale(60, listOf(0, 15, 30, 45, 60)), ChartScale.forMinutes(50))
        assertEquals(ChartScale(120, listOf(0, 30, 60, 90, 120)), ChartScale.forMinutes(95))
        assertEquals(ChartScale(240, listOf(0, 60, 120, 180, 240)), ChartScale.forMinutes(200))
        assertTrue(ChartScale.forMinutes(2000).max >= 2000)
        assertTrue(ChartScale.forMinutes(2000).ticks.size <= 5)
    }

    @Test
    fun `day labels thin out for long ranges without crowding the end`() {
        assertTrue((0 until 7).all { ChartScale.showDayLabel(it, 7) })
        assertTrue(ChartScale.showDayLabel(29, 30))
        // Day 26 of 27 sits right after the label at 25: no label
        assertFalse(ChartScale.showDayLabel(26, 27))
        assertTrue(ChartScale.showDayLabel(28, 90))
    }
}
