package gdn.stieglitz.rapport.report

import gdn.stieglitz.rapport.domain.ActivityMetrics
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Sport
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.activity
import kotlin.time.Duration.Companion.minutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvWriterTest {
    private val labels = CsvLabels(
        header = (1..CsvLabels.COLUMNS).map { "c$it" },
        typeLabel = { it.name.lowercase() },
        activityLabel = { (it.sport?.name ?: it.type.name).lowercase() },
        appName = { "App($it)" },
    )

    private val run = activity(
        "2026-12-08T07:30",
        34.minutes,
        ActivityType.RUNNING,
        title = "Morning, easy",
        metrics = ActivityMetrics(distanceMeters = 6123.0, activeKcal = 402.6, avgHeartRate = 148, maxHeartRate = 171),
        sourceApp = "com.example.watch",
    )

    private fun rows(format: CsvFormat, vararg activities: gdn.stieglitz.rapport.domain.Activity) =
        CsvWriter(format, labels).write(activities.toList(), BERLIN).removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }

    @Test
    fun `starts with a byte order mark and a header`() {
        val text = CsvWriter(CsvFormat.forDecimalComma(false), labels).write(emptyList(), BERLIN)
        assertTrue(text.startsWith("\uFEFFc1,c2,"))
    }

    @Test
    fun `comma format uses dots and quotes values with commas`() {
        val row = rows(CsvFormat.forDecimalComma(false), run)[1]
        assertEquals("2026-12-08,07:30,08:04,running,running,\"Morning, easy\",34,6.12,403,148,171,,,App(com.example.watch),", row)
    }

    @Test
    fun `the exact sport stands next to its group`() {
        val match = activity("2026-12-08T07:30", type = ActivityType.RACKET_SPORTS).copy(sport = Sport.TENNIS)
        assertTrue(rows(CsvFormat.forDecimalComma(false), match)[1].contains(",racket_sports,tennis,"))
    }

    @Test
    fun `hidden figures lose their column, in the header too`() {
        val text = CsvWriter(CsvFormat.forDecimalComma(false), labels).write(listOf(run), BERLIN, setOf(ReportField.DISTANCE))
        val (header, row) = text.removePrefix("\uFEFF").split("\r\n")
        assertEquals("c1,c2,c3,c4,c5,c6,c8,c10,c11,c12,c13,c14,c15", header)
        assertEquals("2026-12-08,07:30,08:04,running,running,\"Morning, easy\",6.12,148,171,,,App(com.example.watch),", row)
    }

    @Test
    fun `semicolon format uses decimal commas`() {
        val row = rows(CsvFormat.forDecimalComma(true), run)[1]
        assertEquals("2026-12-08;07:30;08:04;running;running;Morning, easy;34;6,12;403;148;171;;;App(com.example.watch);", row)
    }

    @Test
    fun `escapes quotes and line breaks`() {
        val a = activity("2026-12-08T07:30", title = "Say \"hi\"", notes = "line one\nline two")
        val row = CsvWriter(CsvFormat.forDecimalComma(false), labels).write(listOf(a), BERLIN)
        assertTrue(row.contains("\"Say \"\"hi\"\"\""))
        assertTrue(row.contains("\"line one\nline two\""))
    }

    @Test
    fun `neutralizes values that a spreadsheet would run as a formula`() {
        val a = activity("2026-12-08T07:30", title = "=HYPERLINK(\"x\")")
        val row = rows(CsvFormat.forDecimalComma(false), a)[1]
        assertTrue(row, row.contains("\"'=HYPERLINK(\"\"x\"\")\""))
    }

    @Test
    fun `neutralizes formulas behind leading spaces and in full width`() {
        val spaced = activity("2026-12-08T07:30", title = "  =1+1")
        val wide = activity("2026-12-09T07:30", title = "\uFF1D1+1")
        val r = rows(CsvFormat.forDecimalComma(false), spaced, wide)
        assertTrue(r[1], r[1].contains(",'  =1+1,"))
        assertTrue(r[2], r[2].contains(",'\uFF1D1+1,"))
    }

    @Test
    fun `leaves ordinary text alone`() {
        val a = activity("2026-12-08T07:30", title = "Easy run - with friends")
        assertTrue(rows(CsvFormat.forDecimalComma(false), a)[1].contains(",Easy run - with friends,"))
    }

    @Test
    fun `rows are sorted by start`() {
        val late = activity("2026-12-09T10:00")
        val early = activity("2026-12-07T10:00")
        val r = rows(CsvFormat.forDecimalComma(false), late, early)
        assertTrue(r[1].startsWith("2026-12-07"))
        assertTrue(r[2].startsWith("2026-12-09"))
    }
}
