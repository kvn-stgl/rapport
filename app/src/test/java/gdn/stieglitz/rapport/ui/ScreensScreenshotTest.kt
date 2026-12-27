package gdn.stieglitz.rapport.ui

import android.content.Context
import android.graphics.Canvas
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.ActivityMetrics
import gdn.stieglitz.rapport.domain.ActivityType
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DebugLog
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.OptionalData
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.SourceRecord
import gdn.stieglitz.rapport.domain.Sport
import gdn.stieglitz.rapport.domain.WeeklyReminder
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.report.ReportOptions
import gdn.stieglitz.rapport.report.buildReport
import gdn.stieglitz.rapport.report.pdf.PdfReportRenderer
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.activity
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleHeartRate
import gdn.stieglitz.rapport.testing.samplePreviousWeek
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.debug.DebugContent
import gdn.stieglitz.rapport.ui.debug.StateSection
import gdn.stieglitz.rapport.ui.debug.periodValues
import gdn.stieglitz.rapport.ui.detail.DetailContent
import gdn.stieglitz.rapport.ui.detail.DetailState
import gdn.stieglitz.rapport.ui.export.ExportActions
import gdn.stieglitz.rapport.ui.export.ExportContent
import gdn.stieglitz.rapport.ui.export.ExportOptions
import gdn.stieglitz.rapport.ui.export.ExportResult
import gdn.stieglitz.rapport.ui.overview.OverviewActions
import gdn.stieglitz.rapport.ui.overview.OverviewContent
import gdn.stieglitz.rapport.ui.overview.OverviewState
import gdn.stieglitz.rapport.ui.settings.SettingsContent
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import java.io.File
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h1600dp-xxhdpi")
class ScreensScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val week = sampleWeek()
    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val access = SourceAccess(canReadActivities = true, missingOptional = setOf(OptionalData.POWER), historyLimited = false)
    private val data = PeriodData(summarize(week, range, BERLIN), access, stepsWithoutWalks = false)
    private val weekBefore = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6))
    private val ready = OverviewState.Ready(
        PeriodChoice.DEFAULT,
        range,
        LocalDate(2026, 12, 16),
        BERLIN,
        data,
        previous = summarize(samplePreviousWeek(), weekBefore, BERLIN),
    )
    private val noActions = OverviewActions({}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})

    private fun capture(name: String, dark: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            RapportTheme(darkTheme = dark, dynamicColor = false) { Surface { content() } }
        }
        compose.onRoot().captureScreenshot(name)
    }

    private fun overview(state: OverviewState) = @Composable {
        OverviewContent(state, showSettingsLink = false, onConnect = {}, onOpenSettings = {}, onRetry = {}, actions = noActions)
    }

    @Test
    fun overview_light() = capture("overview_light", content = overview(ready))

    @Test
    @Config(qualifiers = "+de-night")
    fun overview_dark_de() = capture("overview_dark_de", dark = true, content = overview(ready))

    @Test
    @Config(qualifiers = "+de", fontScale = 2f)
    fun overview_large_font_de() = capture("overview_large_font_de", content = overview(ready))

    @Test
    fun overview_empty() = capture(
        "overview_empty",
        content = overview(
            ready.copy(data = data.copy(summary = summarize(emptyList(), range, BERLIN)), summary = summarize(emptyList(), range, BERLIN)),
        ),
    )

    @Test
    @Config(qualifiers = "+de-h2000dp")
    fun overview_elliptical_de() {
        val elliptical = activity("2026-12-09T18:00", 40.minutes, ActivityType.ELLIPTICAL, metrics = ActivityMetrics(activeKcal = 350.0))
        val summary = summarize(week + elliptical, range, BERLIN)
        capture("overview_elliptical_de", content = overview(ready.copy(data = data.copy(summary = summary), summary = summary)))
    }

    @Test
    @Config(qualifiers = "+de-h2000dp")
    fun overview_more_types_de() {
        val activities = listOf(
            activity("2026-12-07T18:00", 40.minutes, ActivityType.STAIR_CLIMBING),
            activity("2026-12-08T18:00", 35.minutes, ActivityType.HIIT),
            activity("2026-12-09T18:00", 50.minutes, ActivityType.WHEELCHAIR, metrics = ActivityMetrics(distanceMeters = 5200.0)),
            activity("2026-12-12T10:00", 90.minutes, ActivityType.CLIMBING),
            activity("2026-12-13T10:00", 60.minutes, ActivityType.SKATING, metrics = ActivityMetrics(distanceMeters = 14500.0)),
        )
        val summary = summarize(activities, range, BERLIN)
        capture("overview_more_types_de", content = overview(ready.copy(data = data.copy(summary = summary), summary = summary)))
    }

    @Test
    @Config(qualifiers = "+de-h2000dp")
    fun overview_exact_names_de() {
        val activities = listOf(
            activity("2026-12-07T18:00", 60.minutes, ActivityType.RACKET_SPORTS).copy(sport = Sport.TENNIS),
            activity("2026-12-09T18:00", 45.minutes, ActivityType.RACKET_SPORTS).copy(sport = Sport.TABLE_TENNIS),
            activity("2026-12-13T10:00", 30.minutes, ActivityType.RUNNING).copy(sport = Sport.TREADMILL),
        )
        val summary = summarize(activities, range, BERLIN)
        capture("overview_exact_names_de", content = overview(ready.copy(data = data.copy(summary = summary), summary = summary)))
    }

    @Test
    fun detail_strength() {
        val gym = week[0]
        capture("detail_strength") {
            DetailContent(DetailState.Ready(gym, BERLIN, 190, sampleHeartRate(gym), heartRateAllowed = true), onBack = {})
        }
    }

    @Test
    @Config(qualifiers = "+de")
    fun detail_cycling_de() {
        val ride = week[4]
        capture("detail_cycling_de") {
            DetailContent(DetailState.Ready(ride, BERLIN, 190, sampleHeartRate(ride), heartRateAllowed = true), onBack = {})
        }
    }

    @Test
    @Config(qualifiers = "+h2500dp")
    fun detail_developer() {
        val gym = week[0].copy(
            record = SourceRecord(70, listOf(1, 1, 44), at("2026-12-07T19:10"), 3, "Example Watch type=1", "gym-1", 2),
        )
        val state = DetailState.Ready(
            gym,
            BERLIN,
            190,
            sampleHeartRate(gym).map { it.copy(sourceApp = "com.example.watch") },
            heartRateAllowed = true,
            developerMode = true,
            duplicates = listOf(gym.copy(id = "phone", sourceApp = "com.example.phone")),
        )
        capture("detail_developer") { DetailContent(state, onBack = {}, included = false) }
    }

    @Test
    @Config(qualifiers = "+de-h600dp")
    fun debug_log_de() {
        val log = DebugLog()
        val calls = "activities(2026-12-06T23:00:00Z, 2026-12-13T23:00:00Z)"
        log.add(at("2026-12-16T09:00"), 184.milliseconds, "$calls: 6 records", "com.strava: 6")
        log.add(at("2026-12-16T09:01"), 12.milliseconds, "$calls: failed", "RATE_LIMITED", error = true)
        val entries = log.entries.value
        capture("debug_log_de") { DebugContent(entries, emptyList(), BERLIN, {}, {}, {}) }
    }

    @Test
    @Config(qualifiers = "+h700dp")
    fun debug_state() {
        val state = listOf(
            StateSection(R.string.debug_state_app, listOf("version" to "1.2.3", "timeZone" to "Europe/Berlin")),
            StateSection(R.string.debug_state_period, periodValues(data)),
        )
        compose.setContent {
            RapportTheme(darkTheme = false, dynamicColor = false) { Surface { DebugContent(emptyList(), state, BERLIN, {}, {}, {}) } }
        }
        compose.onNodeWithText("State").performClick()
        compose.onRoot().captureScreenshot("debug_state")
    }

    @Test
    @Config(qualifiers = "+de")
    fun settings_reminder_de() = capture("settings_reminder_de") {
        SettingsContent(
            Settings(reminder = WeeklyReminder(enabled = true, time = LocalTime(18, 30)), developerMode = true),
            version = "1.2.3",
            onChange = {},
            onOpenHealthConnect = {},
            onOpenPrivacy = {},
            canNotify = false,
        )
    }

    @Test
    fun settings() = capture("settings") {
        SettingsContent(Settings(maxHeartRate = 186, reportName = "Alex Example"), version = "1.2.3", onChange = {
        }, onOpenHealthConnect = {}, onOpenPrivacy = {})
    }

    @Test
    @Config(qualifiers = "+de-night", fontScale = 2f)
    fun settings_large_font_de() = capture("settings_large_font_de", dark = true) {
        SettingsContent(Settings(reportName = "Alex Example"), version = "1.2.3", onChange = {
        }, onOpenHealthConnect = {}, onOpenPrivacy = {})
    }

    private val exportActions = ExportActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

    @Test
    @Config(qualifiers = PHONE)
    fun export_options() = capture("export_options") {
        ExportContent(
            PeriodChoice.DEFAULT,
            range,
            LocalDate(2026, 12, 16),
            ExportOptions(DetailLevel.STANDARD),
            Settings(),
            ActivityFilter.NONE.toggle(ActivityType.CYCLING),
            ExportResult.None,
            exportActions,
            excludedCount = 2,
        )
    }

    @Test
    @Config(qualifiers = "de-$PHONE")
    fun export_csv_done_de() = capture("export_csv_done_de") {
        val csv = listOf(
            "Datum;Start;Ende;Art;Titel;Dauer (min)",
            "2026-12-07;18:05;19:07;Krafttraining;Upper body;62",
            "2026-12-08;07:10;07:44;Laufen;;34",
        ).joinToString("\n")
        ExportContent(
            PeriodChoice.DEFAULT,
            range,
            LocalDate(2026, 12, 16),
            ExportOptions(DetailLevel.STANDARD, format = ExportFormat.CSV),
            Settings(),
            ActivityFilter.NONE,
            ExportResult.Done(File("rapport.csv"), ExportFormat.CSV, range, 6, emptyList(), csv),
            exportActions,
        )
    }

    @Test
    @Config(qualifiers = PHONE)
    fun export_pdf_done() {
        // Real first page of the sample report, drawn as the preview would show it
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = FakeActivitySource(activities = week + samplePreviousWeek())
        val report = runBlocking {
            buildReport(
                loadPeriod(source, range, BERLIN),
                ReportOptions(DetailLevel.STANDARD, name = "Alex Example", comment = "", filter = ActivityFilter.NONE, maxHeartRate = 190),
                source,
                BERLIN,
                at("2026-12-16T09:00"),
                compareWith = weekBefore,
            )
        }
        val renderer = PdfReportRenderer(context.resources, Fmt(context.resources, context.resources.configuration.locales[0])) { it }
        val layout = renderer.layout(report)
        val count = layout.size
        val pages = layout.mapIndexed { i, page ->
            // 240 dp preview width at xxhdpi, as the app renders it
            val scale = 720f / PdfReportRenderer.PAGE_WIDTH
            createBitmap((PdfReportRenderer.PAGE_WIDTH * scale).toInt(), (PdfReportRenderer.PAGE_HEIGHT * scale).toInt()).also {
                val canvas = Canvas(it)
                canvas.scale(scale, scale)
                renderer.drawPage(canvas, report, page, i, count)
            }
        }
        capture("export_pdf_done") {
            ExportContent(
                PeriodChoice.DEFAULT,
                range,
                LocalDate(2026, 12, 16),
                ExportOptions(DetailLevel.STANDARD, format = ExportFormat.PDF),
                Settings(),
                ActivityFilter.NONE,
                ExportResult.Done(File("rapport.pdf"), ExportFormat.PDF, range, 6, pages, ""),
                exportActions,
            )
        }
    }

    private companion object {
        /** What a common phone leaves for a screen between the status bar and the navigation bar. */
        const val PHONE = "w411dp-h700dp-xxhdpi"
    }
}
