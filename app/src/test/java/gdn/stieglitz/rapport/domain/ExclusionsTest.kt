package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.activity
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ExclusionsTest {
    private val phone = activity("2026-12-07T18:05", id = "phone")
    private val watch = activity("2026-12-07T18:05", id = "watch")
    private val other = activity("2026-12-08T18:05", id = "other")
    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))

    @Test
    fun `a workout stays excluded when another recording of it is kept later`() {
        val excluded = Exclusions.NONE.exclude(phone)
        val summary = summarize(listOf(watch, other), range, BERLIN)
        assertEquals(listOf(other), summary.without(excluded, BERLIN, mapOf("watch" to listOf(phone))).activities)
        assertFalse(excluded.include(watch, listOf(phone)).contains(watch, listOf(phone)))
    }

    @Test
    fun `a workout stays excluded when its app stores it again under a new id`() {
        val excluded = Exclusions.NONE.exclude(phone)
        val again = phone.copy(id = "new")
        assertTrue(excluded.contains(again))
        assertFalse(excluded.contains(other))
        assertEquals(Exclusions.NONE, excluded.include(again))
    }

    @Test
    fun `counts by the day an activity started, in the given zone`() {
        // 0:30 on Monday in Berlin, still Sunday in UTC
        val night = activity("2026-12-07T00:30", id = "night")
        assertEquals(1, Exclusions.NONE.exclude(night).countIn(range, BERLIN))
        assertEquals(0, Exclusions.NONE.exclude(night).countIn(range, kotlinx.datetime.TimeZone.UTC))
    }

    @Test
    fun `exclusions of other periods change nothing`() {
        val summary = summarize(listOf(watch), range, BERLIN)
        assertSame(summary, summary.without(Exclusions.NONE.exclude(other), BERLIN))
        assertTrue(Exclusions.NONE.exclude(other).contains(other))
    }
}
