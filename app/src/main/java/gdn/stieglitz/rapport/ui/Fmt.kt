package gdn.stieglitz.rapport.ui

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.DateRange
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime

/**
 * Locale-aware formatting for the UI. Everything follows the app's current locale, so a
 * change of the system language reformats every screen.
 */
class Fmt(private val resources: Resources, val locale: Locale) {
    private val dayFormat = DateTimeFormatter.ofPattern(bestPattern("EEEMMMd"), locale)
    private val longDayFormat = DateTimeFormatter.ofPattern(bestPattern("EEEEMMMMd"), locale)
    private val shortDateFormat = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)

    private fun bestPattern(skeleton: String): String = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)

    /** "Mon, Dec 15" */
    fun day(date: LocalDate): String = dayFormat.format(date.toJavaLocalDate())

    /** "Monday, December 15" */
    fun longDay(date: LocalDate): String = longDayFormat.format(date.toJavaLocalDate())

    /** "Dec 8, 2026 to Dec 14, 2026" */
    fun range(range: DateRange): String = resources.getString(
        R.string.format_range,
        shortDateFormat.format(range.start.toJavaLocalDate()),
        shortDateFormat.format(range.endInclusive.toJavaLocalDate()),
    )

    /** "07:30" or "7:30 AM" */
    fun time(instant: Instant, zone: TimeZone): String = timeFormat.format(instant.toLocalDateTime(zone).toJavaLocalDateTime())

    /** "1 h 05 min", "45 min" */
    fun duration(duration: Duration): String {
        val minutes = duration.inWholeMinutes
        return if (minutes >= 60) {
            resources.getString(R.string.format_hours_minutes, minutes / 60, minutes % 60)
        } else {
            resources.getString(R.string.format_minutes, minutes)
        }
    }

    /** "5.2 km", "850 m" */
    fun distance(meters: Double): String = if (meters >= 1000) {
        resources.getString(R.string.format_km, decimal(meters / 1000, 1))
    } else {
        resources.getString(R.string.format_m, decimal(meters, 0))
    }

    /** "420 kcal" */
    fun kcal(kcal: Double): String = resources.getString(R.string.format_kcal, decimal(kcal, 0))

    /** "128 bpm" */
    fun bpm(bpm: Long): String = resources.getString(R.string.format_bpm, bpm)

    fun integer(value: Long): String = NumberFormat.getIntegerInstance(locale).format(value)

    fun decimal(value: Double, digits: Int): String = NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = digits
        maximumFractionDigits = digits
    }.format(value)
}

/** The [Fmt] for the current composition's resources and locale. */
@Composable
@ReadOnlyComposable
fun currentFmt(): Fmt {
    // Reading the locale through the composition makes the UI update on a language change
    return Fmt(LocalResources.current, LocalLocale.current.platformLocale)
}
