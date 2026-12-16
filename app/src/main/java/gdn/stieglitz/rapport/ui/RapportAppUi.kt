package gdn.stieglitz.rapport.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import gdn.stieglitz.rapport.ui.export.ExportScreen
import gdn.stieglitz.rapport.ui.overview.OverviewScreen
import gdn.stieglitz.rapport.ui.settings.SettingsScreen

/**
 * Root of the UI: an adaptive navigation suite (bar on phones, rail on larger screens)
 * around a single Navigation 3 back stack whose first entry is the selected top-level
 * destination.
 */
@Composable
fun RapportAppUi() {
    val backStack = rememberNavBackStack(OverviewRoute)
    val current = topLevelOf(backStack)

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            TopLevel.entries.forEach { dest ->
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
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<OverviewRoute> { OverviewScreen() }
                entry<ExportRoute> { ExportScreen() }
                entry<SettingsRoute> { SettingsScreen() }
            },
        )
    }
}

/** Switching tabs resets the stack to that tab's root; re-selecting the current tab pops to its root. */
private fun NavBackStack<NavKey>.selectTopLevel(dest: TopLevel) {
    if (size == 1 && first() == dest.route) return
    clear()
    add(dest.route)
}
