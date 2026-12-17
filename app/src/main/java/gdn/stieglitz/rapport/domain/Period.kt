package gdn.stieglitz.rapport.domain

import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** An inclusive range of calendar days. */
data class DateRange(val start: LocalDate, val endInclusive: LocalDate) {
    init {
        require(start <= endInclusive) { "start $start is after end $endInclusive" }
    }

    val days: List<LocalDate>
        get() = generateSequence(start) { it.plus(DatePeriod(days = 1)) }.takeWhile { it <= endInclusive }.toList()

    /** Start of the first day to start of the day after the last, in [zone] (DST safe). */
    fun toInstants(zone: TimeZone): Pair<Instant, Instant> =
        start.atStartOfDayIn(zone) to endInclusive.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)

    operator fun contains(date: LocalDate): Boolean = date in start..endInclusive
}

/** The period choices offered in the UI. Codes are stored: never rename an entry. */
enum class PeriodPreset {
    THIS_WEEK,
    LAST_WEEK,
    LAST_30_DAYS,
    CUSTOM,
    ;

    /**
     * The date range of this preset relative to [today]. [CUSTOM] has no range of its own;
     * it returns [custom], which must then be set.
     */
    fun resolve(today: LocalDate, firstDayOfWeek: DayOfWeek, custom: DateRange? = null): DateRange = when (this) {
        THIS_WEEK -> {
            val start = startOfWeek(today, firstDayOfWeek)
            DateRange(start, today)
        }

        LAST_WEEK -> {
            val start = startOfWeek(today, firstDayOfWeek).minus(DatePeriod(days = 7))
            DateRange(start, start.plus(DatePeriod(days = 6)))
        }

        LAST_30_DAYS -> DateRange(today.minus(DatePeriod(days = 29)), today)

        CUSTOM -> requireNotNull(custom) { "CUSTOM needs a range" }
    }
}

/** The first day of the week that contains [date]. */
fun startOfWeek(date: LocalDate, firstDayOfWeek: DayOfWeek): LocalDate {
    val back = (date.dayOfWeek.ordinal - firstDayOfWeek.ordinal + 7) % 7
    return date.minus(DatePeriod(days = back))
}

/** The period the user selected; shared by the overview and the export. */
data class PeriodChoice(val preset: PeriodPreset, val custom: DateRange? = null) {
    init {
        require(preset != PeriodPreset.CUSTOM || custom != null) { "CUSTOM needs a range" }
    }

    fun resolve(today: LocalDate, firstDayOfWeek: DayOfWeek): DateRange = preset.resolve(today, firstDayOfWeek, custom)

    companion object {
        val DEFAULT = PeriodChoice(PeriodPreset.LAST_WEEK)
    }
}
