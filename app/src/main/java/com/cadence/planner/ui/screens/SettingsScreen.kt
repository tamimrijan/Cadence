package com.cadence.planner.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cadence.planner.BuildConfig
import com.cadence.planner.R
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.ReminderPreset
import com.cadence.planner.domain.ThemeMode
import com.cadence.planner.domain.WidgetStyle
import com.cadence.planner.notifications.ReminderScheduler
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.FloatingNavSpace
import com.cadence.planner.ui.components.IconShape
import com.cadence.planner.ui.components.ListRow
import com.cadence.planner.ui.components.NoticeCard
import com.cadence.planner.ui.components.PageTitle
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup
import com.cadence.planner.ui.components.SettingsTabs
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate

enum class SettingsTab { GENERAL, BACKUP, ABOUT }

@Composable
fun SettingsScreen(
    state: CadenceUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String, Boolean) -> Unit,
    onLoadDemo: () -> Unit,
    onClearAll: () -> Unit,
    onOpenStats: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(SettingsTab.GENERAL) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open output file.")
                }.onSuccess {
                    onMessage("Backup exported")
                }.onFailure {
                    onMessage("Export failed. Try another folder.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file.")
            }.onSuccess { raw ->
                pendingImportJson = raw
            }.onFailure {
                onMessage("Could not open that file.")
            }
        }
    }

    if (pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Restore backup") },
            text = { Text("Merge adds courses and tasks without duplicating existing ones. Replace clears current data first.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val raw = pendingImportJson!!
                        pendingImportJson = null
                        onImportJson(raw, false)
                    },
                ) { Text("Merge") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            val raw = pendingImportJson!!
                            pendingImportJson = null
                            onImportJson(raw, true)
                        },
                    ) { Text("Replace", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { pendingImportJson = null }) { Text("Cancel") }
                }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all academic data?") },
            text = { Text("This deletes all courses, class sessions, and tasks on this device. Export a backup first if you want to keep a copy.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                ) { Text("Clear all", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy") },
            text = {
                Text(
                    "Cadence stores all courses, schedules, tasks, and notes strictly on your device in a local SQLite database. " +
                        "The app does not request internet permission, does not require an account, and includes no ads, trackers, or analytics.",
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("OK") }
            },
        )
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(state.settings.studentName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Your name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Shown in Home greeting") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateSettings { it.copy(studentName = nameInput.trim()) }
                        showNameDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            },
        )
    }

    val settings = state.settings
    val canNotify = state.permissions.canPostNotifications
    val canExact = state.permissions.canScheduleExactAlarms

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 16.dp,
            bottom = FloatingNavSpace + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            PageTitle(title = "Settings", subtitle = "Appearance, reminders, and backups")
        }

        item {
            SettingsTabs(
                tabs = listOf(
                    SettingsTab.GENERAL to "General",
                    SettingsTab.BACKUP to "Backup",
                    SettingsTab.ABOUT to "About",
                ),
                selected = activeTab,
                onSelect = { activeTab = it },
            )
        }

        when (activeTab) {
            SettingsTab.GENERAL -> {
                // Personalization & Theme
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Personalization")
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 2,
                                title = "Greeting name",
                                subtitle = settings.studentName.ifBlank { "Not set (optional)" },
                                leading = { Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                onClick = { showNameDialog = true },
                            )
                            ListRow(
                                index = 1,
                                count = 2,
                                title = "Dynamic wallpaper colors",
                                subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    "Match Android 12+ wallpaper accents"
                                } else {
                                    "Requires Android 12 or newer"
                                },
                                leading = { Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                trailing = {
                                    Switch(
                                        checked = settings.dynamicColor,
                                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                                        onCheckedChange = { enabled ->
                                            onUpdateSettings { it.copy(dynamicColor = enabled) }
                                        },
                                    )
                                },
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("App theme", style = MaterialTheme.typography.titleMedium)
                                SettingsTabs(
                                    tabs = ThemeMode.entries.map { it to it.label },
                                    selected = settings.themeMode,
                                    onSelect = { mode -> onUpdateSettings { it.copy(themeMode = mode) } },
                                )
                            }
                        }
                    }
                }

                // Calendar & Defaults
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Schedule and reminders")
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("First day of week", style = MaterialTheme.typography.titleMedium)
                                SettingsTabs(
                                    tabs = listOf(
                                        DayOfWeek.SATURDAY.value to "Saturday",
                                        DayOfWeek.SUNDAY.value to "Sunday",
                                        DayOfWeek.MONDAY.value to "Monday",
                                    ),
                                    selected = settings.firstDayOfWeek,
                                    onSelect = { dayVal -> onUpdateSettings { it.copy(firstDayOfWeek = dayVal) } },
                                )
                            }
                        }
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 2,
                                title = "Default reminder",
                                subtitle = ReminderPreset.labelFor(settings.defaultReminderMinutes),
                                leading = { Icon(Icons.Outlined.Alarm, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                onClick = {
                                    val presets = ReminderPreset.entries
                                    val curIdx = presets.indexOfFirst { it.offsetMinutes == settings.defaultReminderMinutes }
                                    val next = presets[(curIdx + 1) % presets.size]
                                    onUpdateSettings { it.copy(defaultReminderMinutes = next.offsetMinutes) }
                                },
                            )
                            ListRow(
                                index = 1,
                                count = 2,
                                title = "Deadline notifications",
                                subtitle = if (settings.notificationsEnabled) "Reminders scheduled locally" else "Paused",
                                leading = { Icon(Icons.Outlined.Notifications, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                trailing = {
                                    Switch(
                                        checked = settings.notificationsEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                                        },
                                    )
                                },
                            )
                        }
                    }
                }

                // Honest Notification & Exact Alarm Status (reactively updated on resume)
                if (settings.notificationsEnabled && (!canNotify || !canExact)) {
                    item {
                        NoticeCard(
                            title = if (!canNotify) "Notifications are turned off" else "Exact alarms are not enabled",
                            body = if (!canNotify) {
                                "Allow notifications so Cadence can alert you before quizzes, exams, and deadlines. Status updates automatically when you return from Settings."
                            } else {
                                "Android may delay reminders by a few minutes to save battery unless exact alarms are allowed in system settings."
                            },
                            icon = Icons.Outlined.Notifications,
                            action = {
                                FilledTonalButton(
                                    onClick = {
                                        if (!canNotify) {
                                            onRequestNotificationPermission()
                                        } else {
                                            onOpenExactAlarmSettings()
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Text(if (!canNotify) "Open notification settings" else "Open alarm settings")
                                }
                            },
                        )
                    }
                }

                // Home Screen Widget Preferences
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Home screen widgets")
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("Widget layout density", style = MaterialTheme.typography.titleMedium)
                                SettingsTabs(
                                    tabs = WidgetStyle.entries.map { it to it.label },
                                    selected = settings.widgetStyle,
                                    onSelect = { style -> onUpdateSettings { it.copy(widgetStyle = style) } },
                                )
                            }
                        }
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 1,
                                title = "Show completed tasks in widget",
                                subtitle = "Keep recently finished tasks visible in Medium and Large widgets",
                                leading = { Icon(Icons.Outlined.Widgets, contentDescription = null, modifier = Modifier.size(24.dp)) },
                                trailing = {
                                    Switch(
                                        checked = settings.widgetShowCompleted,
                                        onCheckedChange = { show ->
                                            onUpdateSettings { it.copy(widgetShowCompleted = show) }
                                        },
                                    )
                                },
                            )
                        }
                    }
                }

                item {
                    SegmentedGroup {
                        ListRow(
                            index = 0,
                            count = 1,
                            title = "Academic progress and statistics",
                            subtitle = "Weekly completion and workload by course",
                            leading = { Icon(Icons.Outlined.BarChart, contentDescription = null) },
                            onClick = onOpenStats,
                        )
                    }
                }
            }

            SettingsTab.BACKUP -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Local backup & restore")
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 2,
                                title = "Export backup",
                                subtitle = "Save courses, schedules, and tasks as a versioned JSON file",
                                leading = { Icon(Icons.Outlined.CloudUpload, contentDescription = null) },
                                onClick = {
                                    val fileName = "cadence-backup-${LocalDate.now()}.json"
                                    exportLauncher.launch(fileName)
                                },
                            )
                            ListRow(
                                index = 1,
                                count = 2,
                                title = "Import & restore",
                                subtitle = "Choose a previously exported JSON backup file",
                                leading = { Icon(Icons.Outlined.CloudDownload, contentDescription = null) },
                                onClick = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Data utilities")
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 2,
                                title = "Load sample semester",
                                subtitle = "Populate realistic courses, classes, quizzes, and exams",
                                leading = { Icon(Icons.Outlined.School, contentDescription = null) },
                                onClick = onLoadDemo,
                            )
                            ListRow(
                                index = 1,
                                count = 2,
                                title = "Clear all data",
                                subtitle = "Delete all courses, classes, and tasks from this device",
                                leading = {
                                    Icon(
                                        Icons.Outlined.DeleteForever,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = { showClearConfirm = true },
                            )
                        }
                    }
                }
            }

            SettingsTab.ABOUT -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_cadence_logo),
                            contentDescription = "Cadence logo",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(22.dp)),
                        )
                        Text(
                            text = "Cadence",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} • Offline Class & Exam Tracker",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Developer Card (Otter / NETLOCK Blueprint)
                item {
                    fun openUrl(url: String) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }.onFailure {
                            onMessage("No browser found to open link.")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("Developer")
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(MaterialShapes.Cookie9Sided.toShape())
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "TR",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Tamim Ahmed Rijan",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = "Android Developer",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    FilledTonalButton(
                                        onClick = { openUrl("https://github.com/tamimrijan") },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Text("GitHub", style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = "Open GitHub",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { openUrl("https://instagram.com/tamim_ahmed_rijan") },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Text("Instagram", style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = "Open Instagram",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Acknowledgements & legal")
                        SegmentedGroup {
                            ListRow(
                                index = 0,
                                count = 3,
                                title = "Jetpack Compose & Material 3 Expressive",
                                subtitle = "AndroidX UI toolkit & design system",
                                leading = { Icon(Icons.Outlined.Code, contentDescription = null) },
                                trailing = { Pill("Apache 2.0") },
                            )
                            ListRow(
                                index = 1,
                                count = 3,
                                title = "Privacy Policy",
                                subtitle = "100% offline • Zero data collection",
                                leading = { Icon(Icons.Outlined.PrivacyTip, contentDescription = null) },
                                onClick = { showPrivacyDialog = true },
                            )
                            ListRow(
                                index = 2,
                                count = 3,
                                title = "MIT License",
                                subtitle = "© 2026 Tamim Ahmed Rijan",
                                leading = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            )
                        }
                    }
                }
            }
        }
    }
}
