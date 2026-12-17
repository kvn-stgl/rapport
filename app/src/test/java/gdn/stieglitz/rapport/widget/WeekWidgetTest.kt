package gdn.stieglitz.rapport.widget

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.WeekSnapshot
import gdn.stieglitz.rapport.domain.loadWeekSnapshot
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.FakeActivitySource
import gdn.stieglitz.rapport.testing.at
import gdn.stieglitz.rapport.testing.sampleWeek
import gdn.stieglitz.rapport.ui.captureScreenshot
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xxhdpi")
class WeekWidgetTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    // Sunday evening of the sample week
    private val now = at("2026-12-13T20:15")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
    private val source = FakeActivitySource(activities = sampleWeek())
    private val widget = WeekWidget(app, clock) { BERLIN }
    private val store = WeekSnapshotStore(app)

    private fun place(): Int =
        shadowOf(AppWidgetManager.getInstance(app)).createWidget(WeekWidgetProvider::class.java, R.layout.widget_week_initial)

    private fun refresh() = runBlocking { widget.refresh(source, DayOfWeek.MONDAY) }

    private fun snapshot(): WeekSnapshot = runBlocking { loadWeekSnapshot(source, now, DayOfWeek.MONDAY, BERLIN) }

    @Test
    fun `nothing is read or stored without a widget`() {
        refresh()
        assertTrue(source.activityQueries.isEmpty())
        assertNull(store.load())
    }

    @Test
    fun `the numbers of the week are stored until the widget is removed`() {
        place()
        refresh()
        val stored = store.load()
        assertEquals(snapshot(), stored)
        assertEquals(6, stored?.count)
        assertEquals(listOf(62L, 34L, 48L, 75L, 0L, 95L, 55L), stored?.minutesPerDay)

        widget.forget()
        assertNull(store.load())
    }

    @Test
    fun `it is drawn again when the week is over`() {
        place()
        refresh()
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .filter { shadowOf(it.operation).savedIntent.action == WeekWidgetProvider.ACTION_WEEK_OVER }
        assertEquals(listOf(at("2026-12-14T00:00").toEpochMilliseconds()), alarms.map { it.triggerAtMs })
    }

    @Test
    fun `a failed read keeps the numbers, revoked access removes them`() {
        place()
        refresh()
        source.failWith = SourceException.Reason.RATE_LIMITED
        refresh()
        assertNotNull(store.load())

        source.failWith = SourceException.Reason.PERMISSION
        refresh()
        assertNull(store.load())

        source.failWith = null
        refresh()
        assertNotNull(store.load())
        source.access = source.access.copy(canReadActivities = false)
        refresh()
        assertNull(store.load())
    }

    @Test
    fun `without Health Connect the numbers are removed`() {
        place()
        refresh()
        source.availability = SourceAvailability.NEEDS_INSTALL_OR_UPDATE
        refresh()
        assertNull(store.load())
    }

    @Test
    fun `numbers left behind by a removed widget are cleaned up`() {
        store.save(snapshot())
        refresh()
        assertNull(store.load())
    }

    @Test
    fun `at the smallest size everything shown fits, with the time it is from`() {
        for (wide in listOf(false, true)) {
            val view = inflate(widget.views(snapshot(), wide, tall = false), if (wide) 250 else 110, 110)
            assertEquals(View.VISIBLE, view.findViewById<View>(R.id.widget_as_of).visibility)
            assertFits(view)
            if (!wide) capture("widget_week_smallest", view)
        }
    }

    @Test
    fun `the taller layouts fit from the height they are used at`() {
        for ((wide, height) in listOf(false to 130, true to 145)) {
            val view = inflate(widget.views(snapshot(), wide, tall = true), if (wide) 250 else 110, height)
            assertFits(view)
        }
    }

    /** Measures the texts again without a limit, as they are cut off at the limit otherwise. */
    private fun assertFits(view: View) {
        val column = view.findViewById<View>(R.id.widget_as_of).parent as View
        val root = column.parent as View
        val available = root.height - root.paddingTop - root.paddingBottom
        column.measure(
            View.MeasureSpec.makeMeasureSpec(column.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        assertTrue("${column.measuredHeight} px do not fit in $available px", column.measuredHeight <= available)
    }

    @Test
    fun `a tap is told apart from a start by the launcher or the recent apps`() {
        val view = inflate(widget.views(snapshot(), wide = true, tall = true), 320, 160)
        view.findViewById<View>(android.R.id.background).performClick()
        val intent = shadowOf(app).nextStartedActivity
        assertTrue(WeekWidget.isTap(intent))
        assertFalse(WeekWidget.isTap(Intent(intent).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
        assertFalse(WeekWidget.isTap(Intent(Intent.ACTION_MAIN)))
    }

    @Test
    fun `without numbers it asks to open the app`() {
        val view = inflate(widget.views(null, wide = true, tall = true), 320, 160)
        assertEquals(app.getString(R.string.widget_open_app), view.findViewById<TextView>(R.id.widget_message).text)
        assertEquals(View.GONE, view.findViewById<View>(R.id.widget_bars).visibility)
        capture("widget_week_empty", view)
    }

    @Test
    fun wide() = capture("widget_week_wide", inflate(widget.views(snapshot(), wide = true, tall = true), 320, 160))

    @Test
    @Config(qualifiers = "+de-night")
    fun compact_night_de() = capture("widget_week_compact_night_de", inflate(widget.views(snapshot(), wide = false, tall = true), 150, 140))

    /** The widget as the launcher shows it, at a size in dp. */
    private fun inflate(views: android.widget.RemoteViews, width: Int, height: Int): View {
        val parent = FrameLayout(app)
        val density = app.resources.displayMetrics.density
        parent.addView(views.apply(app, parent))
        val w = (width * density).toInt()
        val h = (height * density).toInt()
        parent.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        parent.layout(0, 0, w, h)
        return parent
    }

    private fun capture(name: String, view: View) {
        val bitmap = createBitmap(view.width, view.height)
        view.draw(Canvas(bitmap))
        bitmap.captureScreenshot(name)
    }
}
