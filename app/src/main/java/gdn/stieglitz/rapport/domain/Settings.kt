package gdn.stieglitz.rapport.domain

import kotlinx.datetime.DayOfWeek

/** User settings. Null values mean "follow the device" or "use the default". */
data class Settings(
    /** Null: the first day of the week of the device locale. */
    val firstDayOfWeek: DayOfWeek? = null,
    /** Null: [HeartRateZones.DEFAULT_MAX_BPM]. */
    val maxHeartRate: Int? = null,
    val detailLevel: DetailLevel = DetailLevel.STANDARD,
    /** Shown in the report header, e.g. the athlete's name. Empty: no name. */
    val reportName: String = "",
    /** Use the wallpaper colors on Android 12+. */
    val dynamicColor: Boolean = true,
    val reminder: WeeklyReminder = WeeklyReminder(),
    /** Show the change against the period before in the PDF; the overview always does. */
    val compareInReport: Boolean = true,
    /** Show the date next to the weekday in the day chart of the PDF. */
    val chartDatesInReport: Boolean = false,
    /** The figures a report (PDF and CSV) shows; the app itself always shows all. */
    val reportFields: Set<ReportField> = ReportField.ALL,
    /** Shows the debug destination and the raw data of an activity. */
    val developerMode: Boolean = false,
) {
    val effectiveMaxHeartRate: Int get() = maxHeartRate ?: HeartRateZones.DEFAULT_MAX_BPM

    companion object {
        val MAX_HEART_RATE_RANGE = 120..230
        const val REPORT_NAME_MAX_LENGTH = 60
    }
}

/** Figures that can be left out of a report. Stored codes are the enum names: never rename an entry. */
enum class ReportField {
    ACTIVE_TIME,
    DISTANCE,
    CALORIES,
    ;

    companion object {
        val ALL: Set<ReportField> = entries.toSet()
    }
}

/**
 * How much a report contains. Stored codes are the enum names: never rename an entry.
 *
 * - [COMPACT]: one page with the totals and a table of all activities.
 * - [STANDARD]: adds the day chart and the breakdown by activity type.
 * - [DETAILED]: adds one section per activity with heart rate curve, zones and segments.
 */
enum class DetailLevel { COMPACT, STANDARD, DETAILED }
