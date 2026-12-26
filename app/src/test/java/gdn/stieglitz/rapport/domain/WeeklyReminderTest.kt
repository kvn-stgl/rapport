package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import org.junit.Assert.assertEquals
import org.junit.Test

/** December 14, 2026 is a Monday. */
class WeeklyReminderTest {
    private val reminder = WeeklyReminder(enabled = true, day = DayOfWeek.MONDAY, time = LocalTime(9, 0))

    private val monday = LocalDate(2026, 12, 14)
    private val nextMonday = LocalDate(2026, 12, 21)

    @Test
    fun `next is today before the time and a week later from the time on`() {
        assertEquals(monday, reminder.next(at("2026-12-14T08:59"), BERLIN))
        assertEquals(nextMonday, reminder.next(at("2026-12-14T09:00"), BERLIN))
        assertEquals(nextMonday, reminder.next(at("2026-12-16T12:00"), BERLIN))
    }

    @Test
    fun `the local time stays the same across a clock change`() {
        // Berlin leaves daylight saving time on October 25, 2026
        val next = reminder.next(at("2026-10-19T09:00"), BERLIN)
        assertEquals(at("2026-10-26T09:00"), reminder.at(next, BERLIN))
    }

    @Test
    fun `a due reminder is shown and the next one planned`() {
        assertEquals(ReminderPlan(null, monday), reminder.plan(monday, at("2026-12-14T08:59"), BERLIN))
        assertEquals(ReminderPlan(monday, nextMonday), reminder.plan(monday, at("2026-12-14T09:04"), BERLIN))
    }

    @Test
    fun `a phone that was off catches up for some days only`() {
        assertEquals(monday, reminder.plan(monday, at("2026-12-16T20:00"), BERLIN).remindFor)
        assertEquals(ReminderPlan(null, nextMonday), reminder.plan(monday, at("2026-12-18T09:00"), BERLIN))
    }

    @Test
    fun `nothing is shown without a planned date or when turned off`() {
        assertEquals(ReminderPlan(null, nextMonday), reminder.plan(null, at("2026-12-14T09:04"), BERLIN))
        assertEquals(ReminderPlan(null, null), reminder.copy(enabled = false).plan(monday, at("2026-12-14T09:04"), BERLIN))
    }

    @Test
    fun `travelling on the day neither skips nor repeats the reminder`() {
        // Planned in Berlin, then at 10:00 in Tokyo, which is 02:00 in Berlin
        assertEquals(monday, reminder.plan(monday, at("2026-12-14T02:00"), TimeZoneContext.System.get("Asia/Tokyo")).remindFor)
        // Shown in Berlin at 09:00, then in New York, where it is 03:30
        val newYork = TimeZoneContext.System.get("America/New_York")
        assertEquals(ReminderPlan(null, nextMonday), reminder.plan(nextMonday, at("2026-12-14T09:30"), newYork))
    }

    @Test
    fun `a date planned with a wrong clock is planned again`() {
        assertEquals(ReminderPlan(null, monday), reminder.plan(LocalDate(2030, 1, 7), at("2026-12-10T12:00"), BERLIN))
    }

    @Test
    fun `a time that is skipped or repeated when the clocks change happens once`() {
        val reminder = WeeklyReminder(enabled = true, day = DayOfWeek.SUNDAY, time = LocalTime(2, 30))
        // 2:00 becomes 3:00
        assertEquals(Instant.parse("2027-03-28T01:30:00Z"), reminder.at(LocalDate(2027, 3, 28), BERLIN))
        // 3:00 becomes 2:00; the first 2:30 counts
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), reminder.at(LocalDate(2026, 10, 25), BERLIN))
    }
}
