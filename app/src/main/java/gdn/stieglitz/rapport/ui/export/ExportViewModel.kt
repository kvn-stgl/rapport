package gdn.stieglitz.rapport.ui.export

import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gdn.stieglitz.rapport.data.ExportFiles
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.data.ReportWriters
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.filtered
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
    /** Goes up when the app, not the user, started a new report: an open dialog belongs to the one before. */
    val resets: Int = 0,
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
        enum class Reason {
            NO_PERMISSION,
            UNAVAILABLE,
            RATE_LIMITED,
            WRITE,

            /** The user left out every activity; an empty report would claim that nothing was recorded. */
            ALL_EXCLUDED,
        }
    }
}

/** The list to leave out single activities. */
sealed interface ActivityPicker {
    data object Loading : ActivityPicker

    data class Failed(val reason: ExportResult.Failed.Reason) : ActivityPicker

    data class Ready(
        /** Those the export would contain with nothing left out. */
        val activities: List<Activity>,
        val duplicates: Map<String, List<Activity>>,
        val zone: TimeZone,
    ) : ActivityPicker {
        fun isExcluded(activity: Activity, excluded: Exclusions) = excluded.contains(activity, duplicates[activity.id].orEmpty())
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
    private val filter: MutableStateFlow<ActivityFilter>,
    private val settings: StateFlow<Settings>,
    private val backend: ExportBackend,
    private val clock: Clock,
    private val zone: () -> TimeZone,
    private val firstDayOfWeek: () -> DayOfWeek,
    private val exclusions: MutableStateFlow<Exclusions> = MutableStateFlow(Exclusions.NONE),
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
    private fun dropResultWhenContentsChange() {
        // Not combined into one flow: that would deliver a change later, when a running export may have finished
        viewModelScope.launch {
            settings.map { Triple(it.compareInReport, it.reportFields, it.chartDatesInReport) }
                .distinctUntilChanged()
                .drop(1)
                .collect { contentsChanged() }
        }
        viewModelScope.launch { exclusions.drop(1).collect { contentsChanged() } }
    }

    private fun contentsChanged() {
        when (_result.value) {
            is ExportResult.Done, ExportResult.Failed(ExportResult.Failed.Reason.ALL_EXCLUDED) -> _result.value = ExportResult.None

            // Started with the old choice, for example before the settings were loaded
            ExportResult.Working -> create()

            else -> Unit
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

    val activeFilter: StateFlow<ActivityFilter> = filter.asStateFlow()

    /** The overview shares the filter, so this clears it there too. */
    fun clearFilter() {
        filter.value = ActivityFilter.NONE
        contentsChanged()
    }

    val excluded: StateFlow<Exclusions> = exclusions.asStateFlow()

    private val _picker = MutableStateFlow<ActivityPicker?>(null)

    /** Null while the list is closed. */
    val picker: StateFlow<ActivityPicker?> = _picker.asStateFlow()

    private var pickerJob: Job? = null

    /** Opens the list with the activities of the period, read anew so that it matches the export. */
    fun openPicker() {
        pickerJob?.cancel()
        _picker.value = ActivityPicker.Loading
        pickerJob = viewModelScope.launch {
            _picker.value = try {
                loadPicker()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SourceException) {
                ActivityPicker.Failed(e.reason.toFailure())
            } catch (e: Exception) {
                // Health Connect may fail in ways it does not document
                Log.w("Export", "Loading activities failed", e)
                ActivityPicker.Failed(ExportResult.Failed.Reason.UNAVAILABLE)
            }
        }
    }

    private suspend fun loadPicker(): ActivityPicker {
        findProblem()?.let { return ActivityPicker.Failed(it) }
        val zone = zone()
        val data = loadPeriod(source, range(), zone)
        val all = data.summary.activities
        // Dropped selections as in buildReport, so the list shows what the export would contain
        val shown = filter.value.restrictTo(all.map { it.type }.toSet(), all.mapNotNull { it.sourceApp }.toSet())
        return ActivityPicker.Ready(data.filtered(shown, zone).activities, data.duplicates, zone)
    }

    fun closePicker() {
        pickerJob?.cancel()
        _picker.value = null
    }

    fun setIncluded(activity: Activity, included: Boolean) {
        val duplicates = (_picker.value as? ActivityPicker.Ready)?.duplicates?.get(activity.id).orEmpty()
        exclusions.update { it.set(activity, included, duplicates) }
    }

    /** Brings back everything in the open list; other periods keep their choice. */
    fun includeAll() {
        val list = _picker.value as? ActivityPicker.Ready ?: return
        exclusions.update { list.activities.fold(it) { acc, a -> acc.include(a, list.duplicates[a.id].orEmpty()) } }
    }

    fun excludedCount(excluded: Exclusions, range: DateRange): Int = excluded.countIn(range, zone())

    fun today() = clock.todayIn(zone())

    fun range(choice: PeriodChoice = period.value): DateRange = choice.resolve(today(), firstDayOfWeek())

    fun update(change: (ExportOptions) -> ExportOptions) {
        val before = _options.value
        _options.update(change)
        if (_options.value.level != before.level) levelChosen = true
        if (_options.value != before) choiceChanged()
    }

    fun selectPeriod(choice: PeriodChoice) {
        val before = range()
        period.value = choice
        if (range() != before) choiceChanged()
    }

    /** An export no longer matches: a finished one is dropped, a running one starts over. */
    private fun choiceChanged() {
        if (_result.value is ExportResult.Working) create() else _result.value = ExportResult.None
    }

    /** Creates the PDF for [range] right away, for the weekly reminder. */
    fun createFor(range: DateRange) {
        // Its list belongs to the period before
        closePicker()
        // "Last week" unless the reminder was tapped so late that it means an older week
        period.value = PeriodChoice.DEFAULT.takeIf { range(it) == range } ?: PeriodChoice(PeriodPreset.CUSTOM, range)
        val level = if (levelChosen) _options.value.level else settings.value.detailLevel
        // A comment was written for another report and must not end up in this one unseen
        _options.update { it.copy(format = ExportFormat.PDF, level = level, comment = "", resets = it.resets + 1) }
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
                ExportResult.Failed(e.reason.toFailure())
            } catch (e: Exception) {
                Log.w("Export", "Export failed", e)
                ExportResult.Failed(ExportResult.Failed.Reason.WRITE)
            }
        }
    }

    /** Why nothing can be read; null when it can. */
    private suspend fun findProblem(): ExportResult.Failed.Reason? = when {
        source.availability() != SourceAvailability.AVAILABLE -> ExportResult.Failed.Reason.UNAVAILABLE
        !source.access().canReadActivities -> ExportResult.Failed.Reason.NO_PERMISSION
        else -> null
    }

    private fun SourceException.Reason.toFailure() = when (this) {
        SourceException.Reason.PERMISSION -> ExportResult.Failed.Reason.NO_PERMISSION
        SourceException.Reason.RATE_LIMITED -> ExportResult.Failed.Reason.RATE_LIMITED
        SourceException.Reason.UNAVAILABLE -> ExportResult.Failed.Reason.UNAVAILABLE
    }

    private suspend fun export(): ExportResult {
        findProblem()?.let { return ExportResult.Failed(it) }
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
                excluded = exclusions.value,
            ),
            source = source,
            zone = zone,
            now = clock.now(),
            // The CSV lists activities only, without totals to compare
            compareWith = if (opts.format == ExportFormat.PDF && s.compareInReport) choice.preset.previous(range) else null,
        )
        if (report.summary.count == 0 && data.filtered(report.filter, zone).count > 0) {
            return ExportResult.Failed(ExportResult.Failed.Reason.ALL_EXCLUDED)
        }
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
