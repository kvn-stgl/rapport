package gdn.stieglitz.rapport.ui.overview

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.loadPeriod
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

sealed interface OverviewState {
    data object Loading : OverviewState

    /** Health Connect is missing, outdated or unsupported. */
    data class Unavailable(val availability: SourceAvailability) : OverviewState

    /** Health Connect works, but reading activities is not allowed yet. */
    data object NeedsPermission : OverviewState

    data class Ready(
        val choice: PeriodChoice,
        val range: DateRange,
        val data: PeriodData,
        /** A reload for a new period is running; the old data stays visible meanwhile. */
        val refreshing: Boolean = false,
    ) : OverviewState

    data class Failed(val reason: SourceException.Reason) : OverviewState
}

class OverviewViewModel(
    private val source: ActivitySource,
    private val period: MutableStateFlow<PeriodChoice>,
    private val clock: Clock,
    private val zone: () -> TimeZone,
    private val firstDayOfWeek: () -> DayOfWeek,
) : ViewModel() {

    private val _state = MutableStateFlow<OverviewState>(OverviewState.Loading)
    val state: StateFlow<OverviewState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var loadedAt: Instant? = null

    init {
        // The screen calls refresh() on every resume, which also covers the first load.
        // Reload when the period changes (here or on the export screen).
        viewModelScope.launch { period.drop(1).collect { refresh() } }
    }

    fun select(choice: PeriodChoice) {
        period.value = choice
    }

    /**
     * Called when the screen resumes. Reloads unless data was loaded less than [STALE_AFTER]
     * ago, so switching apps or rotating does not spend Health Connect's call quota.
     * Without data (onboarding, error) it always reloads: the user may have just changed
     * permissions in the Health Connect settings.
     */
    fun refreshIfStale() {
        val last = loadedAt
        if (_state.value !is OverviewState.Ready || last == null || clock.now() - last >= STALE_AFTER) refresh()
    }

    /** Reloads everything; call after the permission dialog or when the user asks. */
    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { current -> if (current is OverviewState.Ready) current.copy(refreshing = true) else OverviewState.Loading }
            val next = load()
            if (next is OverviewState.Ready) loadedAt = clock.now()
            _state.value = next
        }
    }

    private suspend fun load(retryAfterPermissionChange: Boolean = true): OverviewState = try {
        val availability = source.availability()
        when {
            availability != SourceAvailability.AVAILABLE -> OverviewState.Unavailable(availability)

            !source.access().canReadActivities -> OverviewState.NeedsPermission

            else -> {
                val zone = zone()
                val choice = period.value
                val range = choice.resolve(clock.todayIn(zone), firstDayOfWeek())
                OverviewState.Ready(choice, range, loadPeriod(source, range, zone))
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SourceException) {
        when {
            e.reason != SourceException.Reason.PERMISSION -> OverviewState.Failed(e.reason)

            // An optional permission was revoked mid-read: the next read asks only for
            // what is still granted. Only the core permission sends the user to onboarding.
            retryAfterPermissionChange -> load(retryAfterPermissionChange = false)

            else -> OverviewState.NeedsPermission
        }
    } catch (e: Exception) {
        // Health Connect may fail in ways it does not document; never crash the app for it
        Log.w(TAG, "Loading activities failed", e)
        OverviewState.Failed(SourceException.Reason.UNAVAILABLE)
    }

    private companion object {
        const val TAG = "Overview"
        val STALE_AFTER = 1.minutes
    }
}
