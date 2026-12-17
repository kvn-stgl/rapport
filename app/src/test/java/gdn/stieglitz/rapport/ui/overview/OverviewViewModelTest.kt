package gdn.stieglitz.rapport.ui.overview

import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OverviewViewModelTest {
    private val source = FakeActivitySource(
        activities = listOf(
            activity("2026-12-08T18:00"),
            activity("2026-12-15T18:00"),
        ),
    )
    private val period = MutableStateFlow(PeriodChoice.DEFAULT)

    // Wednesday, 16 December 2026, noon in Berlin; tests move it forward
    private var now = at("2026-12-16T12:00")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }

    private val settings = MutableStateFlow(Settings())
    private val lastLoaded = MutableStateFlow<PeriodData?>(null)

    private val filter = MutableStateFlow(ActivityFilter.NONE)

    private fun vm() = OverviewViewModel(source, period, filter, settings, lastLoaded, clock, { BERLIN }, { DayOfWeek.MONDAY })

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `loads last week by default`() = runTest {
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        val state = vm.state.value as OverviewState.Ready
        assertEquals(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13)), state.range)
        assertEquals(1, state.data.summary.count)
    }

    @Test
    fun `changing the period reloads`() = runTest {
        val vm = vm().apply { refresh() }
        vm.select(PeriodChoice(PeriodPreset.THIS_WEEK))
        advanceUntilIdle()
        val state = vm.state.value as OverviewState.Ready
        assertEquals(PeriodPreset.THIS_WEEK, state.choice.preset)
        assertEquals(1, state.data.summary.count)
        assertEquals(at("2026-12-15T18:00"), state.data.summary.activities.single().start)
    }

    @Test
    fun `this week is compared with the same days of last week`() = runTest {
        val vm = vm().apply { refresh() }
        vm.select(PeriodChoice(PeriodPreset.THIS_WEEK))
        advanceUntilIdle()
        val comparison = (vm.state.value as OverviewState.Ready).comparison
        assertEquals(DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 9)), comparison?.previous)
        assertEquals(0, comparison?.count)
        assertEquals(0, comparison?.durationPercent)
    }

    @Test
    fun `a filter cleared elsewhere is cleared on the overview too`() = runTest {
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        val type = (vm.state.value as OverviewState.Ready).data.summary.activities.single().type
        vm.toggleType(type)
        assertTrue((vm.state.value as OverviewState.Ready).filter.isActive)
        filter.value = ActivityFilter.NONE
        advanceUntilIdle()
        assertEquals(ActivityFilter.NONE, (vm.state.value as OverviewState.Ready).filter)
    }

    @Test
    fun `without permission the app asks for it`() = runTest {
        source.access = SourceAccess.NONE
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(OverviewState.NeedsPermission, vm.state.value)
    }

    @Test
    fun `missing Health Connect is reported`() = runTest {
        source.availability = SourceAvailability.NEEDS_INSTALL_OR_UPDATE
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(OverviewState.Unavailable(SourceAvailability.NEEDS_INSTALL_OR_UPDATE), vm.state.value)
    }

    @Test
    fun `revoked permission while reading leads back to onboarding`() = runTest {
        source.failWith = SourceException.Reason.PERMISSION
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(OverviewState.NeedsPermission, vm.state.value)
    }

    @Test
    fun `rate limit is an error with retry`() = runTest {
        source.failWith = SourceException.Reason.RATE_LIMITED
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(OverviewState.Failed(SourceException.Reason.RATE_LIMITED), vm.state.value)

        source.failWith = null
        vm.refresh()
        advanceUntilIdle()
        assertTrue(vm.state.value is OverviewState.Ready)
    }

    @Test
    fun `revoking an optional permission mid-read retries instead of onboarding`() = runTest {
        source.throwOnce = SourceException(SourceException.Reason.PERMISSION)
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertTrue(vm.state.value is OverviewState.Ready)
    }

    @Test
    fun `unexpected errors become a retryable error, not a crash`() = runTest {
        source.throwOnce = IllegalArgumentException("undocumented")
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(OverviewState.Failed(SourceException.Reason.UNAVAILABLE), vm.state.value)
    }

    @Test
    fun `resuming reloads only stale data`() = runTest {
        // Each load reads the period and the one before it
        val vm = vm().apply { refreshIfStale() }
        advanceUntilIdle()
        assertEquals(2, source.activityQueries.size)

        now += 30.seconds
        vm.refreshIfStale()
        advanceUntilIdle()
        assertEquals(2, source.activityQueries.size)

        now += 2.minutes
        vm.refreshIfStale()
        advanceUntilIdle()
        assertEquals(4, source.activityQueries.size)
    }

    @Test
    fun `filter narrows the summary and survives a reload`() = runTest {
        source.activities = listOf(
            activity("2026-12-08T07:00", type = ActivityType.RUNNING),
            activity("2026-12-09T18:00", type = ActivityType.STRENGTH),
        )
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        vm.toggleType(ActivityType.RUNNING)
        assertEquals(1, (vm.state.value as OverviewState.Ready).summary.count)
        // The unfiltered data stays available for the chips
        assertEquals(2, (vm.state.value as OverviewState.Ready).availableTypes.size)

        vm.refresh()
        advanceUntilIdle()
        assertEquals(1, (vm.state.value as OverviewState.Ready).summary.count)

        vm.clearFilter()
        assertEquals(2, (vm.state.value as OverviewState.Ready).summary.count)
    }

    @Test
    fun `a loaded period is shared for the detail screen`() = runTest {
        val vm = vm().apply { refresh() }
        advanceUntilIdle()
        assertEquals(1, lastLoaded.value?.summary?.count)
    }
}
