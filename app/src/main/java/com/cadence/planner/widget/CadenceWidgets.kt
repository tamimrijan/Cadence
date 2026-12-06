package com.cadence.planner.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.cadence.planner.CadenceApp
import com.cadence.planner.notifications.ReminderScheduler

class NextDeadlineWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}

class UpcomingTasksWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}

class AcademicOverviewWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.refreshAll(context)
    }
}

/**
 * Handles widget quick-complete taps, midnight date rollovers, device reboots,
 * and timezone/clock changes so both widgets and scheduled reminders stay accurate.
 */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? CadenceApp ?: return
        when (intent.action) {
            ACTION_TOGGLE_TASK -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
                if (taskId > 0L) {
                    app.academicRepository.toggleTaskCompletedSync(taskId)
                }
            }
            ACTION_MIDNIGHT_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                app.academicRepository.reloadSync()
                ReminderScheduler.rescheduleAll(
                    context = context,
                    tasks = app.academicRepository.tasks.value,
                    settings = app.settingsRepository.settings.value,
                )
                WidgetUpdater.refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_TASK = "com.cadence.planner.widget.ACTION_TOGGLE_TASK"
        const val ACTION_MIDNIGHT_REFRESH = "com.cadence.planner.widget.ACTION_MIDNIGHT_REFRESH"
        const val EXTRA_TASK_ID = "extra_task_id"
    }
}
