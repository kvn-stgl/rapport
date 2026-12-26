package gdn.stieglitz.rapport.ui.debug

import android.content.Context
import android.os.Build
import androidx.annotation.StringRes
import gdn.stieglitz.rapport.AppContainer
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.ui.appVersion
import kotlinx.coroutines.CancellationException

/** Technical names and values under a translated title. */
data class StateSection(@param:StringRes val title: Int, val values: List<Pair<String, String>>)

/** Reads the state directly from Health Connect, past the log, so that looking at it does not fill the log. */
internal suspend fun readState(context: Context, container: AppContainer): List<StateSection> = listOf(
    StateSection(
        R.string.debug_state_app,
        listOf(
            "version" to appVersion(context),
            "android" to "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})",
            "device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "timeZone" to container.zone().id,
            "locale" to context.resources.configuration.locales[0].toLanguageTag(),
            "firstDayOfWeek" to container.firstDayOfWeek().name,
        ),
    ),
    StateSection(
        R.string.debug_state_health_connect,
        listOf(
            "availability" to container.healthConnect.availability().name,
            "grantedPermissions" to permissionsText { container.healthConnect.grantedPermissions() },
            "cachedMetrics" to container.healthConnect.cacheSize().toString(),
        ),
    ),
    StateSection(R.string.debug_state_period, periodValues(container.lastLoaded.value)),
)

/** The granted permissions, or why they cannot be read: without Health Connect, asking for them throws. */
internal suspend fun permissionsText(read: suspend () -> Set<String>): String = try {
    read().map { it.substringAfterLast('.') }.sorted().joinToString("\n").ifEmpty { "none" }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    e.toString()
}

internal fun periodValues(data: PeriodData?): List<Pair<String, String>> {
    if (data == null) return listOf("lastLoaded" to "none")
    val shown = data.summary.activities
    return listOf(
        "range" to "${data.summary.range.start} / ${data.summary.range.endInclusive}",
        "activities" to shown.size.toString(),
        "hiddenDuplicates" to data.duplicates.values.sumOf { it.size }.toString(),
        "sourceApps" to (shown + data.duplicates.values.flatten()).groupingBy { it.sourceApp }.eachCount()
            .entries.joinToString("\n") { (app, n) -> "$app: $n" }.ifEmpty { "none" },
        "missingOptional" to data.access.missingOptional.joinToString().ifEmpty { "none" },
        "historyLimited" to data.access.historyLimited.toString(),
        "stepsWithoutWalks" to data.stepsWithoutWalks.toString(),
    )
}
