package gdn.stieglitz.rapport.ui.debug

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.domain.DebugEntry
import gdn.stieglitz.rapport.ui.components.SectionCard
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

enum class DebugTab(@param:StringRes val label: Int) {
    LOG(R.string.debug_log),
    STATE(R.string.debug_state),
    ACTIONS(R.string.debug_actions),
}

/** Developer mode: calls to Health Connect, the state of the app, and actions for testing. */
@Composable
fun DebugScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = (context.applicationContext as RapportApp).container
    val entries by container.debugLog.entries.collectAsStateWithLifecycle()
    val loaded by container.lastLoaded.collectAsStateWithLifecycle()
    val settings by container.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var cacheCleared by remember { mutableStateOf(0) }
    var state by remember { mutableStateOf(emptyList<StateSection>()) }
    LaunchedEffect(loaded, settings, cacheCleared) { state = readState(context, container) }
    DebugContent(
        entries,
        state,
        container.zone(),
        onShareLog = { shareText(context, container.debugLog.export()) },
        onClearLog = container.debugLog::clear,
        onClearCache = {
            scope.launch {
                container.healthConnect.clearCache()
                cacheCleared++
            }
        },
        modifier = modifier,
    )
}

/** Stateless content, so screenshot tests can render it. */
@Composable
fun DebugContent(
    entries: List<DebugEntry>,
    state: List<StateSection>,
    zone: TimeZone,
    onShareLog: () -> Unit,
    onClearLog: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(DebugTab.LOG) }
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PrimaryTabRow(selectedTabIndex = tab.ordinal) {
            DebugTab.entries.forEach {
                Tab(selected = it == tab, onClick = { tab = it }, text = { Text(stringResource(it.label)) })
            }
        }
        val width = Modifier.widthIn(max = 720.dp).fillMaxWidth()
        when (tab) {
            DebugTab.LOG -> LogTab(entries, zone, width)
            DebugTab.STATE -> StateTab(state, width)
            DebugTab.ACTIONS -> ActionsTab(entries.isNotEmpty(), onShareLog, onClearLog, onClearCache, width)
        }
    }
}

@Composable
private fun LogTab(entries: List<DebugEntry>, zone: TimeZone, modifier: Modifier) {
    var errorsOnly by rememberSaveable { mutableStateOf(false) }
    val shown = remember(entries, errorsOnly) { entries.asReversed().filter { !errorsOnly || it.error } }
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(errorsOnly, onClick = { errorsOnly = !errorsOnly }, label = { Text(stringResource(R.string.debug_errors_only)) })
        }
        if (shown.isEmpty()) item { Text(stringResource(R.string.debug_log_empty), style = MaterialTheme.typography.bodyMedium) }
        items(shown, key = { it.id }) { LogRow(it, zone) }
    }
}

/** A tap shows the details, if there are any. */
@Composable
private fun LogRow(entry: DebugEntry, zone: TimeZone) {
    var open by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = if (entry.error) colors.errorContainer else colors.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().animateContentSize().clickable(enabled = entry.detail != null) { open = !open },
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val more = if (entry.detail != null && !open) " …" else ""
            Text(
                "${entry.at.toLocalDateTime(zone).time}  ${entry.took.inWholeMilliseconds} ms",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(entry.message + more, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            if (open) {
                SelectionContainer {
                    Text(entry.detail.orEmpty(), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
private fun StateTab(state: List<StateSection>, modifier: Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        items(state) { section ->
            SectionCard(stringResource(section.title)) { section.values.forEach { (key, value) -> KeyValue(key, value) } }
        }
    }
}

@Composable
private fun ActionsTab(hasLog: Boolean, onShareLog: () -> Unit, onClearLog: () -> Unit, onClearCache: () -> Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onShareLog, Modifier.fillMaxWidth(), enabled = hasLog) { Text(stringResource(R.string.debug_share_log)) }
        OutlinedButton(onClearLog, Modifier.fillMaxWidth(), enabled = hasLog) { Text(stringResource(R.string.debug_clear_log)) }
        OutlinedButton(onClearCache, Modifier.fillMaxWidth()) { Text(stringResource(R.string.debug_clear_cache)) }
        Text(
            stringResource(R.string.debug_actions_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A technical name with its value, which can be selected and copied. */
@Composable
internal fun KeyValue(key: String, value: String) {
    Column {
        Text(key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SelectionContainer { Text(value, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace) }
    }
}

private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try {
        context.startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        // No app can receive the text; the log stays readable on the screen
    }
}
