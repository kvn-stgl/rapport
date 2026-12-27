package gdn.stieglitz.rapport.ui.export

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gdn.stieglitz.rapport.data.ExportFiles
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.data.ReportWriters
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.domain.previous
import gdn.stieglitz.rapport.report.Report
import gdn.stieglitz.rapport.report.ReportOptions
import gdn.stieglitz.rapport.report.buildReport
import java.io.File
import java.io.OutputStream
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** What the user chose on the export screen. */
data class ExportOptions(
    val level: DetailLevel,
    val format: ExportFormat = ExportFormat.PDF,
    val comment: String = "",
    /** Goes up when the app, not the user, changed [comment]: the text field then starts over. */
    val commentResets: Int = 0,
)

sealed interface ExportResult {
    data object None : ExportResult

    data object Working : ExportResult

    data class Done(
        val file: File,
        val format: ExportFormat,
        val range: DateRange,
        val activityCount: Int,
        /** PDF pages for the preview; empty for CSV. */
        val pages: List<Bitmap>,
        /** First lines for the preview; empty for PDF. */
        val csvPreview: String,
    ) : ExportResult

    data class Failed(val reason: Reason) : ExportResult {
        enum class Reason { NO_PERMISSION, UNAVAILABLE, RATE_LIMITED, WRITE }
    }
}

/** Callbacks into the platform for the slow, Android-bound parts, so tests can replace them. */
interface ExportBackend {
    suspend fun write(name: String, format: ExportFormat, content: (OutputStream) -> Unit): File

    fun fileName(range: DateRange, format: ExportFormat): String

    suspend fun preview(file: File, format: ExportFormat): Pair<List<Bitmap>, String>

    suspend fun copyTo(file: File, destination: Uri)

    /** Best effort: deletes a document the save dialog created but that got no content. */
    suspend fun discard(destination: Uri)

    fun writePdf(report: Report, out: OutputStream)

    fun writeCsv(report: Report, out: OutputStream)
}

class ExportViewModel(
    private val source: ActivitySource,
    val period: MutableStateFlow<PeriodChoice>,
    private val filter: StateFlow<ActivityFilter>,
    private val settings: StateFlow<Settings>,
    private val backend: ExportBackend,
    private val clock: Clock,
    private val zone: () -> TimeZone,
    private val firstDayOfWeek: () -> DayOfWeek,
) : ViewModel() {

    private val _options = MutableStateFlow(ExportOptions(level = settings.value.detailLevel))
    val options: StateFlow<ExportOptions> = _options.asStateFlow()

    /** True once the user picked a level here; until then it follows the default from the settings. */
    private var levelChosen = false

    init {
        // Settings arrive asynchronously after a cold start and may change while this screen lives
        viewModelScope.launch {
            settings.collect { s -> if (!levelChosen) _options.update { it.copy(level = s.detailLevel) } }
        }
    }

    /** Runs after the fields below exist: a report made with other contents must not be shared by mistake. */
    private fun dropResultWhenContentsChange() = viewModelScope.launch {
        settings.map { Triple(it.compareInReport, it.reportFields, it.chartDatesInReport) }.distinctUntilChanged().drop(1).collect {
            when (_result.value) {
                is ExportResult.Done -> _result.value = ExportResult.None

                // Started with the old choice, for example before the settings were loaded
                ExportResult.Working -> create()

                else -> Unit
            }
        }
    }

    private val _result = MutableStateFlow<ExportResult>(ExportResult.None)
    val result: StateFlow<ExportResult> = _result.asStateFlow()

    /** One-off message after saving, shown as a snackbar. */
    private val _saved = MutableStateFlow<Boolean?>(null)
    val saved: StateFlow<Boolean?> = _saved.asStateFlow()

    private var job: Job? = null

    init {
        dropResultWhenContentsChange()
    }

    val activeFilter: StateFlow<ActivityFilter> get() = filter

    fun today() = clock.todayIn(zone())

    fun range(choice: PeriodChoice = period.value): DateRange = choice.resolve(today(), firstDayOfWeek())

    fun update(change: (ExportOptions) -> ExportOptions) {
        val before = _options.value.level
        _options.update(change)
        if (_options.value.level != before) levelChosen = true
        // A finished export no longer matches the new options
        if (_result.value !is ExportResult.Working) _result.value = ExportResult.None
    }

    fun selectPeriod(choice: PeriodChoice) {
        period.value = choice
        if (_result.value !is ExportResult.Working) _result.value = ExportResult.None
    }

    /** Creates the PDF for [range] right away, for the weekly reminder. */
    fun createFor(range: DateRange) {
        // "Last week" unless the reminder was tapped so late that it means an older week
        period.value = PeriodChoice.DEFAULT.takeIf { range(it) == range } ?: PeriodChoice(PeriodPreset.CUSTOM, range)
        val level = if (levelChosen) _options.value.level else settings.value.detailLevel
        // A comment was written for another report and must not end up in this one unseen
        _options.update { it.copy(format = ExportFormat.PDF, level = level, comment = "", commentResets = it.commentResets + 1) }
        create()
    }

    fun create() {
        val previous = job
        job = viewModelScope.launch {
            _result.value = ExportResult.Working
            // Writing a file does not stop when cancelled, and both would use the same file
            withContext(NonCancellable) { previous?.cancelAndJoin() }
            _result.value = try {
                export()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SourceException) {
                ExportResult.Failed(
                    when (e.reason) {
                        SourceException.Reason.PERMISSION -> ExportResult.Failed.Reason.NO_PERMISSION
                        SourceException.Reason.RATE_LIMITED -> ExportResult.Failed.Reason.RATE_LIMITED
                        SourceException.Reason.UNAVAILABLE -> ExportResult.Failed.Reason.UNAVAILABLE
                    },
                )
            } catch (e: Exception) {
                Log.w("Export", "Export failed", e)
                ExportResult.Failed(ExportResult.Failed.Reason.WRITE)
            }
        }
    }

    private suspend fun export(): ExportResult {
        if (source.availability() != SourceAvailability.AVAILABLE) return ExportResult.Failed(ExportResult.Failed.Reason.UNAVAILABLE)
        if (!source.access().canReadActivities) return ExportResult.Failed(ExportResult.Failed.Reason.NO_PERMISSION)
        val zone = zone()
        val choice = period.value
        val range = range(choice)
        val opts = _options.value
        val s = settings.value
        val data = loadPeriod(source, range, zone)
        val report = buildReport(
            data = data,
            options = ReportOptions(
                level = opts.level,
                name = s.reportName,
                comment = opts.comment,
                filter = filter.value,
                maxHeartRate = s.effectiveMaxHeartRate,
                fields = s.reportFields,
                chartDates = s.chartDatesInReport,
            ),
            source = source,
            zone = zone,
            now = clock.now(),
            // The CSV lists activities only, without totals to compare
            compareWith = if (opts.format == ExportFormat.PDF && s.compareInReport) choice.preset.previous(range) else null,
        )
        val file = backend.write(backend.fileName(range, opts.format), opts.format) { out ->
            when (opts.format) {
                ExportFormat.PDF -> backend.writePdf(report, out)
                ExportFormat.CSV -> backend.writeCsv(report, out)
            }
        }
        val (pages, csv) = backend.preview(file, opts.format)
        return ExportResult.Done(file, opts.format, range, report.summary.count, pages, csv)
    }

    /** Copies the finished export to a location picked with the system file dialog. */
    fun saveTo(destination: Uri) {
        val done = _result.value as? ExportResult.Done
        viewModelScope.launch {
            if (done == null) {
                // The export is gone (process restarted while the dialog was open), but the
                // dialog already created the file: remove it and tell the user
                backend.discard(destination)
                _saved.value = false
                return@launch
            }
            _saved.value = try {
                backend.copyTo(done.file, destination)
                true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("Export", "Saving failed", e)
                false
            }
        }
    }

    fun savedMessageShown() {
        _saved.value = null
    }
}

/** The real backend: files in the cache, renderers in the app language. */
class AndroidExportBackend(private val files: ExportFiles, private val writers: ReportWriters, private val previewWidthPx: Int) :
    ExportBackend {
    override suspend fun write(name: String, format: ExportFormat, content: (OutputStream) -> Unit) = files.write(name, content)

    override fun fileName(range: DateRange, format: ExportFormat) = files.fileName(range, format)

    override suspend fun discard(destination: Uri) = files.discard(destination)

    override suspend fun preview(file: File, format: ExportFormat): Pair<List<Bitmap>, String> = when (format) {
        ExportFormat.PDF -> writers.previewPdf(file, previewWidthPx) to ""
        ExportFormat.CSV -> emptyList<Bitmap>() to writers.previewCsv(file)
    }

    override suspend fun copyTo(file: File, destination: Uri) {
        files.copyTo(file, destination)
    }

    override fun writePdf(report: Report, out: OutputStream) {
        writers.writePdf(report, out)
    }

    override fun writeCsv(report: Report, out: OutputStream) = writers.writeCsv(report, out)
}
