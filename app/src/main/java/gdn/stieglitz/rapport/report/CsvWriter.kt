package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.day
import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Writes one row per activity. Pure Kotlin.
 *
 * Spreadsheets disagree on CSV: Excel uses the delimiter of the system's region (a semicolon
 * where the comma is the decimal separator, as in Germany). [CsvFormat.forDecimalComma]
 * picks the matching pair, so the file opens in columns with a double click. Dates are ISO
 * (2026-12-07) and times 24 h, which every spreadsheet understands. Numbers have no
 * thousands separators.
 */
class CsvWriter(private val format: CsvFormat, private val labels: CsvLabels) {

    /** Columns of figures that are not in [fields] are left out. */
    fun write(activities: List<Activity>, zone: TimeZone, fields: Set<ReportField> = ReportField.ALL): String = buildString {
        fun List<String>.shown() = filterIndexed { i, _ -> COLUMN_FIELDS[i]?.let { it in fields } ?: true }
        // A BOM makes Excel read UTF-8 (umlauts) correctly; other tools ignore it
        append('\uFEFF')
        appendRow(labels.header.shown())
        activities.sortedBy { it.start }.forEach { appendRow(row(it, zone).shown()) }
    }

    private fun row(a: Activity, zone: TimeZone): List<String> {
        val m = a.metrics
        // Positions matter for the header and COLUMN_FIELDS
        return listOf(
            a.day(zone).toString(),
            a.start.toLocalDateTime(zone).time.hhmm(),
            a.end.toLocalDateTime(zone).time.hhmm(),
            labels.typeLabel(a.type),
            labels.activityLabel(a),
            a.title.orEmpty(),
            a.duration.inWholeMinutes.toString(),
            m.distanceMeters?.let { number(it / 1000, 2) }.orEmpty(),
            m.kcal?.let { it.roundToLong().toString() }.orEmpty(),
            m.avgHeartRate?.toString().orEmpty(),
            m.maxHeartRate?.toString().orEmpty(),
            m.steps?.toString().orEmpty(),
            m.elevationGainMeters?.let { it.roundToLong().toString() }.orEmpty(),
            a.sourceApp?.let(labels.appName).orEmpty(),
            a.notes.orEmpty(),
        )
    }

    private fun LocalTime.hhmm() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    /** Fixed decimals without java.util formatting, so this stays multiplatform. */
    private fun number(value: Double, digits: Int): String {
        var factor = 1L
        repeat(digits) { factor *= 10 }
        val scaled = (value * factor).roundToLong()
        val sign = if (scaled < 0) "-" else ""
        val whole = abs(scaled) / factor
        val fraction = (abs(scaled) % factor).toString().padStart(digits, '0')
        val separator = if (format.decimalComma) ',' else '.'
        return if (digits == 0) "$sign$whole" else "$sign$whole$separator$fraction"
    }

    private fun StringBuilder.appendRow(cells: List<String>) {
        cells.joinTo(this, separator = format.delimiter.toString()) { escape(it) }
        append("\r\n")
    }

    /** RFC 4180 quoting, plus a guard against spreadsheet formula injection. */
    private fun escape(raw: String): String {
        // A title like "=HYPERLINK(...)" must not run as a formula when the file is opened.
        // Some spreadsheets skip leading spaces before a formula, so those count too.
        val value = if (raw.startsFormula() || raw.trimStart().startsFormula()) "'$raw" else raw
        val needsQuotes = value.any { it == format.delimiter || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + value.replace("\"", "\"\"") + "\"" else value
    }

    private fun String.startsFormula() = isNotEmpty() && this[0] in FORMULA_START

    private companion object {
        /** With the full width forms (U+FF1D and so on), which some spreadsheets read as ASCII. */
        val FORMULA_START = setOf('=', '+', '-', '@', '\t', '\r', '\uFF1D', '\uFF0B', '\uFF0D', '\uFF20')

        /** Columns the user can leave out, by position. */
        val COLUMN_FIELDS = mapOf(6 to ReportField.ACTIVE_TIME, 7 to ReportField.DISTANCE, 8 to ReportField.CALORIES)
    }
}

data class CsvFormat(val delimiter: Char, val decimalComma: Boolean) {
    companion object {
        fun forDecimalComma(decimalComma: Boolean) = if (decimalComma) CsvFormat(';', true) else CsvFormat(',', false)
    }
}

/** Localized texts for the CSV, provided by the platform layer. */
class CsvLabels(
    /** Column titles in the order of [CsvWriter]'s columns (15). */
    val header: List<String>,
    /** The group, as in the filter and the totals. */
    val typeLabel: (ActivityType) -> String,
    /** The most exact name of the activity. */
    val activityLabel: (Activity) -> String,
    val appName: (String) -> String,
) {
    init {
        require(header.size == COLUMNS) { "expected $COLUMNS column titles, got ${header.size}" }
    }

    companion object {
        const val COLUMNS = 15
    }
}
