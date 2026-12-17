package gdn.stieglitz.rapport.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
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
import gdn.stieglitz.rapport.reminder.ReminderNotification
import gdn.stieglitz.rapport.ui.components.SectionCard
import gdn.stieglitz.rapport.ui.onboarding.PrivacyActivity
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek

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
    onChange: ((Settings) -> Settings) -> Unit,
    onOpenHealthConnect: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
    /** False: the system suppresses the reminder's notification. */
    canNotify: Boolean = true,
    onReminder: (Boolean) -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val width = Modifier.widthIn(max = 720.dp).fillMaxWidth()
        Text(
            stringResource(R.string.nav_settings),
            style = MaterialTheme.typography.headlineMedium,
            modifier = width.semantics { heading() },
        )
        SectionCard(stringResource(R.string.settings_section_overview), width) {
            WeekStartPicker(settings.firstDayOfWeek) { day -> onChange { it.copy(firstDayOfWeek = day) } }
            MaxHeartRateField(settings.maxHeartRate) { bpm -> onChange { it.copy(maxHeartRate = bpm) } }
        }
        SectionCard(stringResource(R.string.settings_section_report), width) {
            Text(stringResource(R.string.settings_detail_level), style = MaterialTheme.typography.labelLarge)
            DetailLevelPicker(settings.detailLevel) { level -> onChange { it.copy(detailLevel = level) } }
            ReportFieldPicker(settings.reportFields) { field, on ->
                onChange { it.copy(reportFields = if (on) it.reportFields + field else it.reportFields - field) }
            }
            ReportNameField(settings.reportName) { name -> onChange { it.copy(reportName = name) } }
            // The whole row toggles, so the text is the switch's label for screen readers
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_compare)) },
                supportingContent = { Text(stringResource(R.string.settings_compare_hint)) },
                trailingContent = { Switch(checked = settings.compareInReport, onCheckedChange = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.toggleable(value = settings.compareInReport, role = Role.Switch) { on ->
                    onChange { it.copy(compareInReport = on) }
                },
            )
        }
        SectionCard(stringResource(R.string.reminder_title), width) {
            ReminderSettings(
                settings.reminder,
                canNotify = canNotify,
                onToggle = onReminder,
                onChange = { reminder -> onChange { it.copy(reminder = reminder(it.reminder)) } },
                onOpenNotificationSettings = onOpenNotificationSettings,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SectionCard(stringResource(R.string.settings_section_appearance), width) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.settings_dynamic_color)) },
                    supportingContent = { Text(stringResource(R.string.settings_dynamic_color_hint)) },
                    trailingContent = {
                        Switch(checked = settings.dynamicColor, onCheckedChange = { on -> onChange { it.copy(dynamicColor = on) } })
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
        SectionCard(stringResource(R.string.settings_section_data), width) {
            LinkItem(Icons.Outlined.Favorite, stringResource(R.string.settings_health_connect), onOpenHealthConnect)
            LinkItem(Icons.Outlined.PrivacyTip, stringResource(R.string.privacy_title), onOpenPrivacy)
        }
    }
}

@Composable
private fun LinkItem(icon: ImageVector, text: String, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(icon, contentDescription = null) },
        headlineContent = { Text(text) },
        trailingContent = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    )
}

@Composable
private fun WeekStartPicker(selected: DayOfWeek?, onSelect: (DayOfWeek?) -> Unit) {
    val options: List<Pair<DayOfWeek?, Int>> = listOf(
        null to R.string.settings_week_start_system,
        DayOfWeek.MONDAY to R.string.weekday_monday,
        DayOfWeek.SUNDAY to R.string.weekday_sunday,
        DayOfWeek.SATURDAY to R.string.weekday_saturday,
    )
    Text(stringResource(R.string.settings_week_start), style = MaterialTheme.typography.labelLarge)
    Column(Modifier.selectableGroup()) {
        options.forEach { (day, text) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = day == selected, onClick = { onSelect(day) }, role = Role.RadioButton)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = day == selected, onClick = null)
                Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun MaxHeartRateField(value: Int?, onChange: (Int?) -> Unit) {
    // The field owns its text: stored values arrive asynchronously and must not overwrite
    // what the user is typing. Only valid values are stored.
    var text by rememberSaveable { mutableStateOf(value?.toString().orEmpty()) }
    val parsed = text.toIntOrNull()
    val valid = text.isEmpty() || parsed in Settings.MAX_HEART_RATE_RANGE
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            text = new.filter(Char::isDigit).take(3)
            val bpm = text.toIntOrNull()
            when {
                text.isEmpty() -> onChange(null)
                bpm != null && bpm in Settings.MAX_HEART_RATE_RANGE -> onChange(bpm)
            }
        },
        label = { Text(stringResource(R.string.settings_max_hr)) },
        placeholder = { Text(stringResource(R.string.settings_max_hr_default, HeartRateZones.DEFAULT_MAX_BPM)) },
        supportingText = {
            Text(
                if (valid) {
                    stringResource(R.string.settings_max_hr_hint)
                } else {
                    stringResource(
                        R.string.settings_max_hr_invalid,
                        Settings.MAX_HEART_RATE_RANGE.first,
                        Settings.MAX_HEART_RATE_RANGE.last,
                    )
                },
            )
        },
        isError = !valid,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}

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

@Composable
private fun ReportFieldPicker(selected: Set<ReportField>, onToggle: (ReportField, Boolean) -> Unit) {
    Text(stringResource(R.string.settings_report_fields), style = MaterialTheme.typography.labelLarge)
    Column {
        ReportField.entries.forEach { field ->
            val on = field in selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = on, role = Role.Checkbox) { onToggle(field, it) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Checkbox(checked = on, onCheckedChange = null)
                Text(stringResource(field.label), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
    Text(
        stringResource(R.string.settings_report_fields_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ReportNameField(value: String, onChange: (String) -> Unit) {
    // The field owns its text: a stored value arriving late must not overwrite newer typing
    var text by rememberSaveable { mutableStateOf(value) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it.take(Settings.REPORT_NAME_MAX_LENGTH)
            onChange(text)
        },
        label = { Text(stringResource(R.string.settings_report_name)) },
        supportingText = { Text(stringResource(R.string.settings_report_name_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@get:StringRes
private val ReportField.label: Int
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
