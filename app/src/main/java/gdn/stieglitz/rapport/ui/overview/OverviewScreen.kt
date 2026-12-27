package gdn.stieglitz.rapport.ui.overview

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.data.HealthConnectActivitySource
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.ui.onboarding.ConnectScreen
import gdn.stieglitz.rapport.ui.onboarding.UnavailableScreen
import kotlinx.coroutines.flow.update

@Composable
fun OverviewScreen(onOpenActivity: (Activity) -> Unit, onExport: () -> Unit, modifier: Modifier = Modifier) {
    val container = (LocalContext.current.applicationContext as RapportApp).container
    val vm: OverviewViewModel = viewModel {
        OverviewViewModel(
            source = container.source,
            period = container.period,
            filter = container.filter,
            settings = container.settings,
            lastLoaded = container.lastLoaded,
            clock = container.clock,
            zone = container::zone,
            firstDayOfWeek = container::firstDayOfWeek,
            onLoaded = { container.loads.update { it + 1 } },
        )
    }
    val excluded by container.excluded.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    // After two denials Health Connect stops showing its dialog; from the first denial on the
    // Connect screen also offers the Health Connect settings, where permissions can always be granted.
    var deniedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { granted ->
        if (HealthConnectActivitySource.CORE_PERMISSION !in granted) deniedOnce = true
        vm.refresh()
    }
    // Also covers returning from the Health Connect settings with changed permissions
    LifecycleResumeEffect(vm) {
        vm.refreshIfStale()
        onPauseOrDispose { }
    }
    val context = LocalContext.current

    val openSettings = { context.startActivity(HealthConnectClient.getHealthConnectManageDataIntent(context)) }

    OverviewContent(
        state = state,
        showSettingsLink = deniedOnce,
        onConnect = { permissionLauncher.launch(container.healthConnect.permissionsToRequest()) },
        onOpenSettings = openSettings,
        onRetry = vm::refresh,
        actions = OverviewActions(
            onSelectPeriod = vm::select,
            onToggleType = vm::toggleType,
            onToggleSource = vm::toggleSource,
            onClearFilter = vm::clearFilter,
            onRefresh = vm::refresh,
            onOpenActivity = onOpenActivity,
            onOpenHealthConnectSettings = openSettings,
            onSetIncluded = { activity, included ->
                val duplicates = (state as? OverviewState.Ready)?.data?.duplicates?.get(activity.id).orEmpty()
                container.excluded.update { it.set(activity, included, duplicates) }
            },
            onExport = onExport,
        ),
        modifier = modifier,
        excluded = excluded,
    )
}

/** Stateless content, so screenshot tests can render every state. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OverviewContent(
    state: OverviewState,
    showSettingsLink: Boolean,
    onConnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
    actions: OverviewActions,
    modifier: Modifier = Modifier,
    /** Activities to mark as left out of reports. */
    excluded: Exclusions = Exclusions.NONE,
) {
    when (state) {
        OverviewState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        is OverviewState.Unavailable -> UnavailableScreen(state.availability, modifier)
        OverviewState.NeedsPermission -> ConnectScreen(onConnect, onOpenSettings, showSettingsLink, modifier)
        is OverviewState.Failed -> FailedContent(state.reason, onRetry, modifier)
        is OverviewState.Ready -> PeriodOverview(state, excluded, actions, modifier)
    }
}

@Composable
private fun FailedContent(reason: SourceException.Reason, onRetry: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            stringResource(
                when (reason) {
                    SourceException.Reason.RATE_LIMITED -> R.string.error_rate_limited
                    SourceException.Reason.PERMISSION, SourceException.Reason.UNAVAILABLE -> R.string.error_unavailable
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}
