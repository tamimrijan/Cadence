package com.cadence.planner.data

import android.content.Context
import androidx.core.content.edit
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.ReminderPreset
import com.cadence.planner.domain.ThemeMode
import com.cadence.planner.domain.WidgetStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek

class SettingsRepository(
    context: Context,
    private val onSettingsChanged: () -> Unit = {},
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readFromPrefs())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    @Synchronized
    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        val next = transform(_settings.value)
        prefs.edit(commit = true) {
            putString(KEY_STUDENT_NAME, next.studentName)
            putString(KEY_THEME_MODE, next.themeMode.name)
            putBoolean(KEY_DYNAMIC_COLOR, next.dynamicColor)
            putInt(KEY_FIRST_DAY_OF_WEEK, next.firstDayOfWeek)
            putLong(KEY_DEFAULT_REMINDER_MINUTES, next.defaultReminderMinutes)
            putString(KEY_WIDGET_STYLE, next.widgetStyle.name)
            putBoolean(KEY_WIDGET_SHOW_COMPLETED, next.widgetShowCompleted)
            putBoolean(KEY_NOTIFICATIONS_ENABLED, next.notificationsEnabled)
            putBoolean(KEY_HAS_REQUESTED_NOTIFICATIONS, next.hasRequestedNotifications)
            putBoolean(KEY_NOTIFICATION_BANNER_DISMISSED, next.notificationBannerDismissed)
        }
        _settings.value = next
        onSettingsChanged()
        return next
    }

    private fun readFromPrefs(): AppSettings = AppSettings(
        studentName = prefs.getString(KEY_STUDENT_NAME, "") ?: "",
        themeMode = ThemeMode.fromName(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)),
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false),
        firstDayOfWeek = prefs.getInt(KEY_FIRST_DAY_OF_WEEK, DayOfWeek.SUNDAY.value),
        defaultReminderMinutes = prefs.getLong(
            KEY_DEFAULT_REMINDER_MINUTES,
            ReminderPreset.ONE_DAY.offsetMinutes,
        ),
        widgetStyle = WidgetStyle.fromName(prefs.getString(KEY_WIDGET_STYLE, WidgetStyle.DETAILED.name)),
        widgetShowCompleted = prefs.getBoolean(KEY_WIDGET_SHOW_COMPLETED, false),
        notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true),
        hasRequestedNotifications = prefs.getBoolean(KEY_HAS_REQUESTED_NOTIFICATIONS, false),
        notificationBannerDismissed = prefs.getBoolean(KEY_NOTIFICATION_BANNER_DISMISSED, false),
    )

    companion object {
        private const val PREFS_NAME = "cadence_settings"
        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week"
        private const val KEY_DEFAULT_REMINDER_MINUTES = "default_reminder_minutes"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_WIDGET_SHOW_COMPLETED = "widget_show_completed"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_HAS_REQUESTED_NOTIFICATIONS = "has_requested_notifications"
        private const val KEY_NOTIFICATION_BANNER_DISMISSED = "notification_banner_dismissed"
    }
}
