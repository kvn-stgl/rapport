package gdn.stieglitz.rapport.domain

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** A reminder once a week to create the report for the last full week. */
data class WeeklyReminder(val enabled: Boolean = false, val day: DayOfWeek = DayOfWeek.MONDAY, val time: LocalTime = LocalTime(9, 0)) {
    /** The moment of the reminder on [date] in [zone]. A time skipped by the change to summer time moves on by the gap. */
    fun at(date: LocalDate, zone: TimeZone): Instant = date.atTime(time).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)

    /** The first date on [day] whose reminder is still ahead of [now]. */
    fun next(now: Instant, zone: TimeZone): LocalDate {
        val today = now.toLocalDateTime(zone).date
        // Up to 7 days ahead: today's time may have passed already
        return (0..7).asSequence()
            .map { today.plus(DatePeriod(days = it)) }
            .first { it.dayOfWeek == day && at(it, zone) > now }
    }
}

/** What to do now: show the reminder of the date [remindFor] (null: nothing), and which date is next. */
data class ReminderPlan(val remindFor: LocalDate?, val next: LocalDate?)

/**
 * Decides from the last planned date [due] (null: none yet) whether a reminder is owed. This
 * also covers a phone that was off at that moment; after [CATCH_UP] it waits for the next week.
 *
 * The plan is a calendar date, not a moment, so travelling to another time zone on the day of
 * the reminder neither skips nor repeats it.
 */
fun WeeklyReminder.plan(due: LocalDate?, now: Instant, zone: TimeZone): ReminderPlan {
    if (!enabled) return ReminderPlan(null, null)
    if (due != null) {
        val late = now - at(due, zone)
        // Still ahead: keep it, unless the clock was wrong when it was planned
        if (late.isNegative() && -late < MAX_AHEAD) return ReminderPlan(null, due)
        if (!late.isNegative() && late < CATCH_UP) return ReminderPlan(due, next(now, zone))
    }
    return ReminderPlan(null, next(now, zone))
}

private val CATCH_UP = 3.days

/** A week, and room for a change of time zone. */
private val MAX_AHEAD = 9.days
