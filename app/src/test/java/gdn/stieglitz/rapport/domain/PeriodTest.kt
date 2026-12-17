package gdn.stieglitz.rapport.domain

import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Duration.Companion.hours
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PeriodTest {
    // Wednesday
    private val today = LocalDate(2026, 12, 16)

    @Test
    fun `this week starts on the locale's first day and ends today`() {
        assertEquals(DateRange(LocalDate(2026, 12, 14), today), PeriodPreset.THIS_WEEK.resolve(today, DayOfWeek.MONDAY))
        assertEquals(DateRange(LocalDate(2026, 12, 13), today), PeriodPreset.THIS_WEEK.resolve(today, DayOfWeek.SUNDAY))
    }

    @Test
    fun `last week is the full previous week`() {
        assertEquals(
            DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)),
            PeriodPreset.LAST_WEEK.resolve(today, DayOfWeek.MONDAY),
        )
        assertEquals(
            DateRange(LocalDate(2026, 12, 6), LocalDate(2026, 12, 12)),
            PeriodPreset.LAST_WEEK.resolve(today, DayOfWeek.SUNDAY),
        )
    }

    @Test
    fun `last week on the first day of the week`() {
        val monday = LocalDate(2026, 12, 14)
        assertEquals(
            DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)),
            PeriodPreset.LAST_WEEK.resolve(monday, DayOfWeek.MONDAY),
        )
        assertEquals(DateRange(monday, monday), PeriodPreset.THIS_WEEK.resolve(monday, DayOfWeek.MONDAY))
    }

    @Test
    fun `last 30 days includes today`() {
        val range = PeriodPreset.LAST_30_DAYS.resolve(today, DayOfWeek.MONDAY)
        assertEquals(30, range.days.size)
        assertEquals(today, range.endInclusive)
    }

    @Test
    fun `custom needs a range`() {
        assertThrows(IllegalArgumentException::class.java) { PeriodChoice(PeriodPreset.CUSTOM) }
        val custom = DateRange(LocalDate(2026, 1, 1), LocalDate(2026, 1, 31))
        assertEquals(custom, PeriodChoice(PeriodPreset.CUSTOM, custom).resolve(today, DayOfWeek.MONDAY))
    }

    @Test
    fun `range cannot end before it starts`() {
        assertThrows(IllegalArgumentException::class.java) { DateRange(today, LocalDate(2026, 12, 1)) }
    }

    @Test
    fun `instants span whole days across a DST change`() {
        // The night of 2026-03-29 in Berlin has only 23 hours
        val (from, to) = DateRange(LocalDate(2026, 3, 29), LocalDate(2026, 3, 29)).toInstants(BERLIN)
        assertEquals(at("2026-03-29T00:00"), from)
        assertEquals(at("2026-03-30T00:00"), to)
        assertEquals(23.hours, to - from)
    }
}
