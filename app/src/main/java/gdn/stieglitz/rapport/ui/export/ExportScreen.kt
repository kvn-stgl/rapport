package gdn.stieglitz.rapport.ui.export

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.ui.AppNames
import gdn.stieglitz.rapport.ui.components.HintCard
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.label
import gdn.stieglitz.rapport.ui.overview.PeriodPicker
import gdn.stieglitz.rapport.ui.settings.CheckRow
import gdn.stieglitz.rapport.ui.settings.ClearableRow
import gdn.stieglitz.rapport.ui.settings.DetailLevelDialog
import gdn.stieglitz.rapport.ui.settings.ReportFieldChoices
import gdn.stieglitz.rapport.ui.settings.SettingsGroup
import gdn.stieglitz.rapport.ui.settings.TextDialog
import gdn.stieglitz.rapport.ui.settings.ValueRow
import gdn.stieglitz.rapport.ui.settings.label
import gdn.stieglitz.rapport.ui.settings.reportFieldsText
import gdn.stieglitz.rapport.ui.viewer.ReportViewerActivity
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

@Composable
fun ExportScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = (context.applicationContext as RapportApp).container
    val previewWidth = with(LocalDensity.current) { PREVIEW_WIDTH.roundToPx() }
    val vm: ExportViewModel = viewModel {
        ExportViewModel(
            source = container.source,
            period = container.period,
            filter = container.filter,
            settings = container.settings,
            backend = AndroidExportBackend(container.exportFiles, container.reportWriters, previewWidth),
            clock = container.clock,
            zone = container::zone,
            firstDayOfWeek = container::firstDayOfWeek,
            exclusions = container.excluded,
        )
    }
    val options by vm.options.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val choice by vm.period.collectAsStateWithLifecycle()
    val filter by vm.activeFilter.collectAsStateWithLifecycle()
    val excluded by vm.excluded.collectAsStateWithLifecycle()
    val picker by vm.picker.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val settings by container.settings.collectAsStateWithLifecycle()

    val done = result as? ExportResult.Done
    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(done?.format?.mimeType ?: "*/*")) { uri ->
        if (uri != null) vm.saveTo(uri)
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val fmt = currentFmt()
    val noAppText = stringResource(R.string.export_no_app)
    val noPrintText = stringResource(R.string.export_no_print)
    val savedText = stringResource(R.string.export_saved)
    val settingFailedText = stringResource(R.string.settings_save_failed)
    val saveFailedText = stringResource(R.string.export_save_failed)
    LaunchedEffect(saved) {
        val ok = saved ?: return@LaunchedEffect
        snackbar.showSnackbar(if (ok) savedText else saveFailedText)
        vm.savedMessageShown()
    }

    val request by container.reportRequest.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        val week = request ?: return@LaunchedEffect
        // Right after a cold start the week start and the detail level are not loaded yet
        container.awaitSettings()
        container.reportRequest.value = null
        // The reminder promises the whole week, whatever the overview was filtered by
        container.filter.value = ActivityFilter.NONE
        vm.createFor(week)
    }

    ExportContent(
        choice = choice,
        range = vm.range(choice),
        today = vm.today(),
        options = options,
        settings = settings,
        filter = filter,
        excludedCount = vm.excludedCount(excluded, vm.range(choice)),
        result = result,
        actions = ExportActions(
            onPickActivities = vm::openPicker,
            onClearFilter = vm::clearFilter,
            onSettings = { change ->
                scope.launch { if (!container.settingsStore.tryUpdate(change)) snackbar.showSnackbar(settingFailedText) }
            },
            onSelectPeriod = vm::selectPeriod,
            onOptions = vm::update,
            onCreate = vm::create,
            onShare = { d -> shareFile(context, container.exportFiles.uriFor(d.file), d.format.mimeType) },
            onSave = { d -> saveLauncher.launch(d.file.name) },
            onView = { d ->
                context.startActivity(ReportViewerActivity.intent(context, container.exportFiles.uriFor(d.file), fmt.range(d.range)))
            },
            onPrint = { d ->
                if (!printPdf(context, container.exportFiles.uriFor(d.file))) {
                    scope.launch { snackbar.showSnackbar(noPrintText) }
                }
            },
            onOpenWith = { d ->
                if (!openWithOtherApp(context, container.exportFiles.uriFor(d.file), d.format.mimeType)) {
                    scope.launch { snackbar.showSnackbar(noAppText) }
                }
            },
        ),
        modifier = modifier,
        snackbar = snackbar,
    )
    picker?.let {
        ActivityPickerDialog(it, excluded, onInclude = vm::setIncluded, onIncludeAll = vm::includeAll, onDismiss = vm::closePicker)
    }
}

class ExportActions(
    /** Opens the list to leave out single activities. */
    val onPickActivities: () -> Unit,
    val onClearFilter: () -> Unit,
    /** Changes what every report contains, as in the settings. */
    val onSettings: ((Settings) -> Settings) -> Unit,
    val onSelectPeriod: (PeriodChoice) -> Unit,
    val onOptions: ((ExportOptions) -> ExportOptions) -> Unit,
    val onCreate: () -> Unit,
    val onShare: (ExportResult.Done) -> Unit,
    val onSave: (ExportResult.Done) -> Unit,
    /** Shows a PDF on the whole screen in the app. */
    val onView: (ExportResult.Done) -> Unit,
    /** Opens the system print dialog for a PDF. */
    val onPrint: (ExportResult.Done) -> Unit,
    /** Hands the file to the app the user prefers for its type. */
    val onOpenWith: (ExportResult.Done) -> Unit,
)

/** The options scroll; the next step (create, then share or save) always stays in view below them. */
@Composable
fun ExportContent(
    choice: PeriodChoice,
    range: DateRange,
    today: LocalDate,
    options: ExportOptions,
    settings: Settings,
    filter: ActivityFilter,
    result: ExportResult,
    actions: ExportActions,
    modifier: Modifier = Modifier,
    /** Activities of the period left out by hand. */
    excludedCount: Int = 0,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
) {
    val fmt = currentFmt()
    val scroll = rememberScrollState()
    var open by rememberSaveable(options.resets) { mutableStateOf<ExportDialog?>(null) }
    // The outcome appears above the options: bring it into view
    LaunchedEffect(result) {
        if (result is ExportResult.Done || result is ExportResult.Failed) scroll.animateScrollTo(0)
    }
    Column(modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll).padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Same readable width as the overview and the settings on large screens
                val width = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth()
                Column(width.padding(horizontal = 16.dp)) {
                    Text(
                        stringResource(R.string.nav_export),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(fmt.range(range), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                PeriodPicker(choice, today, actions.onSelectPeriod)
                Column(width.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    FormatPicker(options.format) { format -> actions.onOptions { it.copy(format = format) } }
                    when (result) {
                        is ExportResult.Failed -> HintCard(Icons.Outlined.WarningAmber, stringResource(result.reason.message))
                        is ExportResult.Done -> Finished(result, onView = { actions.onView(result) })
                        ExportResult.None, ExportResult.Working -> Unit
                    }
                    OptionRows(options, settings, filter, excludedCount, actions, onOpen = { open = it })
                }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        BottomBar(options.format, result, actions)
    }
    open?.let { ExportDialogs(it, options, settings, actions, onClose = { open = null }) }
}

/** The option being edited; its row only shows the current value. */
private enum class ExportDialog { DETAIL_LEVEL, CONTENTS, COMMENT }

@Composable
private fun FormatPicker(selected: ExportFormat, onSelect: (ExportFormat) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ExportFormat.entries.forEachIndexed { i, format ->
            SegmentedButton(
                selected = format == selected,
                onClick = { onSelect(format) },
                shape = SegmentedButtonDefaults.itemShape(i, ExportFormat.entries.size),
            ) { Text(stringResource(format.label)) }
        }
    }
}

@Composable
private fun OptionRows(
    options: ExportOptions,
    settings: Settings,
    filter: ActivityFilter,
    excludedCount: Int,
    actions: ExportActions,
    onOpen: (ExportDialog) -> Unit,
) {
    val pdf = options.format == ExportFormat.PDF
    val rows = buildList<@Composable () -> Unit> {
        if (filter.isActive) {
            add {
                ClearableRow(
                    Icons.Outlined.FilterAlt,
                    stringResource(R.string.export_filter),
                    filterText(filter),
                    stringResource(R.string.action_clear_filter),
                    actions.onClearFilter,
                )
            }
        }
        add {
            val value = if (excludedCount == 0) {
                stringResource(R.string.export_activities_none_excluded)
            } else {
                pluralStringResource(R.plurals.export_activities_excluded, excludedCount, excludedCount)
            }
            ValueRow(Icons.Outlined.FitnessCenter, stringResource(R.string.export_activities), value, onClick = actions.onPickActivities)
        }
        if (pdf) {
            add {
                ValueRow(Icons.Outlined.Layers, stringResource(R.string.export_detail_level), stringResource(options.level.label)) {
                    onOpen(ExportDialog.DETAIL_LEVEL)
                }
            }
        }
        add {
            ValueRow(Icons.Outlined.Checklist, stringResource(R.string.export_contents), reportFieldsText(settings.reportFields)) {
                onOpen(ExportDialog.CONTENTS)
            }
        }
        if (pdf) {
            add {
                ValueRow(
                    Icons.Outlined.EditNote,
                    stringResource(R.string.export_comment),
                    options.comment.ifBlank { stringResource(R.string.export_comment_add) },
                    maxLines = COMMENT_ROW_LINES,
                ) { onOpen(ExportDialog.COMMENT) }
            }
        }
    }
    SettingsGroup(title = null, rows = rows)
}

@Composable
private fun filterText(filter: ActivityFilter): String {
    val context = LocalContext.current
    val appNames = remember(context) { AppNames(context.packageManager) }
    val types = filter.types.sortedBy { it.ordinal }.map { stringResource(it.label) }
    val names = (types + filter.sources.map(appNames::nameOf).sorted()).joinToString(stringResource(R.string.list_separator))
    // What the period contains is not known before the export, and buildReport drops the rest
    return names + "\n" + stringResource(R.string.export_filter_hint)
}

@Composable
private fun ExportDialogs(dialog: ExportDialog, options: ExportOptions, settings: Settings, actions: ExportActions, onClose: () -> Unit) {
    when (dialog) {
        ExportDialog.DETAIL_LEVEL -> DetailLevelDialog(options.level, onClose) { level ->
            actions.onOptions { it.copy(level = level) }
            onClose()
        }

        ExportDialog.CONTENTS -> ContentsDialog(settings, options.format, onClose, actions.onSettings)

        ExportDialog.COMMENT -> TextDialog(
            title = stringResource(R.string.export_comment),
            value = options.comment,
            filter = { it.take(COMMENT_MAX_LENGTH) },
            hint = { stringResource(R.string.export_comment_hint) },
            onDismiss = onClose,
            onApply = { text ->
                actions.onOptions { it.copy(comment = text) }
                onClose()
            },
            multiline = true,
        )
    }
}

/** What the settings offer for reports, limited to what applies to [format]; each tap counts at once. */
@Composable
private fun ContentsDialog(settings: Settings, format: ExportFormat, onDismiss: () -> Unit, onChange: ((Settings) -> Settings) -> Unit) {
    val pdf = format == ExportFormat.PDF
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.export_contents)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ReportFieldChoices(settings.reportFields) { field, on ->
                    onChange { it.copy(reportFields = if (on) it.reportFields + field else it.reportFields - field) }
                }
                if (pdf) {
                    CheckRow(stringResource(R.string.settings_compare), null, settings.compareInReport) { on ->
                        onChange { it.copy(compareInReport = on) }
                    }
                    CheckRow(
                        stringResource(R.string.settings_chart_dates),
                        stringResource(R.string.settings_chart_dates_hint),
                        settings.chartDatesInReport,
                    ) { on -> onChange { it.copy(chartDatesInReport = on) } }
                }
                Text(
                    stringResource(if (pdf) R.string.export_contents_hint_pdf else R.string.export_contents_hint_csv),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) } },
    )
}

/** The one next step: create the export, then share or save it. */
@Composable
private fun BottomBar(format: ExportFormat, result: ExportResult, actions: ExportActions) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
            Row(
                Modifier.widthIn(max = MAX_CONTENT_WIDTH - 32.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (result is ExportResult.Done) FinishedActions(result, actions) else CreateButton(format, result, actions.onCreate)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CreateButton(format: ExportFormat, result: ExportResult, onCreate: () -> Unit) {
    val working = result is ExportResult.Working
    Button(onClick = onCreate, enabled = !working, modifier = Modifier.fillMaxWidth().heightIn(min = BAR_BUTTON_HEIGHT)) {
        if (working) {
            val description = stringResource(R.string.export_working)
            LoadingIndicator(
                Modifier.size(32.dp).semantics {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                },
            )
        } else {
            Text(stringResource(if (format == ExportFormat.PDF) R.string.export_create_pdf else R.string.export_create_csv))
        }
    }
}

@Composable
private fun RowScope.FinishedActions(done: ExportResult.Done, actions: ExportActions) {
    val button = Modifier.weight(1f).heightIn(min = BAR_BUTTON_HEIGHT)
    // With a large font the words need the room of the icons
    val icons = LocalDensity.current.fontScale <= MAX_FONT_SCALE_WITH_ICONS
    val padding = PaddingValues(horizontal = if (icons) 16.dp else 12.dp, vertical = 8.dp)
    Button(onClick = { actions.onShare(done) }, modifier = button, contentPadding = padding) {
        ButtonLabel(Icons.AutoMirrored.Outlined.Send.takeIf { icons }, stringResource(R.string.export_share))
    }
    FilledTonalButton(onClick = { actions.onSave(done) }, modifier = button, contentPadding = padding) {
        ButtonLabel(Icons.Outlined.SaveAlt.takeIf { icons }, stringResource(R.string.export_save))
    }
    Box {
        var expanded by remember { mutableStateOf(false) }

        @Composable
        fun Item(icon: ImageVector, text: String, onClick: () -> Unit) = DropdownMenuItem(
            text = { Text(text) },
            leadingIcon = { Icon(icon, contentDescription = null) },
            onClick = {
                expanded = false
                onClick()
            },
        )
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.export_more))
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            if (done.format == ExportFormat.PDF) {
                Item(Icons.Outlined.Print, stringResource(R.string.export_print)) { actions.onPrint(done) }
            }
            Item(Icons.AutoMirrored.Outlined.OpenInNew, stringResource(R.string.export_open_with)) { actions.onOpenWith(done) }
            // For activities that were recorded or changed in the meantime
            Item(Icons.Outlined.Refresh, stringResource(R.string.export_again), actions.onCreate)
        }
    }
}

@Composable
private fun ButtonLabel(icon: ImageVector?, text: String) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    }
    // Shrinks instead of breaking inside the word when the font size is large
    Text(text, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = LocalTextStyle.current.fontSize))
}

@Composable
private fun Finished(done: ExportResult.Done, onView: () -> Unit) {
    val fmt = currentFmt()
    SectionCard(title = null, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.export_ready),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    pluralStringResource(R.plurals.export_summary, done.activityCount, done.activityCount, fmt.range(done.range)),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (done.format == ExportFormat.PDF) {
                IconButton(onClick = onView) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = stringResource(R.string.export_view))
                }
            }
        }
        if (done.pages.isNotEmpty()) {
            // A tap on a page opens the report in full. Centered as long as all pages fit side by side
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                done.pages.forEachIndexed { i, page ->
                    Image(
                        bitmap = page.asImageBitmap(),
                        contentDescription = stringResource(R.string.export_preview_page, i + 1),
                        modifier = Modifier
                            .width(PREVIEW_WIDTH)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            .clickable(onClickLabel = stringResource(R.string.export_view), onClick = onView),
                    )
                }
            }
        } else if (done.csvPreview.isNotEmpty()) {
            Text(
                done.csvPreview,
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                maxLines = 12,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            )
        }
    }
}

private val BAR_BUTTON_HEIGHT = 56.dp
private const val MAX_FONT_SCALE_WITH_ICONS = 1.3f

private val ExportFormat.label: Int
    get() = when (this) {
        ExportFormat.PDF -> R.string.export_format_pdf
        ExportFormat.CSV -> R.string.export_format_csv
    }

internal val ExportResult.Failed.Reason.message: Int
    get() = when (this) {
        ExportResult.Failed.Reason.NO_PERMISSION -> R.string.export_error_permission
        ExportResult.Failed.Reason.UNAVAILABLE -> R.string.error_unavailable
        ExportResult.Failed.Reason.RATE_LIMITED -> R.string.error_rate_limited
        ExportResult.Failed.Reason.WRITE -> R.string.export_error_write
        ExportResult.Failed.Reason.ALL_EXCLUDED -> R.string.export_error_all_excluded
    }

private val PREVIEW_WIDTH = 240.dp
private val MAX_CONTENT_WIDTH = 720.dp
private const val COMMENT_MAX_LENGTH = 500
private const val COMMENT_ROW_LINES = 2
