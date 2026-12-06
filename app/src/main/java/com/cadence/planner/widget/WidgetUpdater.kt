package com.cadence.planner.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.cadence.planner.CadenceApp
import com.cadence.planner.MainActivity
import com.cadence.planner.R
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.domain.WidgetStyle
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object WidgetUpdater {

    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.US)

    fun refreshAll(context: Context) {
        val app = context.applicationContext as? CadenceApp ?: return
        val manager = AppWidgetManager.getInstance(context) ?: return

        val courses = app.academicRepository.courses.value
        val sessions = app.academicRepository.sessions.value
        val tasks = app.academicRepository.tasks.value
        val settings = app.settingsRepository.settings.value
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()

        val smallIds = manager.getAppWidgetIds(ComponentName(context, NextDeadlineWidgetProvider::class.java))
        if (smallIds.isNotEmpty()) {
            val rv = buildSmallViews(context, courses, tasks, now, zone)
            smallIds.forEach { manager.updateAppWidget(it, rv) }
        }

        val mediumIds = manager.getAppWidgetIds(ComponentName(context, UpcomingTasksWidgetProvider::class.java))
        if (mediumIds.isNotEmpty()) {
            val rv = buildMediumViews(context, courses, tasks, settings, now, zone)
            mediumIds.forEach { manager.updateAppWidget(it, rv) }
        }

        val largeIds = manager.getAppWidgetIds(ComponentName(context, AcademicOverviewWidgetProvider::class.java))
        if (largeIds.isNotEmpty()) {
            val rv = buildLargeViews(context, courses, sessions, tasks, settings, now, zone)
            largeIds.forEach { manager.updateAppWidget(it, rv) }
        }

        if (smallIds.isNotEmpty() || mediumIds.isNotEmpty() || largeIds.isNotEmpty()) {
            scheduleMidnightRefresh(context, zone)
        }
    }

    /** Schedules a single low-power non-waking alarm for the next midnight so dates and today's classes roll over cleanly. */
    fun scheduleMidnightRefresh(context: Context, zone: ZoneId = ZoneId.systemDefault()) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val nextMidnight = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() + 5_000L
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_MIDNIGHT_REFRESH
        }
        val pi = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.set(AlarmManager.RTC, nextMidnight, pi)
    }

    fun buildSmallViews(
        context: Context,
        courses: List<Course>,
        tasks: List<AcademicTask>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_small)
        val coursesById = courses.associateBy { it.id }
        val nextTask = ScheduleEngine.nearestIncompleteTask(tasks, nowMillis)

        rv.setOnClickPendingIntent(R.id.small_add_btn, quickAddPendingIntent(context, 101))

        if (nextTask == null) {
            rv.setTextViewText(R.id.small_kicker, "NEXT UP")
            rv.setTextViewText(R.id.small_countdown, "All clear")
            rv.setInt(R.id.small_countdown, "setBackgroundResource", R.drawable.widget_pill_primary)
            rv.setTextColor(R.id.small_countdown, ContextCompat.getColor(context, R.color.widget_on_primary_container))
            rv.setTextViewText(R.id.small_title, "No upcoming deadlines")
            rv.setViewVisibility(R.id.small_course_dot, View.GONE)
            rv.setTextViewText(R.id.small_course, "Enjoy your free time")
            rv.setTextViewText(R.id.small_due, "Tap + to add a task")
            rv.setOnClickPendingIntent(R.id.widget_small_root, openAppPendingIntent(context, 102))
            return rv
        }

        val overdue = ScheduleEngine.isOverdue(nextTask, nowMillis)
        val course = nextTask.courseId?.let { coursesById[it] }
        rv.setTextViewText(R.id.small_kicker, if (overdue) "OVERDUE" else nextTask.activityType.shortLabel.uppercase())
        rv.setTextViewText(R.id.small_countdown, ScheduleEngine.formatCountdown(nextTask.dueEpochMillis, nowMillis))
        rv.setInt(
            R.id.small_countdown,
            "setBackgroundResource",
            if (overdue) R.drawable.widget_pill_overdue else R.drawable.widget_pill_primary,
        )
        rv.setTextColor(
            R.id.small_countdown,
            ContextCompat.getColor(
                context,
                if (overdue) R.color.widget_overdue else R.color.widget_on_primary_container,
            ),
        )
        rv.setTextViewText(R.id.small_title, nextTask.title)
        if (course != null) {
            rv.setViewVisibility(R.id.small_course_dot, View.VISIBLE)
            rv.setInt(R.id.small_course_dot, "setColorFilter", course.colorArgb.toInt())
            rv.setTextViewText(R.id.small_course, "${course.code} • ${course.title}")
        } else {
            rv.setViewVisibility(R.id.small_course_dot, View.GONE)
            rv.setTextViewText(R.id.small_course, nextTask.activityType.label)
        }
        rv.setTextViewText(R.id.small_due, ScheduleEngine.formatDueShort(nextTask.dueEpochMillis, zone))
        rv.setOnClickPendingIntent(R.id.widget_small_root, openTaskPendingIntent(context, nextTask.id, 103))
        return rv
    }

    fun buildMediumViews(
        context: Context,
        courses: List<Course>,
        tasks: List<AcademicTask>,
        settings: AppSettings,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_medium)
        val coursesById = courses.associateBy { it.id }
        val sorted = ScheduleEngine.sortTasks(
            if (settings.widgetShowCompleted) tasks else tasks.filter { !it.isCompleted },
            nowMillis,
        )
        val pendingCount = tasks.count { !it.isCompleted }
        val overdueCount = tasks.count { ScheduleEngine.isOverdue(it, nowMillis) }

        rv.setOnClickPendingIntent(R.id.widget_medium_root, openAppPendingIntent(context, 200))
        rv.setOnClickPendingIntent(R.id.medium_add_btn, quickAddPendingIntent(context, 201))

        rv.setTextViewText(
            R.id.medium_badge,
            when {
                overdueCount > 0 -> "$overdueCount overdue"
                pendingCount > 0 -> "$pendingCount pending"
                else -> "Clear"
            },
        )
        rv.setInt(
            R.id.medium_badge,
            "setBackgroundResource",
            if (overdueCount > 0) R.drawable.widget_pill_overdue else R.drawable.widget_pill_primary,
        )
        rv.setTextColor(
            R.id.medium_badge,
            ContextCompat.getColor(
                context,
                if (overdueCount > 0) R.color.widget_overdue else R.color.widget_on_primary_container,
            ),
        )

        val rows = listOf(
            MediumRowIds(R.id.medium_row_0, R.id.medium_check_0, R.id.medium_dot_0, R.id.medium_title_0, R.id.medium_meta_0, R.id.medium_time_0),
            MediumRowIds(R.id.medium_row_1, R.id.medium_check_1, R.id.medium_dot_1, R.id.medium_title_1, R.id.medium_meta_1, R.id.medium_time_1),
            MediumRowIds(R.id.medium_row_2, R.id.medium_check_2, R.id.medium_dot_2, R.id.medium_title_2, R.id.medium_meta_2, R.id.medium_time_2),
        )

        val visibleTasks = sorted.take(3)
        rv.setViewVisibility(R.id.medium_empty, if (visibleTasks.isEmpty()) View.VISIBLE else View.GONE)

        rows.forEachIndexed { idx, ids ->
            val task = visibleTasks.getOrNull(idx)
            if (task == null) {
                rv.setViewVisibility(ids.row, View.GONE)
            } else {
                rv.setViewVisibility(ids.row, View.VISIBLE)
                val overdue = ScheduleEngine.isOverdue(task, nowMillis)
                val course = task.courseId?.let { coursesById[it] }
                rv.setImageViewResource(
                    ids.check,
                    if (task.isCompleted) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off,
                )
                rv.setOnClickPendingIntent(ids.check, toggleTaskPendingIntent(context, task.id, 210 + idx))
                rv.setInt(
                    ids.dot,
                    "setColorFilter",
                    (course?.colorArgb ?: 0xFF006A65L).toInt(),
                )
                rv.setTextViewText(ids.title, task.title)
                val meta = if (settings.widgetStyle == WidgetStyle.COMPACT) {
                    ScheduleEngine.formatDueShort(task.dueEpochMillis, zone)
                } else {
                    val code = course?.code ?: task.activityType.shortLabel
                    "$code • ${ScheduleEngine.formatDueShort(task.dueEpochMillis, zone)}"
                }
                rv.setTextViewText(ids.meta, meta)
                rv.setTextViewText(
                    ids.time,
                    if (task.isCompleted) "Done" else ScheduleEngine.formatCountdown(task.dueEpochMillis, nowMillis),
                )
                rv.setTextColor(
                    ids.time,
                    ContextCompat.getColor(
                        context,
                        when {
                            task.isCompleted -> R.color.widget_text_secondary
                            overdue -> R.color.widget_overdue
                            else -> R.color.widget_primary
                        },
                    ),
                )
                rv.setOnClickPendingIntent(ids.row, openTaskPendingIntent(context, task.id, 220 + idx))
            }
        }
        return rv
    }

    fun buildLargeViews(
        context: Context,
        courses: List<Course>,
        sessions: List<ClassSession>,
        tasks: List<AcademicTask>,
        settings: AppSettings,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_large)
        val coursesById = courses.associateBy { it.id }
        val activeCourseIds = courses.filter { !it.isArchived }.map { it.id }.toSet()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()

        rv.setTextViewText(R.id.large_date, today.format(fullDateFormatter))
        rv.setOnClickPendingIntent(R.id.widget_large_root, openAppPendingIntent(context, 300))
        rv.setOnClickPendingIntent(R.id.large_add_btn, quickAddPendingIntent(context, 301))

        // Next deadline hero banner
        val nextTask = ScheduleEngine.nearestIncompleteTask(tasks, nowMillis)
        if (nextTask == null) {
            rv.setTextViewText(R.id.large_next_label, "NEXT DEADLINE")
            rv.setTextViewText(R.id.large_next_title, "You're all caught up")
            rv.setTextViewText(R.id.large_next_countdown, "Clear")
            rv.setInt(R.id.large_next_countdown, "setBackgroundResource", R.drawable.widget_pill_primary)
            rv.setTextColor(R.id.large_next_countdown, ContextCompat.getColor(context, R.color.widget_on_primary_container))
            rv.setOnClickPendingIntent(R.id.large_next_card, openAppPendingIntent(context, 302))
        } else {
            val overdue = ScheduleEngine.isOverdue(nextTask, nowMillis)
            val courseCode = nextTask.courseId?.let { coursesById[it]?.code }
            rv.setTextViewText(
                R.id.large_next_label,
                if (overdue) "OVERDUE • ${courseCode ?: nextTask.activityType.shortLabel}"
                else "NEXT UP • ${courseCode ?: nextTask.activityType.shortLabel}",
            )
            rv.setTextViewText(R.id.large_next_title, nextTask.title)
            rv.setTextViewText(R.id.large_next_countdown, ScheduleEngine.formatCountdown(nextTask.dueEpochMillis, nowMillis))
            rv.setInt(
                R.id.large_next_countdown,
                "setBackgroundResource",
                if (overdue) R.drawable.widget_pill_overdue else R.drawable.widget_pill_primary,
            )
            rv.setTextColor(
                R.id.large_next_countdown,
                ContextCompat.getColor(
                    context,
                    if (overdue) R.color.widget_overdue else R.color.widget_on_primary_container,
                ),
            )
            rv.setOnClickPendingIntent(R.id.large_next_card, openTaskPendingIntent(context, nextTask.id, 303))
        }

        // Today's classes (up to 3)
        val todaySessions = ScheduleEngine.sessionsForDay(sessions, today.dayOfWeek.value, activeCourseIds).take(3)
        val classRows = listOf(
            Triple(R.id.large_class_0, R.id.large_class_dot_0, Pair(R.id.large_class_text_0, R.id.large_class_time_0)),
            Triple(R.id.large_class_1, R.id.large_class_dot_1, Pair(R.id.large_class_text_1, R.id.large_class_time_1)),
            Triple(R.id.large_class_2, R.id.large_class_dot_2, Pair(R.id.large_class_text_2, R.id.large_class_time_2)),
        )
        rv.setViewVisibility(R.id.large_classes_empty, if (todaySessions.isEmpty()) View.VISIBLE else View.GONE)
        classRows.forEachIndexed { idx, (rowId, dotId, textIds) ->
            val session = todaySessions.getOrNull(idx)
            if (session == null) {
                rv.setViewVisibility(rowId, View.GONE)
            } else {
                rv.setViewVisibility(rowId, View.VISIBLE)
                val course = coursesById[session.courseId]
                rv.setInt(dotId, "setColorFilter", (course?.colorArgb ?: 0xFF006A65L).toInt())
                val roomPart = if (session.room.isNotBlank()) " • ${session.room}" else ""
                rv.setTextViewText(textIds.first, "${course?.code ?: "Class"}$roomPart")
                rv.setTextViewText(textIds.second, ScheduleEngine.formatMinutesOfDay(session.startMinute))
                if (course != null) {
                    rv.setOnClickPendingIntent(rowId, openCoursePendingIntent(context, course.id, 310 + idx))
                }
            }
        }

        // Upcoming tasks (up to 3)
        val upcoming = ScheduleEngine.sortTasks(
            if (settings.widgetShowCompleted) tasks else tasks.filter { !it.isCompleted },
            nowMillis,
        ).take(3)
        val taskRows = listOf(
            LargeTaskRowIds(R.id.large_task_0, R.id.large_check_0, R.id.large_tdot_0, R.id.large_ttitle_0, R.id.large_ttime_0),
            LargeTaskRowIds(R.id.large_task_1, R.id.large_check_1, R.id.large_tdot_1, R.id.large_ttitle_1, R.id.large_ttime_1),
            LargeTaskRowIds(R.id.large_task_2, R.id.large_check_2, R.id.large_tdot_2, R.id.large_ttitle_2, R.id.large_ttime_2),
        )
        rv.setViewVisibility(R.id.large_tasks_empty, if (upcoming.isEmpty()) View.VISIBLE else View.GONE)
        taskRows.forEachIndexed { idx, ids ->
            val task = upcoming.getOrNull(idx)
            if (task == null) {
                rv.setViewVisibility(ids.row, View.GONE)
            } else {
                rv.setViewVisibility(ids.row, View.VISIBLE)
                val overdue = ScheduleEngine.isOverdue(task, nowMillis)
                val course = task.courseId?.let { coursesById[it] }
                rv.setImageViewResource(
                    ids.check,
                    if (task.isCompleted) R.drawable.ic_widget_check_on else R.drawable.ic_widget_check_off,
                )
                rv.setOnClickPendingIntent(ids.check, toggleTaskPendingIntent(context, task.id, 330 + idx))
                rv.setInt(ids.dot, "setColorFilter", (course?.colorArgb ?: 0xFF006A65L).toInt())
                rv.setTextViewText(ids.title, task.title)
                rv.setTextViewText(
                    ids.time,
                    if (task.isCompleted) "Done" else ScheduleEngine.formatCountdown(task.dueEpochMillis, nowMillis),
                )
                rv.setTextColor(
                    ids.time,
                    ContextCompat.getColor(
                        context,
                        when {
                            task.isCompleted -> R.color.widget_text_secondary
                            overdue -> R.color.widget_overdue
                            else -> R.color.widget_primary
                        },
                    ),
                )
                rv.setOnClickPendingIntent(ids.row, openTaskPendingIntent(context, task.id, 340 + idx))
            }
        }
        return rv
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun quickAddPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_QUICK_ADD, true)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openTaskPendingIntent(context: Context, taskId: Long, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TASK_ID, taskId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun openCoursePendingIntent(context: Context, courseId: Long, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_COURSE_ID, courseId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun toggleTaskPendingIntent(context: Context, taskId: Long, requestCode: Int): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            action = WidgetActionReceiver.ACTION_TOGGLE_TASK
            putExtra(WidgetActionReceiver.EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private data class MediumRowIds(
        val row: Int,
        val check: Int,
        val dot: Int,
        val title: Int,
        val meta: Int,
        val time: Int,
    )

    private data class LargeTaskRowIds(
        val row: Int,
        val check: Int,
        val dot: Int,
        val title: Int,
        val time: Int,
    )
}
