package gdn.stieglitz.rapport.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.WeeklyReminder
import gdn.stieglitz.rapport.testing.BERLIN
import gdn.stieglitz.rapport.testing.at
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// A plain Application: RapportApp plans its own, turned off reminder in the background
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ReminderTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private var now = at("2026-12-10T12:00")
    private val clock = object : Clock {
        override fun now(): Instant = now
    }
    private val shown = mutableListOf<DateRange>()
    private val reminder = WeeklyReminder(enabled = true)
    private val lastWeek = DateRange(LocalDate(2026, 12, 7), LocalDate(2026, 12, 13))

    private fun scheduler() = ReminderScheduler(app, clock, shown::add)

    private fun sync(reminder: WeeklyReminder = this.reminder) = scheduler().sync(reminder, DayOfWeek.MONDAY, BERLIN)

    private fun alarmAt() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
        .filter { shadowOf(it.operation).savedIntent.action == ReminderReceiver.ACTION_DUE }
        .map { Instant.fromEpochMilliseconds(it.triggerAtMs) }

    @Test
    fun `reminds once when due and plans the next week`() {
        sync()
        assertEquals(listOf(at("2026-12-14T09:00")), alarmAt())
        now = at("2026-12-14T09:03")
        // The alarm and the app start may both notice it, even in a new process
        sync()
        sync()
        assertEquals(listOf(lastWeek), shown)
        assertEquals(listOf(at("2026-12-21T09:00")), alarmAt())
    }

    @Test
    fun `a new time replaces the planned one without a reminder`() {
        sync()
        now = at("2026-12-14T09:03")
        sync(reminder.copy(time = LocalTime(18, 30)))
        assertEquals(emptyList<DateRange>(), shown)
        assertEquals(listOf(at("2026-12-14T18:30")), alarmAt())
    }

    @Test
    fun `turning it off cancels the alarm for good`() {
        sync()
        sync(reminder.copy(enabled = false))
        assertEquals(emptyList<Instant>(), alarmAt())
        now = at("2026-12-14T09:03")
        sync()
        assertEquals(emptyList<DateRange>(), shown)
    }

    @Test
    fun `the notification asks for its week`() {
        val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
        ReminderNotification.show(app, lastWeek)
        assertEquals("no permission, no notification", 0, notifications.size())

        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ReminderNotification.show(app, lastWeek)
        val intent = shadowOf(notifications.allNotifications.single().contentIntent).savedIntent
        assertEquals(lastWeek, ReminderNotification.requestedWeek(intent))

        intent.addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        assertNull(ReminderNotification.requestedWeek(intent))
        assertNull(ReminderNotification.requestedWeek(Intent(Intent.ACTION_MAIN)))
    }
}
