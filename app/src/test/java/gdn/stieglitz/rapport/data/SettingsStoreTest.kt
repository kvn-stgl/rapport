package gdn.stieglitz.rapport.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.WeeklyReminder
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val testScope = TestScope(UnconfinedTestDispatcher())

    // Lazy: the temporary folder exists only once the rule has run
    private val dataStore by lazy {
        PreferenceDataStoreFactory.create(scope = testScope.backgroundScope) { File(tmp.root, "settings.preferences_pb") }
    }
    private val store by lazy { SettingsStore(dataStore) }

    @Test
    fun `defaults, round trip and reset`() = testScope.runTest {
        assertEquals(Settings(), store.settings.first())

        val reminder = WeeklyReminder(enabled = true, day = DayOfWeek.SUNDAY, time = LocalTime(18, 45))
        val changed = Settings(
            DayOfWeek.SUNDAY,
            182,
            DetailLevel.DETAILED,
            "Alex",
            dynamicColor = false,
            reminder = reminder,
            compareInReport = false,
            chartDatesInReport = true,
            reportFields = setOf(ReportField.DISTANCE),
            developerMode = true,
        )
        store.update { changed }
        assertEquals(changed, store.settings.first())

        store.update { it.copy(firstDayOfWeek = null, maxHeartRate = null) }
        assertEquals(changed.copy(firstDayOfWeek = null, maxHeartRate = null), store.settings.first())
    }

    @Test
    fun `invalid stored values fall back to defaults`() = testScope.runTest {
        dataStore.edit {
            it[intPreferencesKey("first_day_of_week")] = 9
            it[intPreferencesKey("max_heart_rate")] = 999
            it[stringPreferencesKey("detail_level")] = "GONE"
            it[stringSetPreferencesKey("hidden_report_fields")] = setOf("GONE")
            it[intPreferencesKey("reminder_day")] = 0
            it[intPreferencesKey("reminder_minute")] = 1440
        }
        assertEquals(Settings(), store.settings.first())
    }

    @Test
    fun `an unreadable file yields defaults instead of failing`() = testScope.runTest {
        val failing = object : DataStore<Preferences> {
            override val data = flow<Preferences> { throw IOException("disk") }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences) = throw IOException("disk")
        }
        assertEquals(Settings(), SettingsStore(failing).settings.first())
        assertNull(SettingsStore(failing).readOrNull())
        assertEquals(false, SettingsStore(failing).tryUpdate { it.copy(compareInReport = false) })
    }
}
