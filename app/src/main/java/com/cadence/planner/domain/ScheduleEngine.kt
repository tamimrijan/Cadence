package com.cadence.planner.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/**
 * Pure, side-effect-free scheduling, sorting, conflict detection, and statistics engine.
 * Zero Android imports so UI, background reminders, widgets, and JVM tests always agree.
 */
object ScheduleEngine {

    private val timeFormatter12 = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val dateShortFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val dateTimeShortFormatter = DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a", Locale.US)

    fun greeting(hourOfDay: Int, studentName: String = ""): String {
        val base = when (hourOfDay) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night study"
        }
        val trimmed = studentName.trim()
        return if (trimmed.isEmpty()) base else "$base, $trimmed"
    }

    fun isOverdue(task: AcademicTask, nowMillis: Long): Boolean =
        !task.isCompleted && task.dueEpochMillis < nowMillis

    /**
     * Intelligent sorting:
     * 1. Incomplete overdue tasks first (most urgent / earliest due first).
     * 2. Incomplete upcoming tasks by soonest due time, then higher priority.
     * 3. Completed tasks last, most recently completed first.
     */
    fun sortTasks(tasks: List<AcademicTask>, nowMillis: Long): List<AcademicTask> {
        return tasks.sortedWith(
            compareBy<AcademicTask> { it.isCompleted }
                .thenBy { task ->
                    when {
                        task.isCompleted -> 2
                        task.dueEpochMillis < nowMillis -> 0
                        else -> 1
                    }
                }
                .thenBy { task ->
                    if (task.isCompleted) -(task.completedAt ?: task.dueEpochMillis)
                    else task.dueEpochMillis
                }
                .thenByDescending { it.priority.weight }
                .thenBy { it.title.lowercase(Locale.US) },
        )
    }

    fun nearestIncompleteTask(tasks: List<AcademicTask>, nowMillis: Long): AcademicTask? {
        val incomplete = tasks.filter { !it.isCompleted }
        if (incomplete.isEmpty()) return null
        return sortTasks(incomplete, nowMillis).firstOrNull()
    }

    fun bucketFor(
        task: AcademicTask,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): DateBucket {
        if (task.isCompleted) return DateBucket.COMPLETED
        if (task.dueEpochMillis < nowMillis) return DateBucket.OVERDUE

        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val dueDate = Instant.ofEpochMilli(task.dueEpochMillis).atZone(zone).toLocalDate()
        val daysBetween = ChronoUnit.DAYS.between(today, dueDate)

        return when {
            daysBetween <= 0L -> DateBucket.TODAY
            daysBetween == 1L -> DateBucket.TOMORROW
            daysBetween in 2L..7L -> DateBucket.THIS_WEEK
            daysBetween in 8L..14L -> DateBucket.NEXT_WEEK
            else -> DateBucket.LATER
        }
    }

    fun filterTasks(
        tasks: List<AcademicTask>,
        filter: TaskFilter,
        courseId: Long? = null,
        activityType: ActivityType? = null,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<AcademicTask> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val filtered = tasks.filter { task ->
            if (courseId != null && task.courseId != courseId) return@filter false
            if (activityType != null && task.activityType != activityType) return@filter false

            val dueDate = Instant.ofEpochMilli(task.dueEpochMillis).atZone(zone).toLocalDate()
            val daysBetween = ChronoUnit.DAYS.between(today, dueDate)

            when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.TODAY -> !task.isCompleted && dueDate == today
                TaskFilter.TOMORROW -> !task.isCompleted && daysBetween == 1L
                TaskFilter.THIS_WEEK -> !task.isCompleted && daysBetween in 0L..7L
                TaskFilter.UPCOMING -> !task.isCompleted && task.dueEpochMillis >= nowMillis
                TaskFilter.OVERDUE -> isOverdue(task, nowMillis)
                TaskFilter.COMPLETED -> task.isCompleted
            }
        }
        return sortTasks(filtered, nowMillis)
    }

    fun groupByDateBucket(
        tasks: List<AcademicTask>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<Pair<DateBucket, List<AcademicTask>>> {
        val sorted = sortTasks(tasks, nowMillis)
        return sorted
            .groupBy { bucketFor(it, nowMillis, zone) }
            .entries
            .sortedBy { it.key.order }
            .map { it.key to it.value }
    }

    fun formatCountdown(dueMillis: Long, nowMillis: Long): String {
        val diffMillis = dueMillis - nowMillis
        val absMinutes = abs(diffMillis) / 60_000L
        val days = absMinutes / (24 * 60)
        val hours = (absMinutes % (24 * 60)) / 60
        val mins = absMinutes % 60

        val span = when {
            days > 0 -> if (hours > 0) "${days}d ${hours}h" else "${days}d"
            hours > 0 -> if (mins > 0) "${hours}h ${mins}m" else "${hours}h"
            mins > 0 -> "${mins}m"
            else -> "now"
        }

        return when {
            diffMillis < -60_000L -> "Overdue by $span"
            diffMillis < 0L -> "Just overdue"
            absMinutes == 0L -> "Due now"
            else -> "In $span"
        }
    }

    fun formatMinutesOfDay(minuteOfDay: Int): String {
        val clamped = minuteOfDay.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val minute = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "$hour12:${minute.toString().padStart(2, '0')} $amPm"
    }

    fun formatSessionRange(session: ClassSession): String =
        "${formatMinutesOfDay(session.startMinute)} to ${formatMinutesOfDay(session.endMinute)}"

    fun formatDueShort(dueMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val zdt = Instant.ofEpochMilli(dueMillis).atZone(zone)
        return zdt.format(dateTimeShortFormatter)
    }

    fun formatDateShort(date: LocalDate): String = date.format(dateShortFormatter)

    fun formatTime(dueMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(dueMillis).atZone(zone).format(timeFormatter12)

    fun shortDayName(dayOfWeek: Int): String =
        DayOfWeek.of(dayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.SHORT, Locale.US)

    fun fullDayName(dayOfWeek: Int): String =
        DayOfWeek.of(dayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.FULL, Locale.US)

    fun orderedDaysOfWeek(firstDayOfWeek: Int): List<DayOfWeek> {
        val start = DayOfWeek.of(firstDayOfWeek.coerceIn(1, 7))
        return (0 until 7).map { start.plus(it.toLong()) }
    }

    fun sessionsForDay(
        sessions: List<ClassSession>,
        dayOfWeek: Int,
        activeCourseIds: Set<Long>? = null,
    ): List<ClassSession> {
        return sessions
            .filter { it.dayOfWeek == dayOfWeek && (activeCourseIds == null || it.courseId in activeCourseIds) }
            .sortedWith(compareBy<ClassSession> { it.startMinute }.thenBy { it.endMinute })
    }

    /**
     * Detects overlapping class sessions on the same weekday.
     * Two sessions overlap when startA < endB && startB < endA.
     */
    fun detectConflicts(
        sessions: List<ClassSession>,
        activeCourseIds: Set<Long>? = null,
    ): List<ScheduleConflict> {
        val filtered = if (activeCourseIds == null) sessions else sessions.filter { it.courseId in activeCourseIds }
        val conflicts = mutableListOf<ScheduleConflict>()
        filtered.groupBy { it.dayOfWeek }.forEach { (day, daySessions) ->
            val sorted = daySessions.sortedWith(compareBy<ClassSession> { it.startMinute }.thenBy { it.endMinute })
            for (i in sorted.indices) {
                for (j in i + 1 until sorted.size) {
                    val a = sorted[i]
                    val b = sorted[j]
                    if (b.startMinute < a.endMinute) {
                        conflicts += ScheduleConflict(day, a, b)
                    } else {
                        break
                    }
                }
            }
        }
        return conflicts
    }

    /** Finds an ongoing class right now or the next upcoming recurring class within the next 7 days. */
    fun findNextClass(
        sessions: List<ClassSession>,
        coursesById: Map<Long, Course>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): NextClassInfo? {
        val activeSessions = sessions.filter { coursesById[it.courseId]?.isArchived == false }
        if (activeSessions.isEmpty()) return null

        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zone)
        val todayIso = zdt.dayOfWeek.value
        val nowMinute = zdt.hour * 60 + zdt.minute

        var best: NextClassInfo? = null
        for (dayOffset in 0..7) {
            val checkDay = ((todayIso - 1 + dayOffset) % 7) + 1
            val daySessions = sessionsForDay(activeSessions, checkDay)
            for (session in daySessions) {
                val course = coursesById[session.courseId] ?: continue
                if (dayOffset == 0 && nowMinute in session.startMinute until session.endMinute) {
                    return NextClassInfo(
                        session = session,
                        course = course,
                        startsInMinutes = 0L,
                        isOngoing = true,
                    )
                }
                val deltaMinutes = dayOffset * 1440L + (session.startMinute - nowMinute)
                if (deltaMinutes > 0L) {
                    val candidate = NextClassInfo(
                        session = session,
                        course = course,
                        startsInMinutes = deltaMinutes,
                        isOngoing = false,
                    )
                    if (best == null || candidate.startsInMinutes < best.startsInMinutes) {
                        best = candidate
                    }
                }
            }
        }
        return best
    }

    fun tasksOnDate(
        tasks: List<AcademicTask>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<AcademicTask> {
        return tasks
            .filter { Instant.ofEpochMilli(it.dueEpochMillis).atZone(zone).toLocalDate() == date }
            .sortedWith(compareBy<AcademicTask> { it.isCompleted }.thenBy { it.dueEpochMillis })
    }

    fun computeStats(
        courses: List<Course>,
        tasks: List<AcademicTask>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): AcademicStats {
        val activeCourses = courses.filter { !it.isArchived }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val weekStart = today.minusDays(6)
        val weekEnd = today.plusDays(1)

        val pending = tasks.filter { !it.isCompleted }
        val completed = tasks.filter { it.isCompleted }
        val overdue = pending.count { it.dueEpochMillis < nowMillis }
        val upcomingQuizzes = pending.count { it.activityType == ActivityType.QUIZ || it.activityType == ActivityType.CLASS_TEST }
        val upcomingExams = pending.count { it.activityType == ActivityType.MIDTERM || it.activityType == ActivityType.FINAL_EXAM }

        val weekTasks = tasks.filter { task ->
            val d = Instant.ofEpochMilli(task.dueEpochMillis).atZone(zone).toLocalDate()
            !d.isBefore(weekStart) && d.isBefore(weekEnd)
        }
        val weeklyCompleted = weekTasks.count { it.isCompleted }

        val distribution = activeCourses.map { course ->
            val courseTasks = tasks.filter { it.courseId == course.id }
            CourseTaskDistribution(
                courseId = course.id,
                courseCode = course.code,
                courseTitle = course.title,
                colorArgb = course.colorArgb,
                pendingCount = courseTasks.count { !it.isCompleted },
                completedCount = courseTasks.count { it.isCompleted },
            )
        }.sortedByDescending { it.pendingCount + it.completedCount }

        return AcademicStats(
            totalCourses = courses.size,
            activeCourses = activeCourses.size,
            pendingTasks = pending.size,
            completedTasks = completed.size,
            upcomingQuizzes = upcomingQuizzes,
            upcomingExams = upcomingExams,
            overdueTasks = overdue,
            weeklyCompleted = weeklyCompleted,
            weeklyTotal = weekTasks.size,
            courseDistribution = distribution,
        )
    }

    fun search(
        query: String,
        courses: List<Course>,
        tasks: List<AcademicTask>,
        nowMillis: Long,
    ): SearchResults {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return SearchResults(emptyList(), emptyList())

        val matchedCourses = courses.filter { c ->
            c.title.lowercase(Locale.US).contains(q) ||
                c.code.lowercase(Locale.US).contains(q) ||
                c.instructor.lowercase(Locale.US).contains(q) ||
                c.notes.lowercase(Locale.US).contains(q)
        }
        val matchedCourseIds = matchedCourses.map { it.id }.toSet()

        val matchedTasks = sortTasks(
            tasks.filter { t ->
                t.title.lowercase(Locale.US).contains(q) ||
                    t.description.lowercase(Locale.US).contains(q) ||
                    t.personalNotes.lowercase(Locale.US).contains(q) ||
                    t.activityType.label.lowercase(Locale.US).contains(q) ||
                    (t.courseId != null && t.courseId in matchedCourseIds)
            },
            nowMillis,
        )
        return SearchResults(matchedCourses, matchedTasks)
    }
}
