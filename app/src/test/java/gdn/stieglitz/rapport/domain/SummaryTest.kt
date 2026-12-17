package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.minutes
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SummaryTest {
    private val week = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))

    @Test
    fun `totals, days and types`() {
        val activities = listOf(
            activity("2026-12-07T18:00", 60.minutes, ActivityType.STRENGTH),
            activity(
                "2026-12-08T07:00",
                30.minutes,
                ActivityType.RUNNING,
                metrics = ActivityMetrics(distanceMeters = 5000.0, activeKcal = 300.0),
            ),
            activity("2026-12-08T19:00", 45.minutes, ActivityType.STRENGTH, metrics = ActivityMetrics(totalKcal = 250.0)),
        )
        val s = summarize(activities, week, BERLIN)

        assertEquals(3, s.count)
        assertEquals(135.minutes, s.totalDuration)
        assertEquals(5000.0, s.totalDistanceMeters!!, 0.0)
        // Active calories where known, total calories otherwise
        assertEquals(550.0, s.totalKcal!!, 0.0)
        assertEquals(7, s.days.size)
        assertEquals(75.minutes, s.days[1].totalDuration)
        assertEquals(mapOf(ActivityType.RUNNING to 30.minutes, ActivityType.STRENGTH to 45.minutes), s.days[1].durationByType)
        assertEquals(listOf(ActivityType.STRENGTH, ActivityType.RUNNING), s.types.map { it.type })
        assertEquals(2, s.types.first().count)
        assertNull(s.types.first().totalDistanceMeters)
    }

    @Test
    fun `activities belong to the local day they start on`() {
        // 23:30 local on Sunday is still in the week; 00:30 on the next Monday is not
        val activities = listOf(
            activity("2026-12-13T23:30", 60.minutes),
            activity("2026-12-14T00:30", 30.minutes),
            activity("2026-12-06T23:59", 30.minutes),
        )
        val s = summarize(activities, week, BERLIN)
        assertEquals(1, s.count)
        assertEquals(1, s.days.last().activities.size)
    }

    @Test
    fun `no data is null, not zero`() {
        val s = summarize(listOf(activity("2026-12-09T10:00")), week, BERLIN)
        assertNull(s.totalDistanceMeters)
        assertNull(s.totalKcal)
    }

    @Test
    fun `active duration wins over elapsed time`() {
        val a = activity("2026-12-09T10:00", 60.minutes, metrics = ActivityMetrics(activeDuration = 50.minutes))
        assertEquals(50.minutes, summarize(listOf(a), week, BERLIN).totalDuration)
    }

    @Test
    fun `overlapping time counts once in the total`() {
        // A 20 minute workout inside a 60 minute walk (not a duplicate)
        val walk = activity("2026-12-09T10:00", 60.minutes, ActivityType.WALKING)
        val workout = activity("2026-12-09T10:20", 20.minutes, ActivityType.WORKOUT)
        val s = summarize(listOf(walk, workout), week, BERLIN)
        assertEquals(2, s.count)
        assertEquals(60.minutes, s.totalDuration)
        assertEquals(20.minutes, overlapTime(listOf(workout, walk)))
        assertEquals(0.minutes, overlapTime(emptyList()))
    }

    @Test
    fun `active duration excludes pauses but not rest`() {
        val start = at("2026-12-09T10:00")
        val segments = listOf(
            Segment(start + 10.minutes, start + 15.minutes, SegmentKind.PAUSE),
            Segment(start + 20.minutes, start + 22.minutes, SegmentKind.REST),
            // A pause that runs past the end is clipped
            Segment(start + 55.minutes, start + 70.minutes, SegmentKind.PAUSE),
        )
        assertEquals(50.minutes, activeDuration(start, start + 60.minutes, segments))
    }
}
