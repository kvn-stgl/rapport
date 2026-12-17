package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.activity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityFilterTest {
    private val run = activity("2026-12-08T07:00", type = ActivityType.RUNNING).copy(sourceApp = "watch")
    private val gym = activity("2026-12-08T18:00", type = ActivityType.STRENGTH).copy(sourceApp = "phone")

    @Test
    fun `empty filter matches everything`() {
        assertFalse(ActivityFilter.NONE.isActive)
        assertTrue(ActivityFilter.NONE.matches(run))
    }

    @Test
    fun `types and sources combine with and`() {
        val f = ActivityFilter.NONE.toggle(ActivityType.RUNNING).toggle("phone")
        assertFalse(f.matches(run))
        assertFalse(f.matches(gym))
        assertTrue(f.toggle("watch").matches(run))
    }

    @Test
    fun `toggling twice removes`() {
        assertEquals(ActivityFilter.NONE, ActivityFilter.NONE.toggle(ActivityType.RUNNING).toggle(ActivityType.RUNNING))
    }

    @Test
    fun `selections that no longer occur are dropped`() {
        val f = ActivityFilter(setOf(ActivityType.RUNNING, ActivityType.SWIMMING), setOf("gone"))
        assertEquals(ActivityFilter(setOf(ActivityType.RUNNING)), f.restrictTo(setOf(ActivityType.RUNNING), setOf("watch")))
    }
}
