package gdn.stieglitz.rapport.ui.overview

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodComparison
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.PeriodSummary
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.comparedWith
import gdn.stieglitz.rapport.domain.filtered
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.domain.loadPrevious
import gdn.stieglitz.rapport.domain.previous
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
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
        val today: LocalDate,
        val zone: TimeZone,
        /** Everything loaded for the period, before filtering. */
        val data: PeriodData,
        val filter: ActivityFilter = ActivityFilter.NONE,
        /** [data] restricted to [filter]; what the screen shows. */
        val summary: PeriodSummary = data.filtered(filter, zone),
        /** A reload is running; the old data stays visible meanwhile. */
        val refreshing: Boolean = false,
        /** The period before, unfiltered; null until it is loaded or when there is none to compare with. */
        val previous: PeriodSummary? = null,
    ) : OverviewState {
        /** [summary] against the period before, with the same [filter]. */
        val comparison: PeriodComparison? = previous?.let { summary.comparedWith(it.filtered(filter, zone), today) }

        val availableTypes: List<ActivityType> get() = data.summary.types.map { it.type }
        val availableSources: List<String> get() = data.summary.activities.mapNotNull { it.sourceApp }.distinct().sorted()
    }

    data class Failed(val reason: SourceException.Reason) : OverviewState
}

class OverviewViewModel(
    private val source: ActivitySource,
    private val period: MutableStateFlow<PeriodChoice>,
    private val filter: MutableStateFlow<ActivityFilter>,
    private val settings: StateFlow<Settings>,
    private val lastLoaded: MutableStateFlow<PeriodData?>,
    private val clock: Clock,
    private val zone: () -> TimeZone,
    private val firstDayOfWeek: () -> DayOfWeek,
    /** Called after every successful load, also when nothing has changed. */
    private val onLoaded: () -> Unit = {},
) : ViewModel() {

    private val _state = MutableStateFlow<OverviewState>(OverviewState.Loading)
    val state: StateFlow<OverviewState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var loadedAt: Instant? = null

    init {
        // The screen calls refreshIfStale() on every resume, which also covers the first load.
        // Reload when the period changes (here or on the export screen) or the week start does.
        viewModelScope.launch { period.drop(1).collect { refresh() } }
        // The filter is shared: the weekly reminder clears it on the export screen
        viewModelScope.launch { filter.collect { showFilter(it) } }
        viewModelScope.launch { settings.map { it.firstDayOfWeek }.distinctUntilChanged().drop(1).collect { refresh() } }
    }

    fun select(choice: PeriodChoice) {
        period.value = choice
    }

    fun toggleType(type: ActivityType) = updateFilter { it.toggle(type) }

    fun toggleSource(source: String) = updateFilter { it.toggle(source) }

    fun clearFilter() = updateFilter { ActivityFilter.NONE }

    private fun updateFilter(change: (ActivityFilter) -> ActivityFilter) {
        filter.value = change(filter.value)
        showFilter(filter.value)
    }

    private fun showFilter(wanted: ActivityFilter) = _state.update { current ->
        if (current is OverviewState.Ready) current.withFilter(wanted) else current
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
            if (next is OverviewState.Ready) {
                loadedAt = clock.now()
                lastLoaded.value = next.data
                filter.value = next.filter
                onLoaded()
            }
            // Numbers already compared stay until the new ones are there
            val shown = (_state.value as? OverviewState.Ready)?.takeIf { it.choice == (next as? OverviewState.Ready)?.choice }
            _state.value = if (next is OverviewState.Ready && shown?.range == next.range) next.copy(previous = shown.previous) else next
            if (next is OverviewState.Ready) {
                // Last, so the comparison neither delays the overview nor takes its call quota
                val days = next.choice.preset.previous(next.range)
                val previous = loadPrevious(source, next.range, days, next.data.access, clock.now(), next.zone)
                _state.update { current -> if (current is OverviewState.Ready) current.copy(previous = previous) else current }
            }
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
                val today = clock.todayIn(zone)
                val range = choice.resolve(today, firstDayOfWeek())
                OverviewState.Ready(choice, range, today, zone, loadPeriod(source, range, zone)).withFilter(filter.value)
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

    private fun OverviewState.Ready.withFilter(wanted: ActivityFilter): OverviewState.Ready {
        val f = wanted.restrictTo(availableTypes.toSet(), availableSources.toSet())
        return copy(filter = f, summary = data.filtered(f, zone))
    }

    private companion object {
        const val TAG = "Overview"
        val STALE_AFTER = 1.minutes
    }
}
