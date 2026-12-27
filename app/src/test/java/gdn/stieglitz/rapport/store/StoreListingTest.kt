package gdn.stieglitz.rapport.store

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.data.ExportFormat
import gdn.stieglitz.rapport.domain.ActivityFilter
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.PeriodChoice
import gdn.stieglitz.rapport.domain.PeriodData
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.SourceAccess
import gdn.stieglitz.rapport.domain.loadPeriod
import gdn.stieglitz.rapport.domain.summarize
import gdn.stieglitz.rapport.report.ReportOptions
import gdn.stieglitz.rapport.report.buildReport
import gdn.stieglitz.rapport.report.pdf.PdfReportRenderer
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleHeartRate
import gdn.stieglitz.rapport.testing.samplePreviousWeek
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.art.ConnectIllustration
import gdn.stieglitz.rapport.ui.detail.DetailContent
import gdn.stieglitz.rapport.ui.detail.DetailState
import gdn.stieglitz.rapport.ui.export.ExportActions
import gdn.stieglitz.rapport.ui.export.ExportContent
import gdn.stieglitz.rapport.ui.export.ExportOptions
import gdn.stieglitz.rapport.ui.export.ExportResult
import gdn.stieglitz.rapport.ui.onboarding.ConnectScreen
import gdn.stieglitz.rapport.ui.overview.OverviewActions
import gdn.stieglitz.rapport.ui.overview.OverviewContent
import gdn.stieglitz.rapport.ui.overview.OverviewState
import gdn.stieglitz.rapport.ui.theme.RapportTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The graphics of the Google Play listing, rendered from the real screens with sample data.
 * `./gradlew recordRoborazziDebug` writes them to `src/main/play/`, where Gradle Play Publisher
 * picks them up; the verify run in CI fails when a screen changed and they are out of date.
 *
 * Sizes follow Play's rules: icon 512 x 512, feature graphic 1024 x 500, phone screenshots
 * 1080 x 1920 (9:16). Qualifiers set the window to exactly that many pixels.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class StoreListingTest {
    @get:Rule
    val compose = createComposeRule()

    private val week = sampleWeek()
    private val range = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))
    private val today = LocalDate(2026, 12, 16)
    private val access = SourceAccess(canReadActivities = true, missingOptional = emptySet(), historyLimited = false)
    private val data = PeriodData(summarize(week, range, BERLIN), access, stepsWithoutWalks = false)
    private val weekBefore = DateRange(LocalDate(2026, 11, 30), LocalDate(2026, 12, 6))
    private val ready = OverviewState.Ready(
        PeriodChoice.DEFAULT,
        range,
        today,
        BERLIN,
        data,
        previous = summarize(samplePreviousWeek(), weekBefore, BERLIN),
    )
    private val noActions = OverviewActions({}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
    private val exportActions = ExportActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

    // ---- Icon and feature graphic --------------------------------------------------------

    @Test
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    fun icon() {
        compose.setContent {
            // The launcher icon on a full square; Play rounds the corners itself
            Box(Modifier.fillMaxSize().background(INDIGO)) {
                Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.3f))
            }
        }
        LOCALES.forEach { capture("listings/$it/graphics/icon/icon.png") }
    }

    @Test
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    fun feature_graphic_de() = featureGraphic("de-DE", "Deine Trainings als Bericht", "Aus Health Connect, als PDF oder CSV.")

    @Test
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    fun feature_graphic_en() = featureGraphic("en-US", "Your workouts as a report", "From Health Connect, as PDF or CSV.")

    private fun featureGraphic(locale: String, headline: String, tagline: String) {
        compose.setContent {
            RapportTheme(darkTheme = false, dynamicColor = false) {
                Box(Modifier.fillMaxSize().background(backdrop)) {
                    Glow()
                    Row(Modifier.fillMaxSize().padding(start = 64.dp, end = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.14f))) {
                                    Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().scale(1.4f))
                                }
                                Text("Rapport", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(headline, color = Color.White, fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.SemiBold)
                            Text(tagline, color = Color.White.copy(alpha = 0.8f), fontSize = 22.sp, lineHeight = 28.sp)
                        }
                        ConnectIllustration(Modifier.width(430.dp))
                    }
                }
            }
        }
        capture("listings/$locale/graphics/feature-graphic/feature.png")
    }

    // ---- Phone screenshots ---------------------------------------------------------------

    @Test
    @Config(qualifiers = "+de")
    fun screenshots_de() = screenshots("de-DE", CAPTIONS_DE)

    @Test
    fun screenshots_en() = screenshots("en-US", CAPTIONS_EN)

    private fun screenshots(locale: String, captions: List<String>) {
        val page = firstPage()
        val screens: List<@Composable () -> Unit> = listOf(
            { OverviewContent(ready, showSettingsLink = false, onConnect = {}, onOpenSettings = {}, onRetry = {}, actions = noActions) },
            {
                val ride = week[4]
                DetailContent(DetailState.Ready(ride, BERLIN, 190, sampleHeartRate(ride), heartRateAllowed = true), onBack = {})
            },
            {
                ExportContent(
                    PeriodChoice.DEFAULT,
                    range,
                    today,
                    ExportOptions(DetailLevel.STANDARD, format = ExportFormat.PDF),
                    Settings(),
                    ActivityFilter.NONE,
                    ExportResult.Done(File("rapport.pdf"), ExportFormat.PDF, range, week.size, listOf(page), ""),
                    exportActions,
                )
            },
            { PdfPage(page) },
            { ConnectScreen(onConnect = {}, onOpenSettings = {}, showSettingsLink = false) },
        )
        // One setContent per test is allowed; the screens take turns in it
        var current by mutableIntStateOf(0)
        compose.setContent { key(current) { Framed(captions[current]) { screens[current]() } } }
        screens.indices.forEach { i ->
            current = i
            compose.waitForIdle()
            capture("listings/$locale/graphics/phone-screenshots/${i + 1}.png")
        }
    }

    /** First page of the sample report at the resolution of a phone screen. */
    private fun firstPage(): Bitmap {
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
        val pages = renderer.layout(report)
        val scale = 2f
        return createBitmap((PdfReportRenderer.PAGE_WIDTH * scale).toInt(), (PdfReportRenderer.PAGE_HEIGHT * scale).toInt()).also {
            val canvas = Canvas(it)
            canvas.scale(scale, scale)
            renderer.drawPage(canvas, report, pages.first(), 0, pages.size)
        }
    }

    // ---- Layout --------------------------------------------------------------------------

    /** A caption above a phone showing [screen] at a real phone size (360 x 640 dp). */
    @Composable
    private fun Framed(caption: String, screen: @Composable () -> Unit) {
        RapportTheme(darkTheme = false, dynamicColor = false) {
            Box(Modifier.fillMaxSize().background(backdrop)) {
                Glow()
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 28.dp), contentAlignment = Alignment.Center) {
                        Text(
                            caption,
                            color = Color.White,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                    }
                    val shape = RoundedCornerShape(28.dp)
                    Box(
                        Modifier
                            .size(PHONE_WIDTH, PHONE_HEIGHT)
                            .shadow(24.dp, shape)
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(6.dp, Color(0xFF1B1840), shape),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        // The screen at full phone size, scaled into the frame
                        Box(
                            Modifier
                                .wrapContentSize(Alignment.TopCenter, unbounded = true)
                                .requiredSize(SCREEN_WIDTH, SCREEN_HEIGHT)
                                .graphicsLayer {
                                    scaleX = SCALE
                                    scaleY = SCALE
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                                    translationY = 18.dp.toPx()
                                },
                        ) { Surface { screen() } }
                    }
                }
            }
        }
    }

    @Composable
    private fun PdfPage(page: Bitmap) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.TopCenter) {
            Image(
                page.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).padding(12.dp).shadow(4.dp),
            )
        }
    }

    @Composable
    private fun BoxScope.Glow() {
        Box(
            Modifier.matchParentSize().background(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), Offset(900f, 120f), 700f),
            ),
        )
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(path: String) {
        compose.onRoot().captureRoboImage(
            filePath = "src/main/play/$path",
            roborazziOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f)),
        )
    }

    private companion object {
        val INDIGO = Color(0xFF3A2F8F)
        val backdrop = Brush.linearGradient(listOf(Color(0xFF2B2373), Color(0xFF5B54D6)), Offset.Zero, Offset(1200f, 2000f))
        val LOCALES = listOf("de-DE", "en-US")

        val SCREEN_WIDTH = 360.dp
        val SCREEN_HEIGHT = 640.dp
        const val SCALE = 0.74f
        val PHONE_WIDTH = SCREEN_WIDTH * SCALE + 12.dp
        val PHONE_HEIGHT = 640.dp - 150.dp + 40.dp

        val CAPTIONS_DE = listOf(
            "Alle Trainings auf einen Blick",
            "Puls, Zonen und Übungen je Training",
            "Dein Bericht als PDF oder CSV",
            "Übersichtlich für Trainer und Therapie",
            "Nur lesen. Kein Internet. Keine Werbung.",
        )
        val CAPTIONS_EN = listOf(
            "All your workouts at a glance",
            "Heart rate, zones and exercises",
            "Your report as PDF or CSV",
            "Clear for coaches and therapists",
            "Read only. No internet. No ads.",
        )
    }
}
