package com.cadence.planner.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.cadence.planner.CadenceApp
import com.cadence.planner.MainActivity
import com.cadence.planner.R
import com.cadence.planner.domain.ScheduleEngine

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? CadenceApp ?: return
        when (intent.action) {
            ACTION_FIRE_REMINDER -> handleFireReminder(context, app, intent)
            ACTION_COMPLETE_TASK -> handleCompleteTask(context, app, intent)
        }
    }

    private fun handleFireReminder(context: Context, app: CadenceApp, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (taskId <= 0L) return

        if (reminderId > 0L) {
            app.academicRepository.markReminderFiredSync(reminderId)
        }

        val settings = app.settingsRepository.settings.value
        if (!settings.notificationsEnabled || !ReminderScheduler.canPostNotifications(context)) return

        val task = app.academicRepository.tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.isCompleted) return

        val course = task.courseId?.let { cid ->
            app.academicRepository.courses.value.firstOrNull { it.id == cid }
        }

        NotificationChannels.ensureCreated(context)
        val channelId = if (task.activityType.isExamLike) {
            NotificationChannels.CHANNEL_EXAMS
        } else {
            NotificationChannels.CHANNEL_DEADLINES
        }

        val now = System.currentTimeMillis()
        val countdown = ScheduleEngine.formatCountdown(task.dueEpochMillis, now)
        val dueLabel = ScheduleEngine.formatDueShort(task.dueEpochMillis)
        val prefix = if (course != null) "${course.code} • ${task.activityType.label}" else task.activityType.label
        val body = "$prefix • Due $dueLabel ($countdown)"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TASK_ID, task.id)
        }
        val openPi = PendingIntent.getActivity(
            context,
            (task.id.toInt() and 0x7FFFF) + 20000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val completeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_COMPLETE_TASK
            putExtra(EXTRA_TASK_ID, task.id)
            putExtra(EXTRA_NOTIFICATION_ID, notificationIdFor(task.id))
        }
        val completePi = PendingIntent.getBroadcast(
            context,
            (task.id.toInt() and 0x7FFFF) + 40000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, "Mark complete", completePi)
            .build()

        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.notify(notificationIdFor(task.id), notification)
    }

    private fun handleCompleteTask(context: Context, app: CadenceApp, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (taskId > 0L) {
            app.academicRepository.completeTaskSync(taskId)
        }
        if (notifId >= 0) {
            context.getSystemService(NotificationManager::class.java)?.cancel(notifId)
        }
    }

    private fun notificationIdFor(taskId: Long): Int = (taskId and 0x7FFFFFFFL).toInt() + 100

    companion object {
        const val ACTION_FIRE_REMINDER = "com.cadence.planner.action.FIRE_REMINDER"
        const val ACTION_COMPLETE_TASK = "com.cadence.planner.action.COMPLETE_TASK"
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
