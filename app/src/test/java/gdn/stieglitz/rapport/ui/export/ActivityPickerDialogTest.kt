package gdn.stieglitz.rapport.ui.export

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import gdn.stieglitz.rapport.domain.Exclusions
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.captureScreenshot
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ActivityPickerDialogTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a tap leaves an activity out, and all can be brought back`() {
        val week = sampleWeek()
        var excluded by mutableStateOf(Exclusions.NONE)
        compose.setContent {
            RapportTheme(darkTheme = false, dynamicColor = false) {
                ActivityPickerDialog(
                    ActivityPicker.Ready(week, emptyMap(), BERLIN),
                    excluded,
                    onInclude = { a, on -> excluded = if (on) excluded.include(a) else excluded.exclude(a) },
                    onIncludeAll = { excluded = Exclusions.NONE },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Include all").assertDoesNotExist()
        compose.onNodeWithText("Upper body").assertIsOn().performClick()
        compose.onNodeWithText("Upper body").assertIsOff()
        assertEquals(Exclusions.NONE.exclude(week.first { it.title == "Upper body" }), excluded)
        compose.onNode(isDialog()).captureScreenshot("export_dialog_activities")
        compose.onNodeWithText("Include all").performClick()
        compose.onNodeWithText("Upper body").assertIsOn()
    }
}
