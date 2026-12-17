package gdn.stieglitz.rapport.ui.detail

import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.sampleHeartRate
import gdn.stieglitz.rapport.testing.sampleWeek
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    private val week = sampleWeek()
    private val run = week[1]
    private val access = SourceAccess(canReadActivities = true, missingOptional = emptySet(), historyLimited = false)
    private val loaded = MutableStateFlow<PeriodData?>(
        PeriodData(summarize(week, DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)), BERLIN), access, stepsWithoutWalks = false),
    )
    private val source = FakeActivitySource(heartRate = sampleHeartRate(run))
    private val settings = MutableStateFlow(Settings(maxHeartRate = 185))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `shows the activity and loads its heart rate`() = runTest {
        val vm = DetailViewModel(run.id, loaded, source, settings, BERLIN)
        advanceUntilIdle()
        val state = vm.state.value as DetailState.Ready
        assertEquals(run, state.activity)
        assertEquals(185, state.maxHeartRate)
        assertTrue(state.heartRate!!.isNotEmpty())
    }

    @Test
    fun `without heart rate permission nothing is read`() = runTest {
        loaded.value = loaded.value!!.copy(access = access.copy(missingOptional = setOf(OptionalData.HEART_RATE)))
        val vm = DetailViewModel(run.id, loaded, source, settings, BERLIN)
        advanceUntilIdle()
        assertEquals(emptyList<Any>(), (vm.state.value as DetailState.Ready).heartRate)
    }

    @Test
    fun `unknown id means missing`() = runTest {
        assertEquals(DetailState.Missing, DetailViewModel("nope", loaded, source, settings, BERLIN).state.value)
        assertEquals(DetailState.Missing, DetailViewModel(run.id, MutableStateFlow(null), source, settings, BERLIN).state.value)
    }
}
