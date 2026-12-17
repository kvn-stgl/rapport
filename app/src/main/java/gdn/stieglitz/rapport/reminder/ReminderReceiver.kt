package gdn.stieglitz.rapport.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import gdn.stieglitz.rapport.RapportApp

/**
 * Runs when the reminder is due, and whenever the system dropped the alarm or its moment moved:
 * after a reboot, an app update, or a change of the clock or time zone.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val pending = goAsync()
        (context.applicationContext as RapportApp).container.syncReminder(onDone = pending::finish)
    }

    companion object {
        const val ACTION_DUE = "gdn.stieglitz.rapport.REMINDER_DUE"
        private val ACTIONS = setOf(
            ACTION_DUE,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}
