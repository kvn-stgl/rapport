package gdn.stieglitz.rapport.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import gdn.stieglitz.rapport.R
import kotlinx.serialization.Serializable

/** Navigation 3 keys. Every key must be @Serializable so the back stack survives process death. */
@Serializable
sealed interface Route : NavKey

@Serializable
data object OverviewRoute : Route

@Serializable
data object ExportRoute : Route

@Serializable
data object SettingsRoute : Route

/** Only in developer mode. */
@Serializable
data object DebugRoute : Route

/** Detail of one activity of the overview's last loaded period. */
@Serializable
data class ActivityRoute(val id: String) : Route

/** The top-level destinations shown in the navigation bar or rail; [Debug] only in developer mode. */
enum class TopLevel(val route: Route, @param:StringRes val label: Int, val icon: ImageVector) {
    Overview(OverviewRoute, R.string.nav_overview, Icons.Outlined.Insights),
    Export(ExportRoute, R.string.nav_export, Icons.Outlined.PictureAsPdf),
    Settings(SettingsRoute, R.string.nav_settings, Icons.Outlined.Settings),
    Debug(DebugRoute, R.string.nav_debug, Icons.Outlined.BugReport),
}

/**
 * The top-level destination shown: the last top-level route on the stack. Usually that is the
 * root, but "Create report" puts the export on top of the overview so back returns there.
 */
fun topLevelOf(backStack: List<NavKey>): TopLevel =
    backStack.asReversed().firstNotNullOfOrNull { key -> TopLevel.entries.firstOrNull { it.route == key } } ?: TopLevel.Overview
