package gdn.stieglitz.rapport.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gdn.stieglitz.rapport.R
import gdn.stieglitz.rapport.RapportApp
import gdn.stieglitz.rapport.domain.DetailLevel
import gdn.stieglitz.rapport.domain.HeartRateZones
import gdn.stieglitz.rapport.domain.ReportField
import gdn.stieglitz.rapport.domain.Settings
import gdn.stieglitz.rapport.domain.WeeklyReminder
import gdn.stieglitz.rapport.reminder.ReminderNotification
import gdn.stieglitz.rapport.ui.appVersion
import gdn.stieglitz.rapport.ui.components.HintCard
import gdn.stieglitz.rapport.ui.currentFmt
import gdn.stieglitz.rapport.ui.onboarding.PrivacyActivity
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.toJavaDayOfWeek

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = (context.applicationContext as RapportApp).container
    val settings by container.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var canNotify by remember { mutableStateOf(ReminderNotification.canShow(context)) }
    // The user may come back from the system settings
    LifecycleResumeEffect(Unit) {
        canNotify = ReminderNotification.canShow(context)
        onPauseOrDispose { }
    }
    val setReminder = { on: Boolean ->
        scope.launch { container.settingsStore.update { it.copy(reminder = it.reminder.copy(enabled = on)) } }
    }
    // Turned on even after a "no": the card then shows what is missing and leads to the settings
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        canNotify = ReminderNotification.canShow(context)
        setReminder(true)
    }
    SettingsContent(
        settings = settings,
        version = remember(context) { appVersion(context) },
        canNotify = canNotify,
        onReminder = { on ->
            if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ReminderNotification.permissionGranted(context)) {
                askPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                setReminder(on)
            }
        },
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
        onChange = { change -> scope.launch { container.settingsStore.update(change) } },
        onOpenHealthConnect = { context.startActivity(HealthConnectClient.getHealthConnectManageDataIntent(context)) },
        onOpenPrivacy = { context.startActivity(Intent(context, PrivacyActivity::class.java)) },
        modifier = modifier,
    )
}

/** Stateless content, so screenshot tests can render it. */
@Composable
fun SettingsContent(
    settings: Settings,
    version: String,
    onChange: ((Settings) -> Settings) -> Unit,
    onOpenHealthConnect: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    /** False: the system suppresses the reminder's notification. */
    canNotify: Boolean = true,
    onReminder: (Boolean) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
) {
    var open by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        val width = Modifier.widthIn(max = 720.dp).fillMaxWidth()
        Text(
            stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            modifier = width.semantics { heading() },
        )
        ReportGroup(settings, width, onOpen = { open = it }, onChange = onChange)
        Column(width, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReminderGroup(settings.reminder, onOpen = { open = it }, onToggle = onReminder)
            if (settings.reminder.enabled && !canNotify) {
                HintCard(
                    Icons.Outlined.NotificationsOff,
                    stringResource(R.string.reminder_blocked),
                    action = stringResource(R.string.reminder_allow),
                    onAction = onOpenNotificationSettings,
                )
            }
        }
        TrainingGroup(settings, width, onOpen = { open = it })
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingsGroup(
                stringResource(R.string.settings_section_appearance),
                width,
                listOf {
                    SwitchRow(
                        Icons.Outlined.Palette,
                        stringResource(R.string.settings_dynamic_color),
                        stringResource(R.string.settings_dynamic_color_hint),
                        settings.dynamicColor,
                    ) { on -> onChange { it.copy(dynamicColor = on) } }
                },
            )
        }
        SettingsGroup(
            stringResource(R.string.settings_section_data),
            width,
            listOf(
                { LinkRow(Icons.Outlined.FavoriteBorder, stringResource(R.string.settings_health_connect), onOpenHealthConnect) },
                { LinkRow(Icons.Outlined.PrivacyTip, stringResource(R.string.privacy_title), onOpenPrivacy) },
            ),
        )
        AboutGroup(version, settings.developerMode, width) { on -> onChange { it.copy(developerMode = on) } }
    }
    open?.let { dialog -> SettingsDialogs(dialog, settings, onClose = { open = null }, onChange = onChange) }
}

/** The setting being edited; its row only shows the current value. */
private enum class SettingsDialog { DETAIL_LEVEL, REPORT_FIELDS, REPORT_NAME, REMINDER_DAY, REMINDER_TIME, WEEK_START, MAX_HEART_RATE }

@Composable
private fun ReportGroup(
    settings: Settings,
    modifier: Modifier,
    onOpen: (SettingsDialog) -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
) {
    val none = stringResource(R.string.settings_none)
    val fields = ReportField.entries.filter { it in settings.reportFields }.map { stringResource(it.label) }
    val fieldsText = fields.joinToString(stringResource(R.string.list_separator)).ifEmpty { none }
    SettingsGroup(
        stringResource(R.string.settings_section_report),
        modifier,
        listOf(
            {
                ValueRow(
                    Icons.Outlined.Layers,
                    stringResource(R.string.settings_detail_level),
                    stringResource(settings.detailLevel.label),
                ) { onOpen(SettingsDialog.DETAIL_LEVEL) }
            },
            {
                ValueRow(Icons.Outlined.Checklist, stringResource(R.string.settings_report_fields), fieldsText) {
                    onOpen(SettingsDialog.REPORT_FIELDS)
                }
            },
            {
                ValueRow(Icons.Outlined.Badge, stringResource(R.string.settings_report_name), settings.reportName.ifBlank { none }) {
                    onOpen(SettingsDialog.REPORT_NAME)
                }
            },
            {
                SwitchRow(
                    Icons.AutoMirrored.Outlined.CompareArrows,
                    stringResource(R.string.settings_compare),
                    stringResource(R.string.settings_compare_hint),
                    settings.compareInReport,
                ) { on -> onChange { it.copy(compareInReport = on) } }
            },
            {
                SwitchRow(
                    Icons.Outlined.Event,
                    stringResource(R.string.settings_chart_dates),
                    stringResource(R.string.settings_chart_dates_hint),
                    settings.chartDatesInReport,
                ) { on -> onChange { it.copy(chartDatesInReport = on) } }
            },
        ),
    )
}

/** Day and time appear only while the reminder is on. */
@Composable
private fun ReminderGroup(reminder: WeeklyReminder, onOpen: (SettingsDialog) -> Unit, onToggle: (Boolean) -> Unit) {
    val fmt = currentFmt()
    val rows = buildList<@Composable () -> Unit> {
        add {
            SwitchRow(
                Icons.Outlined.NotificationsNone,
                stringResource(R.string.reminder_title),
                stringResource(R.string.reminder_hint),
                reminder.enabled,
                onToggle,
            )
        }
        if (reminder.enabled) {
            add {
                ValueRow(Icons.Outlined.Today, stringResource(R.string.reminder_day), reminder.day.fullName(fmt.locale)) {
                    onOpen(SettingsDialog.REMINDER_DAY)
                }
            }
            add {
                ValueRow(Icons.Outlined.Schedule, stringResource(R.string.reminder_time), fmt.time(reminder.time)) {
                    onOpen(SettingsDialog.REMINDER_TIME)
                }
            }
        }
    }
    SettingsGroup(stringResource(R.string.settings_section_reminder), rows = rows)
}

@Composable
private fun TrainingGroup(settings: Settings, modifier: Modifier, onOpen: (SettingsDialog) -> Unit) {
    val fmt = currentFmt()
    SettingsGroup(
        stringResource(R.string.settings_section_training),
        modifier,
        listOf(
            {
                ValueRow(
                    Icons.Outlined.CalendarMonth,
                    stringResource(R.string.settings_week_start),
                    settings.firstDayOfWeek?.fullName(fmt.locale) ?: stringResource(R.string.settings_week_start_system),
                ) { onOpen(SettingsDialog.WEEK_START) }
            },
            {
                ValueRow(
                    Icons.Outlined.MonitorHeart,
                    stringResource(R.string.settings_max_hr),
                    settings.maxHeartRate?.let { fmt.bpm(it.toLong()) }
                        ?: stringResource(R.string.settings_max_hr_default, fmt.bpm(HeartRateZones.DEFAULT_MAX_BPM.toLong())),
                ) { onOpen(SettingsDialog.MAX_HEART_RATE) }
            },
        ),
    )
}

/** Tapping the version [DEVELOPER_TAPS] times turns the developer mode on, like Android's build number. */
@Composable
private fun AboutGroup(version: String, developerMode: Boolean, modifier: Modifier, onDeveloperMode: (Boolean) -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    val rows = buildList<@Composable () -> Unit> {
        add {
            ValueRow(Icons.Outlined.Info, stringResource(R.string.settings_version), version) {
                if (!developerMode && ++taps >= DEVELOPER_TAPS) {
                    taps = 0
                    onDeveloperMode(true)
                }
            }
        }
        if (developerMode) {
            add {
                SwitchRow(
                    Icons.Outlined.BugReport,
                    stringResource(R.string.settings_developer_mode),
                    stringResource(R.string.settings_developer_mode_hint),
                    checked = true,
                    onDeveloperMode,
                )
            }
        }
    }
    SettingsGroup(stringResource(R.string.settings_section_about), modifier, rows)
}

private const val DEVELOPER_TAPS = 7

@Composable
private fun SettingsDialogs(dialog: SettingsDialog, settings: Settings, onClose: () -> Unit, onChange: ((Settings) -> Settings) -> Unit) {
    val locale = currentFmt().locale
    fun apply(change: (Settings) -> Settings) {
        onChange(change)
        onClose()
    }
    when (dialog) {
        SettingsDialog.DETAIL_LEVEL -> ChoiceDialog(
            stringResource(R.string.settings_detail_level),
            DetailLevel.entries.map { Choice(it, stringResource(it.label), stringResource(it.description)) },
            settings.detailLevel,
            onClose,
        ) { level -> apply { it.copy(detailLevel = level) } }

        SettingsDialog.REPORT_FIELDS -> ReportFieldsDialog(settings.reportFields, onClose) { field, on ->
            onChange { it.copy(reportFields = if (on) it.reportFields + field else it.reportFields - field) }
        }

        SettingsDialog.REPORT_NAME -> ReportNameDialog(settings.reportName, onClose) { name -> apply { it.copy(reportName = name) } }

        SettingsDialog.REMINDER_DAY -> ChoiceDialog(
            stringResource(R.string.reminder_day),
            DayOfWeek.entries.map { Choice(it, it.fullName(locale)) },
            settings.reminder.day,
            onClose,
        ) { day -> apply { it.copy(reminder = it.reminder.copy(day = day)) } }

        SettingsDialog.REMINDER_TIME -> TimeDialog(settings.reminder.time, onClose) { time ->
            apply { it.copy(reminder = it.reminder.copy(time = time)) }
        }

        SettingsDialog.WEEK_START -> ChoiceDialog(
            stringResource(R.string.settings_week_start),
            listOf(Choice<DayOfWeek?>(null, stringResource(R.string.settings_week_start_system))) +
                listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY, DayOfWeek.SATURDAY).map { Choice(it, it.fullName(locale)) },
            settings.firstDayOfWeek,
            onClose,
        ) { day -> apply { it.copy(firstDayOfWeek = day) } }

        SettingsDialog.MAX_HEART_RATE -> MaxHeartRateDialog(settings.maxHeartRate, onClose) { bpm -> apply { it.copy(maxHeartRate = bpm) } }
    }
}

private fun DayOfWeek.fullName(locale: Locale): String = toJavaDayOfWeek().getDisplayName(TextStyle.FULL_STANDALONE, locale)

@Composable
internal fun DetailLevelPicker(selected: DetailLevel, onSelect: (DetailLevel) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        DetailLevel.entries.forEachIndexed { i, level ->
            SegmentedButton(
                selected = level == selected,
                onClick = { onSelect(level) },
                shape = SegmentedButtonDefaults.itemShape(i, DetailLevel.entries.size),
            ) { Text(stringResource(level.label)) }
        }
    }
    Text(
        stringResource(selected.description),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@get:StringRes
internal val ReportField.label: Int
    get() = when (this) {
        ReportField.ACTIVE_TIME -> R.string.kpi_time
        ReportField.DISTANCE -> R.string.kpi_distance
        ReportField.CALORIES -> R.string.kpi_calories
    }

@get:StringRes
val DetailLevel.label: Int
    get() = when (this) {
        DetailLevel.COMPACT -> R.string.detail_level_compact
        DetailLevel.STANDARD -> R.string.detail_level_standard
        DetailLevel.DETAILED -> R.string.detail_level_detailed
    }

@get:StringRes
val DetailLevel.description: Int
    get() = when (this) {
        DetailLevel.COMPACT -> R.string.detail_level_compact_description
        DetailLevel.STANDARD -> R.string.detail_level_standard_description
        DetailLevel.DETAILED -> R.string.detail_level_detailed_description
    }
