package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodComparisonTest {
    private val week = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val before = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6))
    private val today = LocalDate(2026, 12, 16)
    private val now = at("2026-12-16T09:00")

    @Test
    fun `the previous period is as long and directly before`() {
        assertEquals(before, PeriodPreset.LAST_WEEK.previous(week))
        assertEquals(
            DateRange(LocalDate(2026, 10, 18), LocalDate(2026, 11, 16)),
            PeriodPreset.LAST_30_DAYS.previous(DateRange(LocalDate(2026, 11, 17), LocalDate(2026, 12, 16))),
        )
        assertEquals(
            DateRange(LocalDate(2026, 12, 4), LocalDate(2026, 12, 6)),
            PeriodPreset.CUSTOM.previous(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 9))),
        )
    }

    @Test
    fun `a running week is compared with the same weekdays`() {
        assertEquals(
            DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 9)),
            PeriodPreset.THIS_WEEK.previous(DateRange(LocalDate(2026, 12, 14), LocalDate(2026, 12, 16))),
        )
    }

    @Test
    fun `changes are rounded percentages and a difference in activities`() {
        val now = summarize(
            listOf(
                activity("2026-12-07T18:00", 60.minutes, metrics = ActivityMetrics(distanceMeters = 5000.0, activeKcal = 300.0)),
                activity("2026-12-08T18:00", 30.minutes),
            ),
            week,
            BERLIN,
        )
        val then = summarize(
            listOf(activity("2026-12-01T18:00", 80.minutes, metrics = ActivityMetrics(distanceMeters = 6000.0))),
            before,
            BERLIN,
        )
        // 90 instead of 80 minutes is 12.5 %, 5 instead of 6 km is -16.7 %; no calories before
        assertEquals(
            PeriodComparison(before, count = 1, durationPercent = 13, distancePercent = -17, kcalPercent = null),
            now.comparedWith(then, today),
        )
    }

    @Test
    fun `an empty previous period is no comparison`() {
        val now = summarize(listOf(activity("2026-12-07T18:00")), week, BERLIN)
        assertNull(now.comparedWith(summarize(emptyList(), before, BERLIN), today))
    }

    @Test
    fun `days hidden by Health Connect are not compared`() = runTest {
        val source = FakeActivitySource(activities = listOf(activity("2026-12-01T18:00")))
        val limited = source.access.copy(historyLimited = true)
        assertEquals(1, loadPrevious(source, week, before, limited, now, BERLIN)?.count)
        // November 30 is the 30th day, which may be hidden in part
        assertNull(loadPrevious(source, week, before, limited, at("2026-12-30T09:00"), BERLIN))
        assertEquals(1, loadPrevious(source, week, before, source.access, at("2026-12-30T09:00"), BERLIN)?.count)
    }

    @Test
    fun `a failed read only drops the comparison`() = runTest {
        val source = FakeActivitySource()
        source.throwOnce = SourceException(SourceException.Reason.RATE_LIMITED)
        assertNull(loadPrevious(source, week, before, source.access, now, BERLIN))
    }

    @Test
    fun `a running day is compared up to the same time`() = runTest {
        val source = FakeActivitySource(activities = listOf(activity("2026-12-07T18:00"), activity("2026-12-09T18:00")))
        val running = DateRange(LocalDate(2026, 12, 14), today)
        val days = PeriodPreset.THIS_WEEK.previous(running)
        // Wednesday morning: the workout of last Wednesday evening does not count yet
        assertEquals(1, loadPrevious(source, running, days, source.access, now, BERLIN)?.count)
        // Nor while this week's counterpart may be going on
        assertEquals(1, loadPrevious(source, running, days, source.access, at("2026-12-16T18:30"), BERLIN)?.count)
        assertEquals(2, loadPrevious(source, running, days, source.access, at("2026-12-16T18:45"), BERLIN)?.count)

        val summary = summarize(listOf(activity("2026-12-14T18:00")), running, BERLIN)
        val then = summarize(source.activities, days, BERLIN)
        assertEquals(true, summary.comparedWith(then, today)?.upToSameTime)
        assertEquals(false, summary.comparedWith(then, LocalDate(2026, 12, 17))?.upToSameTime)
    }

    @Test
    fun `very long periods are not compared, to save calls`() = runTest {
        val source = FakeActivitySource(activities = listOf(activity("2025-06-01T18:00")))
        val year = DateRange(LocalDate(2025, 12, 1), LocalDate(2026, 11, 30))
        assertNull(loadPrevious(source, year, PeriodPreset.CUSTOM.previous(year), source.access, now, BERLIN))
        assertEquals(0, source.activityQueries.size)
    }

    @Test
    fun `active and total calories are not compared`() {
        val active = summarize(listOf(activity("2026-12-07T18:00", metrics = ActivityMetrics(activeKcal = 300.0))), week, BERLIN)
        fun then(metrics: ActivityMetrics) = summarize(listOf(activity("2026-12-01T18:00", metrics = metrics)), before, BERLIN)
        assertNull(active.comparedWith(then(ActivityMetrics(totalKcal = 400.0)), today)?.kcalPercent)
        assertEquals(50, active.comparedWith(then(ActivityMetrics(activeKcal = 200.0)), today)?.kcalPercent)
    }
}
