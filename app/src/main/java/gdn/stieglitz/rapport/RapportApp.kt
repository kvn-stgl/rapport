package gdn.stieglitz.rapport

import android.app.Application
import gdn.stieglitz.rapport.data.HealthConnectActivitySource
import gdn.stieglitz.rapport.domain.PeriodChoice
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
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
    val source = HealthConnectActivitySource(app)
    val clock: Clock = Clock.System

    /** The selected period, shared by the overview and the export while the app runs. */
    val period = MutableStateFlow(PeriodChoice.DEFAULT)

    /** Read on every use, so a change of time zone or locale applies without a restart. */
    fun zone(): TimeZone = TimeZone.currentSystemDefault()

    fun firstDayOfWeek(): DayOfWeek = DayOfWeek(WeekFields.of(Locale.getDefault()).firstDayOfWeek.value)
}
