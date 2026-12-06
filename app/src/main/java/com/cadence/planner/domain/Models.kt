package com.cadence.planner.domain

import java.time.DayOfWeek

enum class ActivityType(val label: String, val shortLabel: String) {
    ASSIGNMENT("Assignment", "Assign"),
    QUIZ("Quiz", "Quiz"),
    MIDTERM("Midterm Exam", "Midterm"),
    FINAL_EXAM("Final Exam", "Final"),
    PRESENTATION("Presentation", "Present"),
    PROJECT("Project", "Project"),
    CLASS_TEST("Class Test", "Test"),
    READING("Reading", "Read"),
    OTHER("Other", "Other"),
    ;

    val isExamLike: Boolean
        get() = this == QUIZ || this == MIDTERM || this == FINAL_EXAM || this == CLASS_TEST

    companion object {
        fun fromName(name: String?): ActivityType =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class Priority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    URGENT("Urgent", 4),
    ;

    companion object {
        fun fromName(name: String?): Priority =
            entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    THIS_WEEK("This Week"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
}

enum class DateBucket(val label: String, val order: Int) {
    OVERDUE("Overdue", 0),
    TODAY("Today", 1),
    TOMORROW("Tomorrow", 2),
    THIS_WEEK("This Week", 3),
    NEXT_WEEK("Next Week", 4),
    LATER("Later", 5),
    COMPLETED("Completed", 6),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class WidgetStyle(val label: String) {
    DETAILED("Detailed"),
    COMPACT("Compact"),
    ;

    companion object {
        fun fromName(name: String?): WidgetStyle =
            entries.firstOrNull { it.name == name } ?: DETAILED
    }
}

/** Standard reminder lead times in minutes. */
enum class ReminderPreset(val label: String, val offsetMinutes: Long) {
    ONE_WEEK("1 week before", 7L * 24 * 60),
    THREE_DAYS("3 days before", 3L * 24 * 60),
    ONE_DAY("1 day before", 24L * 60),
    TWELVE_HOURS("12 hours before", 12L * 60),
    ONE_HOUR("1 hour before", 60L),
    ;

    companion object {
        fun labelFor(offsetMinutes: Long): String {
            entries.firstOrNull { it.offsetMinutes == offsetMinutes }?.let { return it.label }
            return when {
                offsetMinutes <= 0L -> "At due time"
                offsetMinutes % (24 * 60) == 0L -> "${offsetMinutes / (24 * 60)} days before"
                offsetMinutes % 60 == 0L -> "${offsetMinutes / 60} hours before"
                else -> "$offsetMinutes min before"
            }
        }
    }
}

data class Course(
    val id: Long = 0L,
    val title: String,
    val code: String,
    val instructor: String = "",
    val colorArgb: Long = 0xFF006A65L,
    val creditHours: Double? = null,
    val notes: String = "",
    val isArchived: Boolean = false,
    val createdAt: Long = 0L,
)

data class ClassSession(
    val id: Long = 0L,
    val courseId: Long,
    /** ISO-8601 day of week: 1 = Monday .. 7 = Sunday. */
    val dayOfWeek: Int,
    /** Minutes from midnight (0..1439). */
    val startMinute: Int,
    /** Minutes from midnight (1..1440), strictly greater than startMinute. */
    val endMinute: Int,
    val room: String = "",
    val notes: String = "",
) {
    val isoDay: DayOfWeek get() = DayOfWeek.of(dayOfWeek.coerceIn(1, 7))
}

data class TaskReminder(
    val id: Long = 0L,
    val taskId: Long = 0L,
    val offsetMinutes: Long = 60L,
    /** Optional absolute trigger timestamp in epoch millis for custom reminders. */
    val customTriggerMillis: Long? = null,
    val isFired: Boolean = false,
) {
    fun triggerMillis(taskDueMillis: Long): Long =
        customTriggerMillis ?: (taskDueMillis - offsetMinutes * 60_000L)
}

data class AcademicTask(
    val id: Long = 0L,
    val courseId: Long? = null,
    val title: String,
    val description: String = "",
    val activityType: ActivityType = ActivityType.ASSIGNMENT,
    val dueEpochMillis: Long,
    val priority: Priority = Priority.MEDIUM,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val referenceLink: String = "",
    val personalNotes: String = "",
    val createdAt: Long = 0L,
    val reminders: List<TaskReminder> = emptyList(),
)

data class AppSettings(
    val studentName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    /** ISO day of week: 1=Monday, 6=Saturday, 7=Sunday. */
    val firstDayOfWeek: Int = DayOfWeek.SUNDAY.value,
    val defaultReminderMinutes: Long = ReminderPreset.ONE_DAY.offsetMinutes,
    val widgetStyle: WidgetStyle = WidgetStyle.DETAILED,
    val widgetShowCompleted: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val hasRequestedNotifications: Boolean = false,
    val notificationBannerDismissed: Boolean = false,
)

data class PermissionStatus(
    val canPostNotifications: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
)

data class ScheduleConflict(
    val dayOfWeek: Int,
    val first: ClassSession,
    val second: ClassSession,
)

data class CourseTaskDistribution(
    val courseId: Long,
    val courseCode: String,
    val courseTitle: String,
    val colorArgb: Long,
    val pendingCount: Int,
    val completedCount: Int,
)

data class AcademicStats(
    val totalCourses: Int,
    val activeCourses: Int,
    val pendingTasks: Int,
    val completedTasks: Int,
    val upcomingQuizzes: Int,
    val upcomingExams: Int,
    val overdueTasks: Int,
    val weeklyCompleted: Int,
    val weeklyTotal: Int,
    val courseDistribution: List<CourseTaskDistribution>,
) {
    val weeklyCompletionRatio: Float
        get() = if (weeklyTotal <= 0) 0f else (weeklyCompleted.toFloat() / weeklyTotal).coerceIn(0f, 1f)
}

data class NextClassInfo(
    val session: ClassSession,
    val course: Course,
    val startsInMinutes: Long,
    val isOngoing: Boolean,
)

data class SearchResults(
    val courses: List<Course>,
    val tasks: List<AcademicTask>,
)

data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long,
    val appVersion: String,
    val courses: List<Course>,
    val classSessions: List<ClassSession>,
    val tasks: List<AcademicTask>,
    val settings: AppSettings? = null,
)
