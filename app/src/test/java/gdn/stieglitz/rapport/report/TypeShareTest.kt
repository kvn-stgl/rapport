package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.activity
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypeShareTest {
    private val week = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))

    @Test
    fun `shares follow the order of the types and add up to one`() {
        val s = summarize(
            listOf(
                activity("2026-12-07T18:00", 90.minutes, ActivityType.STRENGTH),
                activity("2026-12-08T07:00", 30.minutes, ActivityType.RUNNING),
            ),
            week,
            BERLIN,
        )
        val shares = typeShares(s)
        assertEquals(listOf(ActivityType.STRENGTH, ActivityType.RUNNING), shares.map { it.type })
        assertEquals(0.75f, shares[0].share, 0.0001f)
        assertEquals(1f, shares.sumOf { it.share.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun `overlapping activities still fill exactly one ring`() {
        // The total counts the overlap once (60 min), the types together have 90 min
        val s = summarize(
            listOf(
                activity("2026-12-07T18:00", 60.minutes, ActivityType.WALKING),
                activity("2026-12-07T18:30", 30.minutes, ActivityType.RUNNING),
            ),
            week,
            BERLIN,
        )
        assertEquals(60.minutes, s.totalDuration)
        assertEquals(1f, typeShares(s).sumOf { it.share.toDouble() }.toFloat(), 0.0001f)
    }

    @Test
    fun `no activities, no segments`() {
        assertTrue(typeShares(summarize(emptyList(), week, BERLIN)).isEmpty())
    }
}
