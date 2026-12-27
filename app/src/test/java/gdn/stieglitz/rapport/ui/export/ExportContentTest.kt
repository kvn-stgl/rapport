package gdn.stieglitz.rapport.ui.export

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.ui.captureScreenshot
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import java.io.File
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h500dp-xxhdpi")
class ExportContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val done = ExportResult.Done(File("rapport.pdf"), ExportFormat.PDF, range, 6, emptyList(), "")

    private var options by mutableStateOf(ExportOptions(DetailLevel.STANDARD))
    private var settings by mutableStateOf(Settings())
    private var filter by mutableStateOf(ActivityFilter.NONE)
    private var result by mutableStateOf<ExportResult>(ExportResult.None)
    private val calls = mutableListOf<String>()

    private fun show() = compose.setContent {
        RapportTheme(darkTheme = false, dynamicColor = false) {
            ExportContent(
                PeriodChoice.DEFAULT,
                range,
                LocalDate(2026, 12, 16),
                options,
                settings,
                filter,
                result,
                ExportActions(
                    onPickActivities = { calls += "pick" },
                    onClearFilter = { filter = ActivityFilter.NONE },
                    onSettings = { settings = it(settings) },
                    onSelectPeriod = {},
                    onOptions = { options = it(options) },
                    onCreate = { calls += "create" },
                    onShare = { calls += "share" },
                    onSave = { calls += "save" },
                    onView = { calls += "view" },
                    onPrint = { calls += "print" },
                    onOpenWith = { calls += "open" },
                ),
            )
        }
    }

    private fun inDialog(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    private fun menu(item: String) {
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText(item).performClick()
    }

    @Test
    fun `the next step is in view on a small screen without scrolling`() {
        filter = ActivityFilter.NONE.toggle(ActivityType.CYCLING)
        show()
        compose.onNodeWithText("Create PDF").assertIsDisplayed().performClick()
        result = ExportResult.Working
        compose.onNodeWithContentDescription("Creating the export").assertIsDisplayed()
        compose.onNodeWithText("Create PDF").assertDoesNotExist()
        result = done
        compose.onNodeWithText("Share").assertIsDisplayed().performClick()
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Full screen").performClick()
        assertEquals(listOf("create", "share", "save", "view"), calls)
    }

    @Test
    fun `the menu has the rare actions, printing only for a PDF`() {
        result = done
        show()
        menu("Print")
        menu("Open in another app")
        menu("Create again")
        assertEquals(listOf("print", "open", "create"), calls)
        result = done.copy(format = ExportFormat.CSV)
        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Open in another app").assertIsDisplayed()
        compose.onNodeWithText("Print").assertDoesNotExist()
    }

    @Test
    fun `a failure is brought into view`() {
        show()
        compose.onNodeWithText("Comment").performScrollTo()
        result = ExportResult.Failed(ExportResult.Failed.Reason.WRITE)
        compose.onNodeWithText("The file could not be created. Please try again.").assertIsDisplayed()
        compose.onNodeWithText("Create PDF").assertIsDisplayed()
    }

    @Test
    fun `the filter is named and can be cleared`() {
        filter = ActivityFilter.NONE.toggle(ActivityType.CYCLING).toggle(ActivityType.RUNNING)
        show()
        compose.onNodeWithText("Running · Cycling", substring = true).assertExists()
        compose.onNodeWithContentDescription("Clear filter").performScrollTo().performClick()
        assertEquals(ActivityFilter.NONE, filter)
        compose.onNodeWithText("Filter").assertDoesNotExist()
    }

    @Test
    fun `the detail level is picked in a dialog`() {
        show()
        compose.onNodeWithText("Detail level").performScrollTo().performClick()
        inDialog("Compact").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        assertEquals(DetailLevel.COMPACT, options.level)
    }

    @Test
    fun `a report started by the reminder closes an open dialog`() {
        show()
        compose.onNodeWithText("Detail level").performScrollTo().performClick()
        compose.onNode(isDialog()).assertExists()
        options = options.copy(resets = 1)
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-xxhdpi")
    fun `the contents change the settings`() {
        show()
        compose.onNodeWithText("Contents").performClick()
        inDialog("Calories").performClick()
        inDialog("Date next to the weekday").performClick()
        inDialog("Compare with the period before").performClick()
        compose.onNode(isDialog()).captureScreenshot("export_dialog_contents")
        inDialog("Close").performClick()
        assertEquals(
            Settings(reportFields = ReportField.ALL - ReportField.CALORIES, chartDatesInReport = true, compareInReport = false),
            settings,
        )
        compose.onNodeWithText("Active time · Distance").assertIsDisplayed()
    }

    @Test
    fun `a CSV offers only what applies to it`() {
        options = options.copy(format = ExportFormat.CSV)
        show()
        compose.onNodeWithText("Create CSV").assertIsDisplayed()
        compose.onNodeWithText("Detail level").assertDoesNotExist()
        compose.onNodeWithText("Comment").assertDoesNotExist()
        compose.onNodeWithText("Contents").performScrollTo().performClick()
        inDialog("Distance").assertExists()
        inDialog("Compare with the period before").assertDoesNotExist()
        inDialog("Date next to the weekday").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "de-w360dp-h640dp-night-xxhdpi", fontScale = 2f)
    fun large_font_de() {
        result = done
        show()
        compose.onRoot().captureScreenshot("export_done_large_font_de")
    }
}
