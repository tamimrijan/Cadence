package com.cadence.planner.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val CHANNEL_DEADLINES = "cadence_deadlines"
    const val CHANNEL_EXAMS = "cadence_exams"

    fun ensureCreated(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val deadlines = NotificationChannel(
            CHANNEL_DEADLINES,
            "Assignments & Tasks",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Reminders for upcoming assignments, projects, and presentations."
        }
        val exams = NotificationChannel(
            CHANNEL_EXAMS,
            "Quizzes & Exams",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "High-priority reminders for quizzes, class tests, midterms, and finals."
        }
        nm.createNotificationChannel(deadlines)
        nm.createNotificationChannel(exams)
    }
}
