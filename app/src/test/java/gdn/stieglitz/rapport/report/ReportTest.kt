package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.Lap
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleHeartRate
import gdn.stieglitz.rapport.testing.samplePreviousWeek
import gdn.stieglitz.rapport.testing.sampleWeek
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportTest {
    private val week = sampleWeek()
    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val source = FakeActivitySource(activities = week, heartRate = week.flatMap(::sampleHeartRate))
    private val now = at("2026-12-16T09:00")

    private fun options(level: DetailLevel, filter: ActivityFilter = ActivityFilter.NONE) =
        ReportOptions(level, name = "  Alex  ", comment = " ", filter = filter, maxHeartRate = 190)

    @Test
    fun `standard report has no per-activity details and trims texts`() = runTest {
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.STANDARD), source, BERLIN, now)
        assertEquals(week.size, report.summary.count)
        assertTrue(report.details.isEmpty())
        assertEquals("Alex", report.name)
        assertEquals("", report.comment)
    }

    @Test
    fun `detailed report reads heart rate per activity`() = runTest {
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.DETAILED), source, BERLIN, now)
        assertEquals(report.summary.activities.map { it.id }, report.details.map { it.activity.id })
        assertTrue(report.details.all { !it.heartRate.isEmpty && it.zones.size == 6 })
        assertTrue(report.details.first { it.activity.type == ActivityType.STRENGTH }.exercises.isNotEmpty())
    }

    @Test
    fun `detailed report skips heart rate without permission`() = runTest {
        source.access = SourceAccess(canReadActivities = true, missingOptional = setOf(OptionalData.HEART_RATE), historyLimited = false)
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.DETAILED), source, BERLIN, now)
        assertTrue(report.details.all { it.heartRate.isEmpty && it.zones.isEmpty() })
    }

    @Test
    fun `filter applies to the report`() = runTest {
        val filter = ActivityFilter.NONE.toggle(ActivityType.CYCLING)
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.COMPACT, filter), source, BERLIN, now)
        assertTrue(report.summary.activities.all { it.type == ActivityType.CYCLING })
        assertFalse(report.summary.activities.isEmpty())
    }

    @Test
    fun `a refused heart rate read degrades instead of failing`() = runTest {
        source.heartRateFailsAfter = 2
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.DETAILED), source, BERLIN, now)
        assertTrue(report.heartRateIncomplete)
        assertEquals(week.size, report.details.size)
        assertEquals(2, report.details.count { !it.heartRate.isEmpty })
    }

    @Test
    fun `the comparison uses the same filter and is read last`() = runTest {
        source.activities = week + samplePreviousWeek()
        val before = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6))
        val filter = ActivityFilter.NONE.toggle(ActivityType.STRENGTH)
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.COMPACT, filter), source, BERLIN, now, before)
        // Two strength sessions, one the week before
        assertEquals(1, report.comparison?.count)
        assertEquals(before, report.comparison?.previous)
        assertNull(report.comparison?.distancePercent)
        assertEquals(before.toInstants(BERLIN), source.activityQueries.last())
    }

    @Test
    fun `excluded activities are missing in totals, details and the comparison`() = runTest {
        val before = samplePreviousWeek()
        source.activities = week + before
        val excluded = Exclusions.NONE.exclude(week[1]).exclude(before[0])
        val report = buildReport(
            loadPeriod(source, range, BERLIN),
            options(DetailLevel.DETAILED).copy(excluded = excluded),
            source,
            BERLIN,
            now,
            DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6)),
        )
        val rest = summarize(week - week[1], range, BERLIN)
        assertEquals(rest, report.summary)
        assertEquals(rest.activities, report.details.map { it.activity })
        assertEquals(rest.count - (before.size - 1), report.comparison?.count)
    }

    @Test
    fun `the comparison leaves out a workout when only a hidden recording of it was excluded`() = runTest {
        fun run(start: String, minutes: Int, id: String) = activity(start, minutes.minutes, ActivityType.RUNNING, id)
        // Each overlaps the next by over 80 %, but the first and the last only by 75 %
        val first = run("2026-12-01T18:00", 40, "first")
        val middle = run("2026-12-01T18:05", 40, "middle").let { it.copy(title = "richer") }
        val last = run("2026-12-01T18:10", 40, "last").let { it.copy(title = "richest", laps = listOf(Lap(it.start, it.end))) }
        val other = activity("2026-12-02T18:00")
        source.activities = week + first + middle + last + other
        val report = buildReport(
            loadPeriod(source, range, BERLIN),
            options(DetailLevel.COMPACT).copy(excluded = Exclusions.NONE.exclude(first)),
            source,
            BERLIN,
            now,
            DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6)),
        )
        assertEquals(week.size - 1, report.comparison?.count)
    }

    @Test
    fun `excluding everything a filter leaves does not bring back the rest`() = runTest {
        val filter = ActivityFilter.NONE.toggle(ActivityType.CYCLING)
        val excluded = week.filter { it.type == ActivityType.CYCLING }.fold(Exclusions.NONE) { all, a -> all.exclude(a) }
        val options = options(DetailLevel.COMPACT, filter).copy(excluded = excluded)
        assertEquals(0, buildReport(loadPeriod(source, range, BERLIN), options, source, BERLIN, now).summary.count)
    }

    @Test
    fun `a filter for types missing in the period is dropped`() = runTest {
        val filter = ActivityFilter.NONE.toggle(ActivityType.SWIMMING)
        val report = buildReport(loadPeriod(source, range, BERLIN), options(DetailLevel.COMPACT, filter), source, BERLIN, now)
        assertEquals(week.size, report.summary.count)
        assertFalse(report.filter.isActive)
    }
}
