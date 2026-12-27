package gdn.stieglitz.rapport.ui.export

import android.graphics.Bitmap
import android.net.Uri
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleWeek
import java.io.File
import java.io.OutputStream
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun `the weekly reminder creates a pdf with the stored detail level`() = runTest(dispatcher) {
        val vm = vm()
        vm.update { it.copy(format = ExportFormat.CSV, comment = "for another report") }
        period.value = PeriodChoice(PeriodPreset.THIS_WEEK)
        // Stored settings arriving in the same moment as the tap, as after a cold start
        settings.value = settings.value.copy(detailLevel = DetailLevel.COMPACT)
        vm.createFor(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)))
        assertEquals(DetailLevel.COMPACT, vm.options.value.level)
        assertEquals("", vm.options.value.comment)
        advanceUntilIdle()
        assertEquals(PeriodChoice.DEFAULT, period.value)
        assertEquals("rapport_2026-12-07_2026-12-13.pdf", (vm.result.value as ExportResult.Done).file.name)
    }

    @Test
    fun `a second export waits until the first has stopped writing`() = runTest(dispatcher) {
        val writing = CompletableDeferred<Unit>()
        backend.blockFirstWrite = writing
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        vm.createFor(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)))
        advanceUntilIdle()
        assertEquals(1, backend.writes)
        assertEquals(ExportResult.Working, vm.result.value)
        writing.complete(Unit)
        advanceUntilIdle()
        assertEquals(2, backend.writes)
        assertTrue(vm.result.value is ExportResult.Done)
    }

    @Test
    fun `a reminder tapped a week late still means its own week`() = runTest(dispatcher) {
        val vm = vm()
        val week = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6))
        vm.createFor(week)
        advanceUntilIdle()
        assertEquals(PeriodChoice(PeriodPreset.CUSTOM, week), period.value)
        assertEquals(week, (vm.result.value as ExportResult.Done).range)
    }

    @Test
    fun `the comparison can be turned off, which drops a report that has it`() = runTest(dispatcher) {
        source.activities += activity("2026-12-01T18:00")
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertNotNull(backend.pdfReports.last().comparison)

        settings.value = settings.value.copy(compareInReport = false)
        advanceUntilIdle()
        assertEquals(ExportResult.None, vm.result.value)
        source.activityQueries.clear()
        vm.create()
        advanceUntilIdle()
        assertNull(backend.pdfReports.last().comparison)
        assertEquals("the days before are not even read", 1, source.activityQueries.size)
    }

    @Test
    fun `turning the comparison off while a report is made starts over`() = runTest(dispatcher) {
        source.activities += activity("2026-12-01T18:00")
        val writing = CompletableDeferred<Unit>()
        backend.blockFirstWrite = writing
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        settings.value = settings.value.copy(compareInReport = false)
        writing.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.result.value is ExportResult.Done)
        assertNull(backend.pdfReports.last().comparison)
    }

    @Test
    fun `hidden figures reach the report, and hiding one drops a finished report`() = runTest(dispatcher) {
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertEquals(ReportField.ALL, backend.pdfReports.last().fields)

        settings.value = settings.value.copy(reportFields = ReportField.ALL - ReportField.CALORIES)
        advanceUntilIdle()
        assertEquals(ExportResult.None, vm.result.value)
        vm.create()
        advanceUntilIdle()
        assertEquals(setOf(ReportField.ACTIVE_TIME, ReportField.DISTANCE), backend.pdfReports.last().fields)
    }

    @Test
    fun `the dates in the chart reach the report, and turning them on drops a finished report`() = runTest(dispatcher) {
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertEquals(false, backend.pdfReports.last().chartDates)

        settings.value = settings.value.copy(chartDatesInReport = true)
        advanceUntilIdle()
        assertEquals(ExportResult.None, vm.result.value)
        vm.create()
        advanceUntilIdle()
        assertEquals(true, backend.pdfReports.last().chartDates)
    }

    @Test
    fun `leaving out an activity drops a finished report, and the next one is without it`() = runTest(dispatcher) {
        val vm = vm()
        vm.create()
        vm.openPicker()
        assertEquals(ActivityPicker.Loading, vm.picker.value)
        advanceUntilIdle()
        val list = vm.picker.value as ActivityPicker.Ready
        assertEquals(backend.pdfReports.last().summary.activities, list.activities)

        val left = list.activities.first()
        vm.setIncluded(left, false)
        advanceUntilIdle()
        assertEquals(ExportResult.None, vm.result.value)
        assertEquals(1, vm.excludedCount(vm.excluded.value, vm.range()))
        assertEquals(0, vm.excludedCount(vm.excluded.value, vm.range(PeriodChoice(PeriodPreset.THIS_WEEK))))
        vm.create()
        advanceUntilIdle()
        assertEquals(list.activities - left, backend.pdfReports.last().summary.activities)

        vm.includeAll()
        assertEquals(Exclusions.NONE, vm.excluded.value)
    }

    @Test
    fun `leaving out an activity while a report is made starts over`() = runTest(dispatcher) {
        val writing = CompletableDeferred<Unit>()
        backend.blockFirstWrite = writing
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        vm.setIncluded(sampleWeek().first(), false)
        writing.complete(Unit)
        advanceUntilIdle()
        assertTrue(vm.result.value is ExportResult.Done)
        assertTrue(sampleWeek().first() !in backend.pdfReports.last().summary.activities)
    }

    @Test
    fun `nothing is exported when every activity is left out`() = runTest(dispatcher) {
        val vm = vm()
        sampleWeek().forEach { vm.setIncluded(it, false) }
        vm.create()
        advanceUntilIdle()
        assertEquals(ExportResult.Failed(ExportResult.Failed.Reason.ALL_EXCLUDED), vm.result.value)
        assertEquals(0, backend.writes)
        vm.setIncluded(sampleWeek().first(), true)
        advanceUntilIdle()
        assertEquals(ExportResult.None, vm.result.value)

        // A period in which nothing was recorded still gives a report that says so
        source.activities = emptyList()
        vm.create()
        advanceUntilIdle()
        assertTrue(vm.result.value is ExportResult.Done)
    }

    @Test
    fun `the weekly reminder closes the list of another period`() = runTest(dispatcher) {
        val vm = vm()
        vm.openPicker()
        advanceUntilIdle()
        vm.createFor(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)))
        advanceUntilIdle()
        assertNull(vm.picker.value)
    }

    @Test
    fun `the list follows the filter and reports errors`() = runTest(dispatcher) {
        filter.value = ActivityFilter.NONE.toggle(ActivityType.WALKING)
        val vm = vm()
        vm.openPicker()
        advanceUntilIdle()
        assertTrue((vm.picker.value as ActivityPicker.Ready).activities.all { it.type == ActivityType.WALKING })
        source.failWith = SourceException.Reason.RATE_LIMITED
        vm.openPicker()
        advanceUntilIdle()
        assertEquals(ActivityPicker.Failed(ExportResult.Failed.Reason.RATE_LIMITED), vm.picker.value)
        vm.closePicker()
        assertNull(vm.picker.value)
    }

    @Test
    fun `clearing the filter drops a finished report, and the next one has everything`() = runTest(dispatcher) {
        filter.value = ActivityFilter.NONE.toggle(ActivityType.WALKING)
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        assertTrue(backend.pdfReports.last().filter.isActive)

        vm.clearFilter()
        assertEquals(ActivityFilter.NONE, filter.value)
        assertEquals(ExportResult.None, vm.result.value)
        vm.create()
        advanceUntilIdle()
        assertEquals(sampleWeek().size, backend.pdfReports.last().summary.count)
    }

    @Test
    fun `changing the period or an option while a report is made starts over`() = runTest(dispatcher) {
        val writing = CompletableDeferred<Unit>()
        backend.blockFirstWrite = writing
        val vm = vm()
        vm.create()
        advanceUntilIdle()
        vm.selectPeriod(PeriodChoice(PeriodPreset.THIS_WEEK))
        vm.update { it.copy(comment = "New") }
        writing.complete(Unit)
        advanceUntilIdle()
        assertEquals(vm.range(), (vm.result.value as ExportResult.Done).range)
        assertEquals("New", backend.pdfReports.last().comment)

        // Picking what is already selected keeps the finished report
        vm.selectPeriod(PeriodChoice(PeriodPreset.THIS_WEEK))
        vm.update { it.copy(comment = "New") }
        assertTrue(vm.result.value is ExportResult.Done)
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
        var writes = 0

        /** Keeps the first write going, even when cancelled, like a blocking file write. */
        var blockFirstWrite: CompletableDeferred<Unit>? = null

        override suspend fun write(name: String, format: ExportFormat, content: (OutputStream) -> Unit): File {
            if (writes++ == 0) blockFirstWrite?.let { withContext(NonCancellable) { it.await() } }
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
