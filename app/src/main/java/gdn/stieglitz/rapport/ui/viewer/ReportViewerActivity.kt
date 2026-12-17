package gdn.stieglitz.rapport.ui.viewer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.pdf.ExperimentalPdfApi
import androidx.pdf.PdfDocument
import androidx.pdf.PdfLoader
import androidx.pdf.SandboxedPdfLoader
import androidx.pdf.compose.PdfViewer
import androidx.pdf.compose.rememberPdfViewerState
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.ui.export.openWithOtherApp
import gdn.stieglitz.rapport.ui.export.printPdf
import gdn.stieglitz.rapport.ui.export.shareFile
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Shows a created PDF report on the whole screen, with zoom, fast scrolling and text selection
 * (androidx.pdf). The document is parsed in an isolated process, so a broken file cannot harm
 * the app. Not exported: only the app opens it, with a URI of its own file provider.
 */
class ReportViewerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val uri = intent.data
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        if (uri == null) {
            finish()
            return
        }
        val settings = (application as RapportApp).container.settings
        setContent {
            val current by settings.collectAsStateWithLifecycle()
            RapportTheme(dynamicColor = current.dynamicColor) {
                val context = LocalContext.current
                val vm: ViewerViewModel = viewModel { ViewerViewModel(SandboxedPdfLoader(context), uri) }
                val state by vm.state.collectAsStateWithLifecycle()
                ReportViewer(state, title, uri, onBack = ::finish)
            }
        }
    }

    companion object {
        private const val EXTRA_TITLE = "title"

        fun intent(context: Context, uri: Uri, title: String): Intent =
            Intent(context, ReportViewerActivity::class.java).setData(uri).putExtra(EXTRA_TITLE, title)
    }
}

sealed interface ViewerState {
    data object Loading : ViewerState

    data class Ready(val document: PdfDocument) : ViewerState

    data object Failed : ViewerState
}

/** Opens the document once and keeps it across rotations; closes it when the viewer goes. */
class ViewerViewModel(loader: PdfLoader, uri: Uri) : ViewModel() {
    private val _state = MutableStateFlow<ViewerState>(ViewerState.Loading)
    val state: StateFlow<ViewerState> = _state

    init {
        // On its own, because a sandbox process that hangs cannot be cancelled, only left behind
        val opening = viewModelScope.async { loader.openDocument(uri) }
        viewModelScope.launch {
            _state.value = try {
                // When the sandbox process crashes, the loader never answers
                val document = withTimeoutOrNull(OPEN_TIMEOUT) { opening.await() }
                if (document == null) closeWhenOpened(opening)
                document?.let(ViewerState::Ready) ?: ViewerState.Failed
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                ViewerState.Failed
            } catch (_: RuntimeException) {
                // Corrupt or deleted file, or the sandbox service could not start
                ViewerState.Failed
            }
        }
    }

    /** For a document that arrives after the error is shown. */
    private fun closeWhenOpened(opening: Deferred<PdfDocument>) = viewModelScope.launch {
        try {
            opening.await().close()
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Nothing was opened, and the error is on the screen already
        } catch (_: RuntimeException) {
            // As above
        }
    }

    override fun onCleared() {
        (_state.value as? ViewerState.Ready)?.document?.close()
    }

    private companion object {
        /** Much longer than a report takes to open, even on a slow device. */
        val OPEN_TIMEOUT = 15.seconds
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalPdfApi::class)
@Composable
private fun ReportViewer(state: ViewerState, title: String, uri: Uri, onBack: () -> Unit) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val noAppText = stringResource(R.string.export_no_app)
    val noPrintText = stringResource(R.string.export_no_print)
    val print = {
        if (!printPdf(context, uri)) scope.launch { snackbar.showSnackbar(noPrintText) }
    }
    val openWith = {
        if (!openWithOtherApp(context, uri, PDF)) scope.launch { snackbar.showSnackbar(noAppText) }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // Smaller than the default and up to two lines, so a date range fits next to three actions
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { print() }, enabled = state is ViewerState.Ready) {
                        Icon(Icons.Outlined.Print, contentDescription = stringResource(R.string.export_print))
                    }
                    IconButton(onClick = { openWith() }) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = stringResource(R.string.export_open_with))
                    }
                    IconButton(onClick = { shareFile(context, uri, PDF) }) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.export_share))
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            when (state) {
                ViewerState.Loading -> LoadingIndicator()

                is ViewerState.Ready -> PdfViewer(
                    pdfDocument = state.document,
                    state = rememberPdfViewerState(),
                    modifier = Modifier.fillMaxSize(),
                    // The report has no links; never leave the app through one
                    onUrlLinkClicked = { true },
                )

                ViewerState.Failed -> Column(
                    Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.viewer_failed), textAlign = TextAlign.Center)
                    OutlinedButton(onClick = { openWith() }) { Text(stringResource(R.string.export_open_with)) }
                }
            }
        }
    }
}

private val PDF = ExportFormat.PDF.mimeType
