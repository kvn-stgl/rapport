package gdn.stieglitz.rapport.ui.detail

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.HeartRateSample
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

sealed interface DetailState {
    /** The activity is no longer in memory (e.g. after the app was killed); go back. */
    data object Missing : DetailState

    data class Ready(
        val activity: Activity,
        val zone: TimeZone,
        val maxHeartRate: Int,
        /** Null while loading. Empty when there is none or no permission. */
        val heartRate: List<HeartRateSample>?,
        val heartRateAllowed: Boolean,
        /** Shows the raw data and [duplicates]. */
        val developerMode: Boolean = false,
        /** Recordings of the same workout that are hidden in favor of this one. */
        val duplicates: List<Activity> = emptyList(),
    ) : DetailState
}

class DetailViewModel(
    activityId: String,
    lastLoaded: StateFlow<PeriodData?>,
    private val source: ActivitySource,
    settings: StateFlow<Settings>,
    zone: TimeZone,
) : ViewModel() {

    private val _state = MutableStateFlow<DetailState>(DetailState.Missing)
    val state: StateFlow<DetailState> = _state.asStateFlow()

    init {
        val data = lastLoaded.value
        val activity = data?.summary?.activities?.firstOrNull { it.id == activityId }
        if (activity != null) {
            val allowed = OptionalData.HEART_RATE !in data.access.missingOptional
            val ready = DetailState.Ready(
                activity,
                zone,
                settings.value.effectiveMaxHeartRate,
                if (allowed) null else emptyList(),
                allowed,
                developerMode = settings.value.developerMode,
                duplicates = data.duplicates[activity.id].orEmpty(),
            )
            _state.value = ready
            if (allowed) loadHeartRate(ready)
        }
    }

    private fun loadHeartRate(ready: DetailState.Ready) {
        viewModelScope.launch {
            val samples = try {
                source.heartRate(ready.activity.start, ready.activity.end)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The rest of the screen stays useful without the curve
                Log.w("Detail", "Heart rate could not be read", e)
                emptyList()
            }
            _state.value = ready.copy(heartRate = samples)
        }
    }
}
