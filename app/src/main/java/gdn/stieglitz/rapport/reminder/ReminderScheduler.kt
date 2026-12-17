package gdn.stieglitz.rapport.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.PeriodPreset
import gdn.stieglitz.rapport.domain.WeeklyReminder
import gdn.stieglitz.rapport.domain.plan
import kotlin.time.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * Keeps one inexact alarm set for the next weekly reminder. AlarmManager instead of WorkManager:
 * one moment a week needs no library, and WorkManager would add a network permission.
 *
 * [sync] can be called at any time and any number of times: the planned date is stored, so a
 * reminder is shown once, whoever notices first that it is due (alarm, reboot or app start).
 */
class ReminderScheduler(
    private val context: Context,
    private val clock: Clock,
    private val show: (DateRange) -> Unit = { ReminderNotification.show(context, it) },
) {
    private val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
    private val alarms = context.getSystemService(AlarmManager::class.java)

    @Synchronized
    fun sync(reminder: WeeklyReminder, firstDayOfWeek: DayOfWeek, zone: TimeZone) {
        // A date planned for another day or time no longer counts
        val config = "${reminder.day} ${reminder.time}"
        val due = prefs.getLong(DUE, 0L).takeIf { it > 0L && prefs.getString(CONFIG, null) == config }
        val plan = reminder.plan(due?.let { LocalDate.fromEpochDays(it) }, clock.now(), zone)
        val next = plan.next
        if (next == null) {
            alarms.cancel(alarmIntent())
            prefs.edit { clear() }
            return
        }
        // Stored before showing, and at once: a crash must not repeat the reminder
        prefs.edit(commit = true) {
            putLong(DUE, next.toEpochDays())
            putString(CONFIG, config)
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at(next, zone).toEpochMilliseconds(), alarmIntent())
        plan.remindFor?.let { show(PeriodPreset.LAST_WEEK.resolve(it, firstDayOfWeek)) }
    }

    private fun alarmIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_DUE),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val DUE = "due_date"
        const val CONFIG = "config"
    }
}
