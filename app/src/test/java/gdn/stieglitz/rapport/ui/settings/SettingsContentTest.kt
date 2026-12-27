package gdn.stieglitz.rapport.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.ui.captureScreenshot
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import kotlinx.datetime.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp-xxhdpi")
class SettingsContentTest {
    @get:Rule
    val compose = createComposeRule()

    private var settings by mutableStateOf(Settings())

    @Before
    fun show() = compose.setContent {
        RapportTheme(darkTheme = false, dynamicColor = false) {
            SettingsContent(settings, version = "1.2.3", onChange = {
                settings = it(settings)
            }, onOpenHealthConnect = {}, onOpenPrivacy = {})
        }
    }

    private fun inDialog(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    @Test
    fun `a row shows its value, and picking another one closes the dialog`() {
        compose.onNodeWithText("Detail level").performClick()
        compose.onNode(isDialog()).captureScreenshot("settings_dialog_detail_level")
        inDialog("Detailed").performClick()
        assertEquals(DetailLevel.DETAILED, settings.detailLevel)
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithText("Detailed").assertIsDisplayed()
    }

    @Test
    fun `several figures can be turned off in one go`() {
        compose.onNodeWithText("Figures in the report").performClick()
        inDialog("Calories").performClick()
        inDialog("Active time").performClick()
        compose.onNode(isDialog()).captureScreenshot("settings_dialog_figures")
        inDialog("Close").performClick()
        assertEquals(setOf(ReportField.DISTANCE), settings.reportFields)
    }

    @Test
    fun `the dates in the chart can be turned on`() {
        compose.onNodeWithText("Date next to the weekday").performClick()
        assertEquals(true, settings.chartDatesInReport)
    }

    // The text dialogs themselves cannot run here: a text field in a dialog never becomes idle in Robolectric
    @Test
    fun `a heart rate must be plausible, and empty means the default`() {
        assertEquals(listOf("", "120", "230"), listOf("", "18", "119", "120", "230", "231", "abc").filter(::isMaxHeartRateInput))
    }

    @Test
    fun `seven taps on the version turn the developer mode on, its switch turns it off`() {
        compose.onNodeWithText("Developer mode").assertDoesNotExist()
        repeat(6) { compose.onNodeWithText("Version").performClick() }
        assertEquals(false, settings.developerMode)
        compose.onNodeWithText("Version").performClick()
        assertEquals(true, settings.developerMode)
        compose.onNodeWithText("Developer mode").performClick()
        assertEquals(false, settings.developerMode)
        compose.onNodeWithText("Developer mode").assertDoesNotExist()
    }

    @Test
    fun `day and time show only while the reminder is on`() {
        compose.onNodeWithText("Day").assertDoesNotExist()
        settings = settings.copy(reminder = settings.reminder.copy(enabled = true))
        compose.onNodeWithText("Day").performClick()
        inDialog("Sunday").performClick()
        assertEquals(DayOfWeek.SUNDAY, settings.reminder.day)
    }
}
