package gdn.stieglitz.rapport.reminder

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.ui.Fmt
import gdn.stieglitz.rapport.ui.MainActivity
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * The weekly notification. It names only the dates, never health data: nothing is read from
 * Health Connect in the background, the report is created after the tap.
 */
object ReminderNotification {
    private const val CHANNEL = "weekly_reminder"
    private const val ID = 1
    private const val EXTRA_WEEK_START = "week_start"

    fun show(context: Context, week: DateRange) {
        val manager = NotificationManagerCompat.from(context)
        // Also updates the name after a change of language
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.reminder_title))
                .build(),
        )
        // Written out because lint does not follow a call to permissionGranted
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                // Like the launcher's intent: if this starts the app, its icon must later come
                // back to the same task instead of opening a second copy
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .putExtra(EXTRA_WEEK_START, week.start.toEpochDays())
                // Reuse a running app, closing the full screen viewer on top of it
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val fmt = Fmt(context.resources, context.resources.configuration.locales[0])
        val text = context.getString(R.string.reminder_notification_text, fmt.range(week))
        manager.notify(
            ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.launcher_background))
                .setContentTitle(context.getString(R.string.reminder_notification_title))
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build(),
        )
    }

    /** The week whose report the tapped notification asks for; null for any other intent. */
    fun requestedWeek(intent: Intent): DateRange? {
        // Reopened from the recent apps: the tap was handled long ago
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
        val start = intent.getLongExtra(EXTRA_WEEK_START, Long.MIN_VALUE)
        // MainActivity is exported, so the value may come from anywhere
        if (start !in 0L..MAX_EPOCH_DAY) return null
        val first = LocalDate.fromEpochDays(start)
        return DateRange(first, first.plus(DatePeriod(days = 6)))
    }

    /** False when the user turned off the app's notifications or this kind of them. */
    fun canShow(context: Context): Boolean {
        val manager = NotificationManagerCompat.from(context)
        val channel = manager.getNotificationChannelCompat(CHANNEL)
        return manager.areNotificationsEnabled() && channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** Android 13 and later ask the user; before, the permission does not exist. */
    fun permissionGranted(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Far in the future (year 2243), but safe to calculate with. */
    private const val MAX_EPOCH_DAY = 100_000L
}
