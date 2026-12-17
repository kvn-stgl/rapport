package gdn.stieglitz.rapport.ui.export

import android.graphics.Bitmap
import android.net.Uri
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleWeek
import java.io.File
import java.io.OutputStream
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Robolectric for a real [Uri]. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ExportViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val source = FakeActivitySource(activities = sampleWeek())
    private val period = MutableStateFlow(PeriodChoice.DEFAULT)
    private val filter = MutableStateFlow(ActivityFilter.NONE)
    private val settings = MutableStateFlow(Settings(detailLevel = DetailLevel.DETAILED, reportName = "Alex"))
    private val backend = FakeBackend()
    private val clock = object : Clock {
        override fun now(): Instant = at("2026-12-16T09:00")
    }

    private fun vm() = ExportViewModel(source, period, filter, settings, backend, clock, { BERLIN }, { DayOfWeek.MONDAY })

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `starts with the detail level from the settings`() {
        assertEquals(DetailLevel.DETAILED, vm().options.value.level)
    }

    @Test
    fun `creates a pdf of last week with the shared filter`() = runTest(dispatcher) {
        filter.value = ActivityFilter.NONE.toggle(ActivityType.WALKING)
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        val done = vm.result.value as ExportResult.Done
        assertEquals("rapport_2026-12-07_2026-12-13.pdf", done.file.name)
        assertEquals(DateRange(kotlinx.datetime.LocalDate(2026, 12, 7), kotlinx.datetime.LocalDate(2026, 12, 13)), done.range)
        val report = backend.pdfReports.single()
        assertTrue(report.summary.activities.all { it.type == ActivityType.WALKING })
        assertEquals(report.summary.count, done.activityCount)
        assertEquals("Alex", report.name)
        assertEquals(report.summary.count, report.details.size)
    }

    @Test
    fun `csv uses the csv writer`() = runTest(dispatcher) {
        val vm = vm()
        vm.update { it.copy(format = ExportFormat.CSV) }
        vm.create()
        advanceUntilIdle()
        assertEquals(ExportFormat.CSV, (vm.result.value as ExportResult.Done).format)
        assertEquals(1, backend.csvReports.size)
        assertTrue(backend.pdfReports.isEmpty())
    }

    @Test
    fun `changing options or period clears a finished export`() = runTest(dispatcher) {
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        vm.update { it.copy(comment = "x") }
        assertEquals(ExportResult.None, vm.result.value)
        vm.create()
        advanceUntilIdle()
        vm.selectPeriod(PeriodChoice(PeriodPreset.THIS_WEEK))
        assertEquals(ExportResult.None, vm.result.value)
        assertEquals(PeriodPreset.THIS_WEEK, period.value.preset)
    }

    @Test
    fun `missing permission is reported`() = runTest(dispatcher) {
        source.access = SourceAccess(canReadActivities = false, missingOptional = emptySet(), historyLimited = false)
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertEquals(ExportResult.Failed(ExportResult.Failed.Reason.NO_PERMISSION), vm.result.value)
    }

    @Test
    fun `source errors and write errors are reported`() = runTest(dispatcher) {
        source.failWith = SourceException.Reason.RATE_LIMITED
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertEquals(ExportResult.Failed(ExportResult.Failed.Reason.RATE_LIMITED), vm.result.value)
        source.failWith = null
        backend.failWrite = true
        vm.create()
        advanceUntilIdle()
        assertEquals(ExportResult.Failed(ExportResult.Failed.Reason.WRITE), vm.result.value)
    }

    @Test
    fun `detail level follows the settings until the user picks one`() = runTest(dispatcher) {
        val vm = vm()
        advanceUntilIdle()
        settings.value = settings.value.copy(detailLevel = DetailLevel.COMPACT)
        advanceUntilIdle()
        assertEquals(DetailLevel.COMPACT, vm.options.value.level)
        vm.update { it.copy(level = DetailLevel.STANDARD) }
        settings.value = settings.value.copy(detailLevel = DetailLevel.DETAILED)
        advanceUntilIdle()
        assertEquals(DetailLevel.STANDARD, vm.options.value.level)
    }

    @Test
    fun `saving without a finished export removes the created file and reports it`() = runTest(dispatcher) {
        val vm = vm()
        val uri = Uri.parse("content://test/documents/1")
        vm.saveTo(uri)
        advanceUntilIdle()
        assertEquals(false, vm.saved.value)
        assertEquals(listOf(uri), backend.discarded)
    }

    private class FakeBackend : ExportBackend {
        val pdfReports = mutableListOf<Report>()
        val csvReports = mutableListOf<Report>()
        var failWrite = false

        override suspend fun write(name: String, format: ExportFormat, content: (OutputStream) -> Unit): File {
            if (failWrite) throw java.io.IOException("disk full")
            content(OutputStream.nullOutputStream())
            return File(name)
        }

        override fun fileName(range: DateRange, format: ExportFormat) = "rapport_${range.start}_${range.endInclusive}.${format.extension}"

        override suspend fun preview(file: File, format: ExportFormat): Pair<List<Bitmap>, String> = emptyList<Bitmap>() to ""

        override suspend fun copyTo(file: File, destination: Uri) = Unit

        val discarded = mutableListOf<Uri>()

        override suspend fun discard(destination: Uri) {
            discarded += destination
        }

        override fun writePdf(report: Report, out: OutputStream) {
            pdfReports += report
        }

        override fun writeCsv(report: Report, out: OutputStream) {
            csvReports += report
        }
    }
}
