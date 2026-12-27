package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoadPeriodTest {
    private val week = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))

    @Test
    fun `reads exactly the local days of the range`() = runTest {
        val source = FakeActivitySource()
        loadPeriod(source, week, BERLIN)
        assertEquals(listOf(at("2026-12-07T00:00") to at("2026-12-14T00:00")), source.activityQueries)
    }

    @Test
    fun `hints at walks recorded as steps only`() = runTest {
        val source = FakeActivitySource(activities = listOf(activity("2026-12-08T18:00")), steps = 12_000)
        assertTrue(loadPeriod(source, week, BERLIN).stepsWithoutWalks)

        // A climb is no walk, a wheelchair session takes the place of one
        source.activities += activity("2026-12-10T18:00", type = ActivityType.CLIMBING)
        assertTrue(loadPeriod(source, week, BERLIN).stepsWithoutWalks)
        val wheelchair = FakeActivitySource(activities = listOf(activity("2026-12-08T18:00", type = ActivityType.WHEELCHAIR)), steps = 900)
        assertFalse(loadPeriod(wheelchair, week, BERLIN).stepsWithoutWalks)

        source.activities += activity("2026-12-09T18:00", type = ActivityType.WALKING)
        assertFalse(loadPeriod(source, week, BERLIN).stepsWithoutWalks)
    }

    @Test
    fun `no hint without steps permission`() = runTest {
        val source = FakeActivitySource(steps = 12_000)
        source.access = source.access.copy(missingOptional = setOf(OptionalData.STEPS))
        assertFalse(loadPeriod(source, week, BERLIN).stepsWithoutWalks)
    }
}
