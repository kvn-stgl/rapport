package gdn.stieglitz.rapport.report.pdf

import android.content.Context
import android.graphics.Canvas
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Sport
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.report.ReportOptions
import gdn.stieglitz.rapport.report.buildReport
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleHeartRate
import gdn.stieglitz.rapport.testing.samplePreviousWeek
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.captureScreenshot
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Golden images of rendered report pages, plus checks on pagination. Pages are drawn on a
 * bitmap canvas: Robolectric has no native PdfDocument, so the file itself is not written here.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfReportRendererTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val week = sampleWeek()
    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val source = FakeActivitySource(activities = week + samplePreviousWeek(), heartRate = week.flatMap(::sampleHeartRate))

    private fun renderer() = PdfReportRenderer(
        context.resources,
        Fmt(context.resources, context.resources.configuration.locales[0]),
    ) { "Example Watch" }

    private fun report(
        level: DetailLevel,
        filter: ActivityFilter = ActivityFilter.NONE,
        comment: String = "",
        compare: Boolean = true,
        fields: Set<ReportField> = ReportField.ALL,
        chartDates: Boolean = false,
    ) = kotlinx.coroutines.runBlocking {
        buildReport(
            loadPeriod(source, range, BERLIN),
            ReportOptions(level, "Alex Example", comment, filter, maxHeartRate = 190, fields = fields, chartDates = chartDates),
            source,
            BERLIN,
            at("2026-12-16T09:00"),
            compareWith = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6)).takeIf { compare },
        )
    }

    /** Draws every page at 1.5x and captures it as `pdf_<name>_<page>.png`. */
    private fun capture(name: String, report: Report): Int {
        val r = renderer()
        val pages = r.layout(report)
        pages.forEachIndexed { i, page ->
            val scale = 1.5f
            val bitmap = createBitmap((PdfReportRenderer.PAGE_WIDTH * scale).toInt(), (PdfReportRenderer.PAGE_HEIGHT * scale).toInt())
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            r.drawPage(canvas, report, page, i, pages.size)
            bitmap.captureScreenshot("pdf_${name}_${i + 1}")
        }
        return pages.size
    }

    @Test
    fun compact() {
        assertEquals(1, capture("compact", report(DetailLevel.COMPACT, compare = false)))
    }

    @Test
    fun standard() {
        val filter = ActivityFilter.NONE.toggle(
            ActivityType.STRENGTH,
        ).toggle(ActivityType.WALKING).toggle(ActivityType.RUNNING).toggle(ActivityType.CYCLING)
        capture("standard", report(DetailLevel.STANDARD, filter, comment = "Week 50, before the 10 km race."))
    }

    @Test
    @Config(qualifiers = "de")
    fun detailed_de() {
        assertTrue(capture("detailed_de", report(DetailLevel.DETAILED)) >= 2)
    }

    @Test
    fun chart_dates() {
        capture("chart_dates", report(DetailLevel.STANDARD, chartDates = true))
    }

    @Test
    @Config(qualifiers = "de")
    fun chart_dates_de() {
        capture("chart_dates_de", report(DetailLevel.STANDARD, chartDates = true))
    }

    @Test
    @Config(qualifiers = "de")
    fun exact_names_de() {
        val sports = mapOf(ActivityType.RUNNING to Sport.TREADMILL, ActivityType.CYCLING to Sport.STATIONARY_BIKE)
        val report = report(DetailLevel.STANDARD)
        val named = report.summary.activities.map { it.copy(sport = sports[it.type]) }
        capture("exact_names_de", report.copy(summary = report.summary.copy(activities = named)))
    }

    @Test
    fun without_time() {
        capture("without_time", report(DetailLevel.DETAILED, fields = setOf(ReportField.DISTANCE)))
    }

    @Test
    fun without_figures() {
        capture("without_figures", report(DetailLevel.STANDARD, fields = emptySet()))
    }

    @Test
    fun `blocks never overflow the page`() {
        val r = renderer()
        val many = (0 until 120).map { i -> week[i % week.size].copy(id = "a$i") }
        val big = report(DetailLevel.STANDARD).let { it.copy(summary = it.summary.copy(activities = many)) }
        val pages = r.layout(big)
        assertTrue(pages.size >= 3)
        pages.forEach { page ->
            val last = page.last()
            assertTrue(last.y + last.block.measure(515f) <= PdfReportRenderer.PAGE_HEIGHT - 40f - 18f + 0.5f)
        }
    }
}
