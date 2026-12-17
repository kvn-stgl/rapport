package gdn.stieglitz.rapport.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.ActivitySource
import gdn.stieglitz.rapport.domain.SourceAvailability
import gdn.stieglitz.rapport.domain.SourceException
import gdn.stieglitz.rapport.domain.WeekSnapshot
import gdn.stieglitz.rapport.domain.loadWeekSnapshot
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.MainActivity
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn

/**
 * The home screen widget "This week".
 *
 * It never reads Health Connect itself, as that would need access in the background. Instead the
 * app saves a [WeekSnapshot] whenever it is open, and the widget says how old that is. Plain
 * RemoteViews instead of Glance, which brings WorkManager and with it a network permission.
 */
class WeekWidget(private val context: Context, private val clock: Clock, private val zone: () -> TimeZone) {
    private val store by lazy { WeekSnapshotStore(context) }
    private val component = ComponentName(context, WeekWidgetProvider::class.java)

    // Null on devices without support for widgets
    private val manager: AppWidgetManager? get() = AppWidgetManager.getInstance(context)

    private fun ids(): IntArray = manager?.getAppWidgetIds(component) ?: IntArray(0)

    /** Reads the running week and shows it. Only while the app is visible; does nothing without a widget. */
    suspend fun refresh(source: ActivitySource, firstDayOfWeek: DayOfWeek) {
        if (ids().isEmpty()) return store.clear()
        val snapshot = try {
            // Null without access: then the numbers must not stay on the home screen
            if (source.availability() == SourceAvailability.AVAILABLE && source.access().canReadActivities) {
                loadWeekSnapshot(source, clock.now(), firstDayOfWeek, zone())
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if ((e as? SourceException)?.reason != SourceException.Reason.PERMISSION) {
                // The old numbers stay, with the time they are from
                Log.w("WeekWidget", "Refreshing the widget failed", e)
                return
            }
            null
        }
        // The widget may have been removed during the read, and its numbers with it
        if (snapshot == null || ids().isEmpty()) store.clear() else store.save(snapshot)
        draw()
    }

    /** Draws every widget from the saved numbers. */
    fun draw() {
        val ids = ids()
        if (ids.isEmpty()) return
        val today = clock.todayIn(zone())
        val snapshot = store.load()?.takeIf { today in it.week }
        ids.forEach { id -> manager?.updateAppWidget(id, views(id, snapshot)) }
        if (snapshot != null) drawAgainAfter(snapshot)
    }

    /** The last widget was removed: so are its numbers. */
    fun forget() {
        store.clear()
        context.getSystemService(AlarmManager::class.java).cancel(weekOver())
    }

    /**
     * Numbers of a past week must not stay under "This week". Waits until the device is awake
     * anyway. With a window, as older Android versions may otherwise delay an alarm that is days
     * ahead by days.
     */
    private fun drawAgainAfter(snapshot: WeekSnapshot) {
        val end = snapshot.week.toInstants(zone()).second.toEpochMilliseconds()
        context.getSystemService(AlarmManager::class.java).setWindow(AlarmManager.RTC, end, WINDOW_MILLIS, weekOver())
    }

    private fun weekOver(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WeekWidgetProvider::class.java).setAction(WeekWidgetProvider.ACTION_WEEK_OVER),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun views(id: Int, snapshot: WeekSnapshot?): RemoteViews {
        // Large system fonts need more height for the same lines
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val tallFrom = TALL_FROM_DP * fontScale
        val wideTallFrom = WIDE_TALL_FROM_DP * fontScale
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The launcher picks the largest that fits, also while the widget is resized
            return RemoteViews(
                mapOf(
                    SizeF(MIN_SIZE_DP, MIN_SIZE_DP) to views(snapshot, wide = false, tall = false),
                    SizeF(MIN_SIZE_DP, tallFrom) to views(snapshot, wide = false, tall = true),
                    SizeF(WIDE_FROM_DP, MIN_SIZE_DP) to views(snapshot, wide = true, tall = false),
                    SizeF(WIDE_FROM_DP, wideTallFrom) to views(snapshot, wide = true, tall = true),
                ),
            )
        }
        val options = manager?.getAppWidgetOptions(id) ?: Bundle.EMPTY
        fun sized(widthKey: String, heightKey: String): RemoteViews {
            val wide = options.getInt(widthKey) >= WIDE_FROM_DP
            return views(snapshot, wide, tall = options.getInt(heightKey) >= if (wide) wideTallFrom else tallFrom)
        }
        return RemoteViews(
            sized(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT), // landscape
            sized(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT), // portrait
        )
    }

    /**
     * @param wide adds the bars per day.
     * @param tall adds the number of activities and, if [wide] too, distance and calories. The
     * time the numbers are from is always there.
     */
    internal fun views(snapshot: WeekSnapshot?, wide: Boolean, tall: Boolean): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_week).apply {
            setOnClickPendingIntent(android.R.id.background, openApp())
            val numbers = if (snapshot == null) View.GONE else View.VISIBLE
            setViewVisibility(R.id.widget_message, if (snapshot == null) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_time, numbers)
            setViewVisibility(R.id.widget_count, if (tall) numbers else View.GONE)
            setViewVisibility(R.id.widget_as_of, numbers)
            setViewVisibility(R.id.widget_details, if (wide && tall) numbers else View.GONE)
            setViewVisibility(R.id.widget_bars, if (wide) numbers else View.GONE)
            if (snapshot == null) return@apply

            val res = context.resources
            val fmt = Fmt(res, res.configuration.locales[0])
            setTextViewText(R.id.widget_time, fmt.duration(snapshot.duration))
            setTextViewText(R.id.widget_count, res.getQuantityString(R.plurals.activity_count, snapshot.count, snapshot.count))
            val zone = zone()
            val day = fmt.day(snapshot.loadedAt.toLocalDateTime(zone).date)
            setTextViewText(R.id.widget_as_of, res.getString(R.string.widget_as_of, day, fmt.time(snapshot.loadedAt, zone)))
            if (!wide) return@apply
            val details = listOfNotNull(snapshot.distanceMeters?.let(fmt::distance), snapshot.kcal?.let(fmt::kcal))
            setTextViewText(R.id.widget_details, details.joinToString(res.getString(R.string.list_separator)))
            if (details.isEmpty()) setViewVisibility(R.id.widget_details, View.GONE)
            setImageViewBitmap(R.id.widget_bars, weekBars(snapshot, fmt.locale))
        }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        // Not 0, the reminder's: both intents differ only in their extras, which do not count
        REQUEST_OPEN,
        Intent(context, MainActivity::class.java)
            // Like the launcher's intent, so the app icon later returns to the same task
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .putExtra(EXTRA_THIS_WEEK, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val REQUEST_OPEN = 1
        private const val EXTRA_THIS_WEEK = "this_week"

        /** The smallest window Android 12 and later accept. */
        private const val WINDOW_MILLIS = 10 * 60 * 1000L

        // Sizes of the widget; the minimum is the one in week_widget.xml
        private const val MIN_SIZE_DP = 110f
        private const val WIDE_FROM_DP = 250f
        private const val TALL_FROM_DP = 130f
        private const val WIDE_TALL_FROM_DP = 145f

        /** Whether [intent] comes from a tap on the widget, and not again from the recent apps. */
        fun isTap(intent: Intent): Boolean =
            intent.getBooleanExtra(EXTRA_THIS_WEEK, false) && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
    }
}
