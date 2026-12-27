package gdn.stieglitz.rapport

import android.app.Application
import android.os.Process
import gdn.stieglitz.rapport.data.ExportFiles
import gdn.stieglitz.rapport.data.HealthConnectActivitySource
import gdn.stieglitz.rapport.data.ReportWriters
import gdn.stieglitz.rapport.data.SettingsStore
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DebugLog
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.LoggingActivitySource
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.reminder.ReminderScheduler
import gdn.stieglitz.rapport.widget.WeekWidget
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Clock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext

/** Application entry point; owns the hand-wired [AppContainer]. */
class RapportApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // androidx.pdf parses documents in an isolated process. Android creates this class there
        // too, but without access to the app's files, so building the container would crash it.
        if (Process.isIsolated()) return
        container = AppContainer(this)
    }
}

/**
 * Manual dependency wiring. There is no DI framework on purpose: the graph is small and
 * this keeps the build fast and the wiring readable.
 */
class AppContainer(app: Application) {
    private val appScope = CoroutineScope(SupervisorJob())

    val healthConnect = HealthConnectActivitySource(app)
    val clock: Clock = Clock.System
    val settingsStore = SettingsStore(app)

    private val _settings = MutableStateFlow(Settings())
    private val settingsLoaded = CompletableDeferred<Unit>()

    /** Current settings; defaults until the store has been read once. */
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    /** Filled only in developer mode. */
    val debugLog = DebugLog()

    /** [healthConnect], with its calls logged in developer mode. */
    val source: ActivitySource = LoggingActivitySource(healthConnect, debugLog, clock) {
        // The first calls after a cold start come before the settings are read
        awaitSettings()
        settings.value.developerMode
    }

    private val reminders = ReminderScheduler(app, clock)

    /**
     * The week a tapped reminder asks a report for: the app opens the export, which creates the
     * report and sets this back to null.
     */
    val reportRequest = MutableStateFlow<DateRange?>(null)

    /** The selected period, shared by the overview and the export while the app runs. */
    val period = MutableStateFlow(PeriodChoice.DEFAULT)

    /** The overview's activity filter; the export uses it too, so the report shows what the screen shows. */
    val filter = MutableStateFlow(ActivityFilter.NONE)

    /**
     * Activities left out of exports, chosen in the overview, the detail or the export screen.
     * Never on disk; the activity saves them in its instance state, because a workout that was left
     * out must not be back in the report after Android ended the process in the background.
     */
    val excluded = MutableStateFlow(Exclusions.NONE)

    /**
     * The last period loaded by the overview, so the detail screen and the export can use it
     * without reading Health Connect again. Memory only; null after process death.
     */
    val lastLoaded = MutableStateFlow<PeriodData?>(null)

    /** Counts the overview's loads; unlike [lastLoaded] it also changes when the data did not. */
    val loads = MutableStateFlow(0)

    /** True after a tap on the widget, until the overview is shown. */
    val overviewRequest = MutableStateFlow(false)

    val weekWidget = WeekWidget(app, clock, ::zone)

    val exportFiles = ExportFiles(app)
    val reportWriters = ReportWriters(app)

    init {
        // Exports are temporary: remove those older than a day
        appScope.launch { exportFiles.cleanUp() }
        appScope.launch {
            settingsStore.settings.collect {
                _settings.value = it
                settingsLoaded.complete(Unit)
            }
        }
        appScope.launch {
            settings.map { it.developerMode }.distinctUntilChanged().collect { on -> if (!on) debugLog.clear() }
        }
        // Also on every start of the process, which brings the alarm back after a force stop
        appScope.launch {
            awaitSettings()
            settings.map { it.reminder }.distinctUntilChanged().collect { syncReminder() }
        }
    }

    /** Suspends until [settings] holds the stored values, which matters right after a cold start. */
    suspend fun awaitSettings() = settingsLoaded.await()

    /**
     * Keeps the widget up to date for as long as it runs: at the start, after the overview has
     * read new data, and when the week starts on another day. Only while the app is visible.
     */
    suspend fun keepWidgetFresh() {
        awaitSettings()
        combine(settings.map { it.firstDayOfWeek }.distinctUntilChanged(), loads) { _, _ -> }
            .collectLatest { weekWidget.refresh(source, firstDayOfWeek()) }
    }

    /** Shows the weekly reminder if it is due and plans the next one. */
    fun syncReminder(onDone: () -> Unit) {
        appScope.launch {
            try {
                awaitSettings()
                syncReminder()
            } finally {
                onDone()
            }
        }
    }

    private suspend fun syncReminder() {
        // An unreadable file must not look like "turned off", which would cancel the alarm
        val stored = settingsStore.readOrNull() ?: return
        reminders.sync(stored.reminder, firstDayOfWeek(), zone())
    }

    /** Read on every use, so a change of time zone or locale applies without a restart. */
    fun zone(): TimeZone = TimeZoneContext.System.currentTimeZone()

    /** The first day of the week from the settings, or the device locale's. */
    fun firstDayOfWeek(): DayOfWeek = settings.value.firstDayOfWeek ?: localeFirstDayOfWeek()

    private fun localeFirstDayOfWeek(): DayOfWeek = DayOfWeek(WeekFields.of(Locale.getDefault()).firstDayOfWeek.value)
}
