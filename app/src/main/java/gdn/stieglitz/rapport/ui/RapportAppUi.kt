package gdn.stieglitz.rapport.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.ui.debug.DebugScreen
import gdn.stieglitz.rapport.ui.detail.DetailScreen
import gdn.stieglitz.rapport.ui.export.ExportScreen
import gdn.stieglitz.rapport.ui.overview.OverviewScreen
import gdn.stieglitz.rapport.ui.settings.SettingsScreen

/**
 * Root of the UI: an adaptive navigation suite (bar on phones, rail on larger screens)
 * around a single Navigation 3 back stack whose first entry is the selected top-level
 * destination.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun RapportAppUi(
    reportRequested: Boolean = false,
    overviewRequested: Boolean = false,
    onOverviewShown: () -> Unit = {},
    developerMode: Boolean = false,
) {
    val backStack = rememberNavBackStack(OverviewRoute)
    // The weekly reminder was tapped: the export takes over from there
    LaunchedEffect(reportRequested) { if (reportRequested) backStack.openExport() }
    // The widget was tapped
    LaunchedEffect(overviewRequested) {
        if (overviewRequested) {
            backStack.selectTopLevel(TopLevel.Overview)
            onOverviewShown()
        }
    }
    val current = topLevelOf(backStack)

    val layoutType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfo())
    // Edge to edge: the bottom bar sits below the content and covers the bottom inset; a
    // rail sits at the start and covers that side, so the content needs the bottom instead.
    val contentInsets = if (layoutType == NavigationSuiteType.NavigationBar) {
        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
    } else {
        WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom
    }

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteItems = {
            // A restored debug destination keeps its item until the settings are read
            TopLevel.entries.filter { it != TopLevel.Debug || developerMode || it == current }.forEach { dest ->
                item(
                    selected = dest == current,
                    onClick = { backStack.selectTopLevel(dest) },
                    icon = { Icon(dest.icon, contentDescription = null) },
                    label = { Text(stringResource(dest.label)) },
                )
            }
        },
    ) {
        NavDisplay(
            // Consumed insets keep TopAppBars from adding the status bar a second time
            modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(contentInsets)),
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            // Overview and detail side by side on wide screens
            sceneStrategies = listOf(rememberListDetailSceneStrategy()),
            entryProvider = entryProvider {
                entry<OverviewRoute>(
                    metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = { DetailPlaceholder() }),
                ) {
                    OverviewScreen(
                        onOpenActivity = { backStack.openDetail(ActivityRoute(it.id)) },
                        onExport = { backStack.openExport() },
                    )
                }
                entry<ActivityRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
                    DetailScreen(route.id, onBack = { backStack.removeLastOrNull() })
                }
                entry<ExportRoute> { ExportScreen() }
                entry<SettingsRoute> { SettingsScreen() }
                entry<DebugRoute> { DebugScreen() }
            },
        )
    }
}

/** Shows one detail at a time: a new one replaces the current one. */
private fun NavBackStack<NavKey>.openDetail(route: ActivityRoute) {
    removeAll { it is ActivityRoute }
    add(route)
}

@Composable
private fun DetailPlaceholder() {
    Placeholder(
        title = stringResource(R.string.detail_placeholder_title),
        body = stringResource(R.string.detail_placeholder_body),
    )
}

/** Puts the export on top of the overview, keeping an open detail, so back returns to both. */
private fun NavBackStack<NavKey>.openExport() {
    if (lastOrNull() != ExportRoute) add(ExportRoute)
}

/** Switching tabs resets the stack to that tab's root; re-selecting the current tab pops to its root. */
private fun NavBackStack<NavKey>.selectTopLevel(dest: TopLevel) {
    if (size == 1 && first() == dest.route) return
    clear()
    add(dest.route)
}
