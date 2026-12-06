package com.cadence.planner.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.AppSettings

object ReminderScheduler {
    private const val PREFS_ALARMS = "cadence_scheduled_alarms"
    private const val KEY_REQUEST_CODES = "request_codes"

    fun canPostNotifications(context: Context): Boolean {
        val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!systemEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * Reconciles all pending reminder alarms against the current task list.
     * Cancels stale alarms first so edited, completed, or deleted tasks never fire duplicate notifications.
     */
    @Synchronized
    fun rescheduleAll(
        context: Context,
        tasks: List<AcademicTask>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val prefs = context.getSharedPreferences(PREFS_ALARMS, Context.MODE_PRIVATE)
        val previousCodes = prefs.getStringSet(KEY_REQUEST_CODES, emptySet()).orEmpty()

        for (codeStr in previousCodes) {
            val code = codeStr.toIntOrNull() ?: continue
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, ReminderReceiver::class.java).apply {
                    action = ReminderReceiver.ACTION_FIRE_REMINDER
                },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }

        if (!settings.notificationsEnabled) {
            prefs.edit(commit = true) { putStringSet(KEY_REQUEST_CODES, emptySet()) }
            return
        }

        val allowExact = canScheduleExactAlarms(context)
        val newCodes = mutableSetOf<String>()

        for (task in tasks) {
            if (task.isCompleted) continue
            for (reminder in task.reminders) {
                if (reminder.isFired) continue
                val triggerAt = reminder.triggerMillis(task.dueEpochMillis)
                if (triggerAt <= nowMillis) continue

                val requestCode = requestCodeFor(reminder.id, task.id)
                val intent = Intent(context, ReminderReceiver::class.java).apply {
                    action = ReminderReceiver.ACTION_FIRE_REMINDER
                    putExtra(ReminderReceiver.EXTRA_TASK_ID, task.id)
                    putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                try {
                    if (allowExact) {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    }
                    newCodes += requestCode.toString()
                } catch (_: SecurityException) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                    newCodes += requestCode.toString()
                }
            }
        }

        prefs.edit(commit = true) { putStringSet(KEY_REQUEST_CODES, newCodes) }
    }

    private fun requestCodeFor(reminderId: Long, taskId: Long): Int {
        val raw = if (reminderId > 0L) reminderId else (taskId * 31L + 7L)
        return (raw and 0x7FFFFFFFL).toInt().coerceAtLeast(1000)
    }
}
