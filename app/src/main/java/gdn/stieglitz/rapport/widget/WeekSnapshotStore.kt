package gdn.stieglitz.rapport.widget

import android.content.Context
import androidx.core.content.edit
import gdn.stieglitz.rapport.domain.DateRange
import gdn.stieglitz.rapport.domain.WeekSnapshot
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/**
 * Keeps the widget's numbers in the app's private storage, as the widget is drawn while the app
 * is not running. The only health data the app stores; see docs/PRIVACY.md.
 */
internal class WeekSnapshotStore(context: Context) {
    private val prefs = context.getSharedPreferences("week_widget", Context.MODE_PRIVATE)

    fun save(snapshot: WeekSnapshot) = prefs.edit {
        clear()
        putLong(START, snapshot.week.start.toEpochDays())
        putInt(COUNT, snapshot.count)
        putLong(SECONDS, snapshot.duration.inWholeSeconds)
        snapshot.distanceMeters?.let { putString(DISTANCE, it.toString()) }
        snapshot.kcal?.let { putString(KCAL, it.toString()) }
        putString(DAYS, snapshot.minutesPerDay.joinToString(","))
        putLong(LOADED_AT, snapshot.loadedAt.toEpochMilliseconds())
    }

    fun load(): WeekSnapshot? {
        if (!prefs.contains(START)) return null
        val start = LocalDate.fromEpochDays(prefs.getLong(START, 0))
        return WeekSnapshot(
            week = DateRange(start, start.plus(DatePeriod(days = 6))),
            count = prefs.getInt(COUNT, 0),
            duration = prefs.getLong(SECONDS, 0).seconds,
            distanceMeters = prefs.getString(DISTANCE, null)?.toDoubleOrNull(),
            kcal = prefs.getString(KCAL, null)?.toDoubleOrNull(),
            minutesPerDay = prefs.getString(DAYS, null).orEmpty().split(",").mapNotNull { it.toLongOrNull() },
            loadedAt = Instant.fromEpochMilliseconds(prefs.getLong(LOADED_AT, 0)),
        )
    }

    fun clear() {
        if (prefs.contains(START)) prefs.edit { clear() }
    }

    private companion object {
        const val START = "start"
        const val COUNT = "count"
        const val SECONDS = "seconds"
        const val DISTANCE = "distance"
        const val KCAL = "kcal"
        const val DAYS = "days"
        const val LOADED_AT = "loaded_at"
    }
}
