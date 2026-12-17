package gdn.stieglitz.rapport

import android.app.Application
import gdn.stieglitz.rapport.data.ExportFiles
import gdn.stieglitz.rapport.data.HealthConnectActivitySource
import gdn.stieglitz.rapport.data.ReportWriters
import gdn.stieglitz.rapport.data.SettingsStore
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone

/** Application entry point; owns the hand-wired [AppContainer]. */
class RapportApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * Manual dependency wiring. There is no DI framework on purpose: the graph is small and
 * this keeps the build fast and the wiring readable.
 */
class AppContainer(app: Application) {
    private val appScope = CoroutineScope(SupervisorJob())

    val source = HealthConnectActivitySource(app)
    val clock: Clock = Clock.System
    val settingsStore = SettingsStore(app)

    /** Current settings; defaults until the store has been read once. */
    val settings: StateFlow<Settings> = settingsStore.settings.stateIn(appScope, SharingStarted.Eagerly, Settings())

    /** The selected period, shared by the overview and the export while the app runs. */
    val period = MutableStateFlow(PeriodChoice.DEFAULT)

    /** The overview's activity filter; the export uses it too, so the report shows what the screen shows. */
    val filter = MutableStateFlow(ActivityFilter.NONE)

    /**
     * The last period loaded by the overview, so the detail screen and the export can use it
     * without reading Health Connect again. Memory only; null after process death.
     */
    val lastLoaded = MutableStateFlow<PeriodData?>(null)

    val exportFiles = ExportFiles(app)
    val reportWriters = ReportWriters(app)

    init {
        // Exports are temporary: remove those older than a day
        appScope.launch { exportFiles.cleanUp() }
    }

    /** Read on every use, so a change of time zone or locale applies without a restart. */
    fun zone(): TimeZone = TimeZone.currentSystemDefault()

    /** The first day of the week from the settings, or the device locale's. */
    fun firstDayOfWeek(): DayOfWeek = settings.value.firstDayOfWeek ?: localeFirstDayOfWeek()

    private fun localeFirstDayOfWeek(): DayOfWeek = DayOfWeek(WeekFields.of(Locale.getDefault()).firstDayOfWeek.value)
}
