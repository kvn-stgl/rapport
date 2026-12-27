package gdn.stieglitz.rapport.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import gdn.stieglitz.rapport.domain.Activity
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.detail.DetailContent
import gdn.stieglitz.rapport.ui.detail.DetailState
import gdn.stieglitz.rapport.ui.overview.OverviewActions
import gdn.stieglitz.rapport.ui.overview.OverviewContent
import gdn.stieglitz.rapport.ui.overview.OverviewState
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Leaving an activity out of reports from the overview and from its details. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h2200dp-xxhdpi")
class LeaveOutTest {
    @get:Rule
    val compose = createComposeRule()

    private val week = sampleWeek()
    private val gym = week.first { it.title == "Upper body" }
    private var excluded by mutableStateOf(Exclusions.NONE)

    @Test
    fun `a long press in the overview leaves an activity out and brings it back`() {
        val opened = mutableListOf<Activity>()
        val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
        val access = SourceAccess(canReadActivities = true, missingOptional = emptySet(), historyLimited = false)
        val data = PeriodData(summarize(week, range, BERLIN), access, stepsWithoutWalks = false)
        val state = OverviewState.Ready(PeriodChoice.DEFAULT, range, LocalDate(2026, 12, 16), BERLIN, data)
        val actions = OverviewActions({}, {}, {}, {}, {}, opened::add, {}, { a, on -> excluded = excluded.set(a, on) }, {})
        compose.setContent {
            RapportTheme(darkTheme = false, dynamicColor = false) {
                OverviewContent(state, false, {}, {}, {}, actions, excluded = excluded)
            }
        }
        fun longPress() {
            compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Upper body"))
            compose.onNodeWithText("Upper body").performTouchInput { longClick() }
        }
        longPress()
        compose.onNodeWithText("Leave out of reports").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Leave out of reports").assertDoesNotExist()
        compose.onNodeWithText("1 activity is left out of reports. The figures here include it.").assertExists()
        assertEquals(Exclusions.NONE.exclude(gym), excluded)
        assertEquals("a long press does not open the activity", emptyList<Activity>(), opened)
        compose.onRoot().captureScreenshot("overview_left_out")

        longPress()
        compose.onNodeWithText("Include in reports").performClick()
        assertEquals(Exclusions.NONE, excluded)
        compose.onNodeWithText("Upper body").performClick()
        assertEquals(listOf(gym), opened)
    }

    @Test
    fun `the details have a switch`() {
        compose.setContent {
            RapportTheme(darkTheme = false, dynamicColor = false) {
                DetailContent(
                    DetailState.Ready(gym, BERLIN, 190, emptyList(), heartRateAllowed = true),
                    onBack = {},
                    included = !excluded.contains(gym),
                    onSetIncluded = { excluded = excluded.set(gym, it) },
                )
            }
        }
        compose.onNodeWithText("Include in reports").assertIsOn().performClick()
        assertEquals(Exclusions.NONE.exclude(gym), excluded)
        compose.onNodeWithText("Include in reports").assertIsOff().performClick()
        assertEquals(Exclusions.NONE, excluded)
    }
}
