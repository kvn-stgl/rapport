package gdn.stieglitz.rapport.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.WeeklyReminder
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

// A corrupt file is replaced with defaults instead of failing every read
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Persists [Settings] in a Preferences DataStore. Keys and stored values are part of the
 * on-disk format: never rename them. Unknown or invalid values fall back to the defaults.
 */
class SettingsStore(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.settingsDataStore)

    /** Never fails: an unreadable file yields the defaults, so the app always starts. */
    val settings: Flow<Settings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it.toSettings() }

    /** The stored settings, or null when the file cannot be read right now. */
    suspend fun readOrNull(): Settings? = try {
        dataStore.data.first().toSettings()
    } catch (_: IOException) {
        null
    }

    suspend fun update(transform: (Settings) -> Settings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.toSettings())
            next.firstDayOfWeek?.let { prefs[FIRST_DAY] = it.isoDayNumber } ?: prefs.remove(FIRST_DAY)
            next.maxHeartRate?.let { prefs[MAX_HR] = it } ?: prefs.remove(MAX_HR)
            prefs[DETAIL_LEVEL] = next.detailLevel.name
            prefs[REPORT_NAME] = next.reportName
            prefs[DYNAMIC_COLOR] = next.dynamicColor
            prefs[COMPARE_IN_REPORT] = next.compareInReport
            prefs[CHART_DATES_IN_REPORT] = next.chartDatesInReport
            prefs[HIDDEN_REPORT_FIELDS] = (ReportField.ALL - next.reportFields).map { it.name }.toSet()
            prefs[DEVELOPER_MODE] = next.developerMode
            prefs[REMINDER_ON] = next.reminder.enabled
            prefs[REMINDER_DAY] = next.reminder.day.isoDayNumber
            prefs[REMINDER_MINUTE] = next.reminder.time.toSecondOfDay() / 60
        }
    }

    /** Like [update], but returns false when the file cannot be written, for example because the storage is full. */
    suspend fun tryUpdate(transform: (Settings) -> Settings): Boolean = try {
        update(transform)
        true
    } catch (e: IOException) {
        Log.w("Settings", "Saving failed", e)
        false
    }

    private fun Preferences.toSettings() = Settings(
        firstDayOfWeek = this[FIRST_DAY]?.takeIf { it in 1..7 }?.let { DayOfWeek(it) },
        maxHeartRate = this[MAX_HR]?.takeIf { it in Settings.MAX_HEART_RATE_RANGE },
        detailLevel = this[DETAIL_LEVEL]?.let { name -> DetailLevel.entries.firstOrNull { it.name == name } } ?: DetailLevel.STANDARD,
        reportName = this[REPORT_NAME].orEmpty().take(Settings.REPORT_NAME_MAX_LENGTH),
        dynamicColor = this[DYNAMIC_COLOR] ?: true,
        reminder = toReminder(),
        compareInReport = this[COMPARE_IN_REPORT] ?: true,
        chartDatesInReport = this[CHART_DATES_IN_REPORT] ?: false,
        reportFields = this[HIDDEN_REPORT_FIELDS].orEmpty().let { hidden -> ReportField.entries.filter { it.name !in hidden }.toSet() },
        developerMode = this[DEVELOPER_MODE] ?: false,
    )

    private fun Preferences.toReminder(): WeeklyReminder {
        val default = WeeklyReminder()
        return WeeklyReminder(
            enabled = this[REMINDER_ON] ?: default.enabled,
            day = this[REMINDER_DAY]?.takeIf { it in 1..7 }?.let { DayOfWeek(it) } ?: default.day,
            time = this[REMINDER_MINUTE]?.takeIf { it in 0 until 24 * 60 }?.let { LocalTime(it / 60, it % 60) } ?: default.time,
        )
    }

    private companion object {
        val FIRST_DAY = intPreferencesKey("first_day_of_week")
        val MAX_HR = intPreferencesKey("max_heart_rate")
        val DETAIL_LEVEL = stringPreferencesKey("detail_level")
        val REPORT_NAME = stringPreferencesKey("report_name")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val COMPARE_IN_REPORT = booleanPreferencesKey("compare_in_report")
        val CHART_DATES_IN_REPORT = booleanPreferencesKey("chart_dates_in_report")

        /** The hidden ones, so a field added later is shown. */
        val HIDDEN_REPORT_FIELDS = stringSetPreferencesKey("hidden_report_fields")
        val DEVELOPER_MODE = booleanPreferencesKey("developer_mode")
        val REMINDER_ON = booleanPreferencesKey("reminder_on")
        val REMINDER_DAY = intPreferencesKey("reminder_day")

        /** Minutes since midnight. */
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }
}
