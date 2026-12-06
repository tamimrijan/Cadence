package com.cadence.planner

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.ActivityCompat
import com.cadence.planner.notifications.ReminderScheduler
import com.cadence.planner.ui.CadenceRoot
import com.cadence.planner.ui.CadenceViewModel
import com.cadence.planner.ui.DeepLinkRequest

class MainActivity : ComponentActivity() {

    private val viewModel: CadenceViewModel by viewModels()
    private val deepLinkState = mutableStateOf<DeepLinkRequest?>(null)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) {
            graph.syncBackgroundHooks()
            viewModel.showMessage("Notifications enabled")
        } else {
            viewModel.showMessage("You can enable notifications anytime in Android Settings.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)
        maybeRequestInitialNotificationPermission()

        setContent {
            CadenceRoot(
                viewModel = viewModel,
                deepLink = deepLinkState.value,
                onDeepLinkConsumed = { deepLinkState.value = null },
                onRequestNotificationPermission = ::requestOrOpenNotificationSettings,
                onOpenExactAlarmSettings = ::openExactAlarmSettings,
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Always re-check permissions when returning from Android Settings or background.
        viewModel.refreshPermissions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseIntent(intent)
    }

    private fun maybeRequestInitialNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val settings = graph.settingsRepository.settings.value
        if (settings.hasRequestedNotifications) return
        if (ReminderScheduler.canPostNotifications(this)) {
            graph.settingsRepository.update { it.copy(hasRequestedNotifications = true) }
            return
        }
        graph.settingsRepository.update { it.copy(hasRequestedNotifications = true) }
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun requestOrOpenNotificationSettings() {
        if (ReminderScheduler.canPostNotifications(this)) {
            viewModel.refreshPermissions()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasAskedBefore = graph.settingsRepository.settings.value.hasRequestedNotifications
            val canAskAgain = ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            )
            if (!hasAskedBefore || canAskAgain) {
                graph.settingsRepository.update { it.copy(hasRequestedNotifications = true) }
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        openAppNotificationSettings()
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        runCatching { startActivity(intent) }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            runCatching { startActivity(fallback) }
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            runCatching { startActivity(intent) }
        }
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val quickAdd = intent.getBooleanExtra(EXTRA_OPEN_QUICK_ADD, false)
        val taskId = intent.getLongExtra(EXTRA_OPEN_TASK_ID, -1L).takeIf { it > 0L }
        val courseId = intent.getLongExtra(EXTRA_OPEN_COURSE_ID, -1L).takeIf { it > 0L }
        if (quickAdd || taskId != null || courseId != null) {
            deepLinkState.value = DeepLinkRequest(
                openTaskId = taskId,
                openCourseId = courseId,
                openQuickAdd = quickAdd,
            )
        }
    }

    companion object {
        const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
        const val EXTRA_OPEN_COURSE_ID = "extra_open_course_id"
        const val EXTRA_OPEN_QUICK_ADD = "extra_open_quick_add"
    }
}
