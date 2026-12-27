package gdn.stieglitz.rapport.ui.export

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.ui.components.HintCard
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.overview.PeriodPicker
import gdn.stieglitz.rapport.ui.settings.DetailLevelPicker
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

    Box(modifier.fillMaxSize()) {
        ExportContent(
            choice = choice,
            range = vm.range(choice),
            today = vm.today(),
            options = options,
            filter = filter,
            excludedCount = vm.excludedCount(excluded, vm.range(choice)),
            result = result,
            actions = ExportActions(
                onPickActivities = vm::openPicker,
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
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    picker?.let {
        ActivityPickerDialog(it, excluded, onInclude = vm::setIncluded, onIncludeAll = vm::includeAll, onDismiss = vm::closePicker)
    }
}

class ExportActions(
    /** Opens the list to leave out single activities. */
    val onPickActivities: () -> Unit,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExportContent(
    choice: PeriodChoice,
    range: DateRange,
    today: LocalDate,
    options: ExportOptions,
    filter: ActivityFilter,
    result: ExportResult,
    actions: ExportActions,
    modifier: Modifier = Modifier,
    /** Activities of the period left out by hand. */
    excludedCount: Int = 0,
) {
    val fmt = currentFmt()
    val scroll = rememberScrollState()
    // A finished export appears below the button: bring it into view
    LaunchedEffect(result is ExportResult.Done) {
        if (result is ExportResult.Done) {
            // Wait one frame so the result card is laid out and maxValue includes it
            withFrameNanos { }
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
    // Pad only by the part of this screen the keyboard covers. Plain imePadding() would also
    // count the navigation bar below the screen, which the keyboard covers anyway.
    val density = LocalDensity.current
    val windowHeight = LocalView.current.rootView.height
    val imeBottom = WindowInsets.ime.getBottom(density)
    var bottomInWindow by remember { mutableFloatStateOf(0f) }
    val imePadding = if (bottomInWindow == 0f) {
        0.dp
    } else {
        with(density) { (imeBottom - (windowHeight - bottomInWindow)).coerceAtLeast(0f).toDp() }
    }
    Column(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { bottomInWindow = it.boundsInWindow().bottom }
            .padding(bottom = imePadding)
            .verticalScroll(scroll)
            .padding(vertical = 16.dp),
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
            if (filter.isActive) {
                HintCard(Icons.Outlined.FilterAlt, stringResource(R.string.export_filter_active))
            }
            SectionCard(stringResource(R.string.export_activities)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (excludedCount == 0) {
                            stringResource(R.string.export_activities_none_excluded)
                        } else {
                            pluralStringResource(R.plurals.export_activities_excluded, excludedCount, excludedCount)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    FilledTonalButton(onClick = actions.onPickActivities) { Text(stringResource(R.string.export_activities_choose)) }
                }
            }
            SectionCard(stringResource(R.string.export_format)) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ExportFormat.entries.forEachIndexed { i, format ->
                        SegmentedButton(
                            selected = format == options.format,
                            onClick = { actions.onOptions { it.copy(format = format) } },
                            shape = SegmentedButtonDefaults.itemShape(i, ExportFormat.entries.size),
                        ) { Text(stringResource(format.label)) }
                    }
                }
                Text(
                    stringResource(
                        if (options.format ==
                            ExportFormat.PDF
                        ) {
                            R.string.export_pdf_description
                        } else {
                            R.string.export_csv_description
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (options.format == ExportFormat.PDF) {
                SectionCard(stringResource(R.string.export_detail_level)) {
                    // The picker shows the description of the selected level
                    DetailLevelPicker(options.level) { level -> actions.onOptions { it.copy(level = level) } }
                }
                key(options.commentResets) {
                    CommentField(options.comment) { text -> actions.onOptions { it.copy(comment = text) } }
                }
            }
            val working = result is ExportResult.Working
            Button(
                onClick = actions.onCreate,
                enabled = !working,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text(stringResource(if (options.format == ExportFormat.PDF) R.string.export_create_pdf else R.string.export_create_csv))
            }
            when (result) {
                ExportResult.None -> Unit

                ExportResult.Working -> {
                    val working = stringResource(R.string.export_working)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LoadingIndicator(Modifier.semantics { contentDescription = working })
                    }
                }

                is ExportResult.Failed -> HintCard(Icons.Outlined.WarningAmber, stringResource(result.reason.message))

                is ExportResult.Done -> Finished(result, actions)
            }
        }
    }
}

@Composable
private fun CommentField(value: String, onChange: (String) -> Unit) {
    // The field owns its text; the view model only receives it
    var text by rememberSaveable { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.take(COMMENT_MAX_LENGTH)
            onChange(text)
        },
        label = { Text(stringResource(R.string.export_comment)) },
        supportingText = { Text(stringResource(R.string.export_comment_hint)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        minLines = 2,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Finished(done: ExportResult.Done, actions: ExportActions) {
    val fmt = currentFmt()
    SectionCard(stringResource(R.string.export_ready), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            pluralStringResource(R.plurals.export_summary, done.activityCount, done.activityCount, fmt.range(done.range)),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (done.pages.isNotEmpty()) {
            // A tap on a page opens the report in full
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                done.pages.forEachIndexed { i, page ->
                    Image(
                        bitmap = page.asImageBitmap(),
                        contentDescription = stringResource(R.string.export_preview_page, i + 1),
                        modifier = Modifier
                            .width(PREVIEW_WIDTH)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            .clickable(onClickLabel = stringResource(R.string.export_view)) { actions.onView(done) },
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
        if (done.format == ExportFormat.PDF) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { actions.onView(done) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.export_view))
                }
                FilledTonalButton(onClick = { actions.onPrint(done) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.export_print))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = { actions.onShare(done) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.export_share))
            }
            OutlinedButton(onClick = { actions.onSave(done) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.export_save))
            }
        }
        TextButton(onClick = { actions.onOpenWith(done) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.export_open_with))
        }
    }
}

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
