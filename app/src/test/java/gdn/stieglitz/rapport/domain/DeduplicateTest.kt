package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.activity
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Test

class DeduplicateTest {
    @Test
    fun `same walk from two apps is kept once, the richer one`() {
        val phone = activity("2026-12-08T07:00", 40.minutes, ActivityType.WALKING, id = "phone")
        val watch = activity(
            "2026-12-08T07:01",
            40.minutes,
            ActivityType.WALKING,
            id = "watch",
            metrics = ActivityMetrics(avgHeartRate = 110, distanceMeters = 3200.0),
        )
        assertEquals(listOf("watch"), deduplicate(listOf(phone, watch)).map { it.id })
        assertEquals(listOf("watch"), deduplicate(listOf(watch, phone)).map { it.id })
    }

    @Test
    fun `different types or small overlaps are kept`() {
        val walk = activity("2026-12-08T07:00", 40.minutes, ActivityType.WALKING)
        // Different, unrelated type overlapping 87.5 %: below the 95 % same-time rule
        val ride = activity("2026-12-08T07:05", 40.minutes, ActivityType.CYCLING)
        // A 10 minute warm-up walk inside a long walk overlaps only 25 % of the long one
        val shortWalk = activity("2026-12-08T07:10", 10.minutes, ActivityType.WALKING)
        assertEquals(3, deduplicate(listOf(walk, ride, shortWalk)).size)
    }

    @Test
    fun `back to back sessions are not duplicates`() {
        val a = activity("2026-12-08T07:00", 30.minutes)
        val b = activity("2026-12-08T07:30", 30.minutes)
        assertEquals(2, deduplicate(listOf(a, b)).size)
    }

    @Test
    fun `result is sorted by start`() {
        val late = activity("2026-12-09T07:00")
        val early = activity("2026-12-08T07:00")
        assertEquals(listOf(early, late), deduplicate(listOf(late, early)))
    }

    @Test
    fun `a walk labeled hiking by another app is the same outing`() {
        val hike =
            activity("2026-12-08T07:00", 60.minutes, ActivityType.HIKING, id = "watch", metrics = ActivityMetrics(avgHeartRate = 100))
        val walk = activity("2026-12-08T07:02", 58.minutes, ActivityType.WALKING, id = "phone")
        assertEquals(listOf("watch"), deduplicate(listOf(walk, hike)).map { it.id })
    }

    @Test
    fun `an elliptical session labeled workout by another app is the same session`() {
        val watch =
            activity("2026-12-08T07:00", 30.minutes, ActivityType.ELLIPTICAL, id = "watch", metrics = ActivityMetrics(avgHeartRate = 130))
        val phone = activity("2026-12-08T07:03", 30.minutes, ActivityType.WORKOUT, id = "phone")
        assertEquals(listOf("watch"), deduplicate(listOf(phone, watch)).map { it.id })
    }

    @Test
    fun `types with a more general name in another app are the same session`() {
        val pairs = listOf(
            ActivityType.WHEELCHAIR to ActivityType.WALKING,
            ActivityType.CLIMBING to ActivityType.HIKING,
            ActivityType.STAIR_CLIMBING to ActivityType.WORKOUT,
            ActivityType.HIIT to ActivityType.WORKOUT,
            ActivityType.SKATING to ActivityType.OTHER,
        )
        for ((specific, general) in pairs) {
            val a = activity("2026-12-08T07:00", 30.minutes, specific)
            val b = activity("2026-12-08T07:03", 30.minutes, general)
            assertEquals("$specific and $general", 1, deduplicate(listOf(a, b)).size)
        }
    }

    @Test
    fun `the kept recording takes over the more exact name`() {
        val rich = ActivityMetrics(avgHeartRate = 130, activeKcal = 300.0)
        fun kept(general: Activity, exact: Activity) = deduplicate(listOf(general, exact)).single().let { Triple(it.id, it.type, it.sport) }

        val workout = activity("2026-12-08T07:00", 30.minutes, ActivityType.WORKOUT, id = "phone", metrics = rich)
        val elliptical = activity("2026-12-08T07:03", 30.minutes, ActivityType.ELLIPTICAL, id = "watch")
        assertEquals(Triple("phone", ActivityType.ELLIPTICAL, null), kept(workout, elliptical))

        val run = workout.copy(type = ActivityType.RUNNING)
        val treadmill = elliptical.copy(type = ActivityType.RUNNING, sport = Sport.TREADMILL)
        assertEquals(Triple("phone", ActivityType.RUNNING, Sport.TREADMILL), kept(run, treadmill))
    }

    @Test
    fun `a general or differing name does not replace the kept one`() {
        val rich = ActivityMetrics(avgHeartRate = 130)
        val gymnastics = activity("2026-12-08T07:00", type = ActivityType.WORKOUT, metrics = rich).copy(sport = Sport.GYMNASTICS)
        val other = activity("2026-12-08T07:00", type = ActivityType.OTHER, id = "other")
        assertEquals(listOf(gymnastics), deduplicate(listOf(gymnastics, other)))

        val hike = activity("2026-12-08T07:00", type = ActivityType.HIKING, metrics = rich)
        val run = activity("2026-12-08T07:00", type = ActivityType.RUNNING, id = "run").copy(sport = Sport.TREADMILL)
        assertEquals(listOf(hike), deduplicate(listOf(hike, run)))
    }

    @Test
    fun `unrelated types need an almost exact overlap`() {
        val cycling = activity("2026-12-08T07:00", 60.minutes, ActivityType.CYCLING)
        val workout = activity("2026-12-08T07:05", 60.minutes, ActivityType.WORKOUT)
        assertEquals(2, deduplicate(listOf(cycling, workout)).size)

        val sameTime = activity("2026-12-08T07:00", 60.minutes, ActivityType.WORKOUT)
        assertEquals(1, deduplicate(listOf(cycling, sameTime)).size)
    }

    @Test
    fun `all hidden recordings are listed with the one that is kept in the end`() {
        val phone = activity("2026-12-08T07:00", 40.minutes, ActivityType.WALKING, id = "phone")
        val watch = phone.copy(id = "watch", metrics = ActivityMetrics(avgHeartRate = 110))
        val strap = phone.copy(id = "strap", metrics = ActivityMetrics(avgHeartRate = 110, distanceMeters = 3200.0))
        val group = groupDuplicates(listOf(phone, watch, strap)).single()
        assertEquals("strap", group.kept.id)
        assertEquals(listOf("phone", "watch"), group.hidden.map { it.id })
    }
}
