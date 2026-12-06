package com.cadence.planner.data

import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ActivityType
import com.cadence.planner.domain.BackupPayload
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.Priority
import com.cadence.planner.domain.ReminderPreset
import com.cadence.planner.domain.TaskReminder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Write-through repository backed by SQLite.
 * Every write persists to SQLite first, reloads immutable snapshots into StateFlows,
 * and notifies listeners (widgets + reminder scheduler).
 */
class AcademicRepository(
    private val db: CadenceDatabase,
    private val onDataMutated: () -> Unit = {},
) {
    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _sessions = MutableStateFlow<List<ClassSession>>(emptyList())
    val sessions: StateFlow<List<ClassSession>> = _sessions.asStateFlow()

    private val _tasks = MutableStateFlow<List<AcademicTask>>(emptyList())
    val tasks: StateFlow<List<AcademicTask>> = _tasks.asStateFlow()

    init {
        reloadSync()
    }

    @Synchronized
    fun reloadSync() {
        _courses.value = db.getAllCourses()
        _sessions.value = db.getAllClassSessions()
        _tasks.value = db.getAllTasks()
    }

    suspend fun saveCourse(course: Course, sessions: List<ClassSession>? = null): Long =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                val id = db.upsertCourse(course, sessions)
                reloadSync()
                onDataMutated()
                id
            }
        }

    suspend fun setCourseArchived(courseId: Long, archived: Boolean) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.setCourseArchived(courseId, archived)
                reloadSync()
                onDataMutated()
            }
        }

    suspend fun deleteCourse(courseId: Long) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.deleteCourse(courseId)
                reloadSync()
                onDataMutated()
            }
        }

    suspend fun saveClassSession(session: ClassSession): Long =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                val id = db.upsertClassSession(session)
                reloadSync()
                onDataMutated()
                id
            }
        }

    suspend fun deleteClassSession(sessionId: Long) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.deleteClassSession(sessionId)
                reloadSync()
                onDataMutated()
            }
        }

    suspend fun saveTask(task: AcademicTask): Long =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                val id = db.upsertTask(task)
                reloadSync()
                onDataMutated()
                id
            }
        }

    suspend fun duplicateTask(taskId: Long): Long? =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                val existing = db.getTaskById(taskId) ?: return@withContext null
                val copy = existing.copy(
                    id = 0L,
                    title = "${existing.title} (Copy)",
                    isCompleted = false,
                    completedAt = null,
                    createdAt = System.currentTimeMillis(),
                    reminders = existing.reminders.map { it.copy(id = 0L, taskId = 0L, isFired = false) },
                )
                val id = db.upsertTask(copy)
                reloadSync()
                onDataMutated()
                id
            }
        }

    suspend fun setTaskCompleted(taskId: Long, completed: Boolean) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.setTaskCompleted(taskId, completed)
                reloadSync()
                onDataMutated()
            }
        }

    /** Synchronous helper for BroadcastReceivers (widget tap-to-complete / notification action). */
    @Synchronized
    fun toggleTaskCompletedSync(taskId: Long): Boolean {
        val current = db.getTaskById(taskId) ?: return false
        val next = !current.isCompleted
        db.setTaskCompleted(taskId, next)
        reloadSync()
        onDataMutated()
        return next
    }

    @Synchronized
    fun completeTaskSync(taskId: Long) {
        db.setTaskCompleted(taskId, true)
        reloadSync()
        onDataMutated()
    }

    @Synchronized
    fun markReminderFiredSync(reminderId: Long) {
        db.markReminderFired(reminderId)
        reloadSync()
    }

    suspend fun deleteTask(taskId: Long) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.deleteTask(taskId)
                reloadSync()
                onDataMutated()
            }
        }

    suspend fun clearAll() =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.clearAll()
                reloadSync()
                onDataMutated()
            }
        }

    suspend fun buildBackupPayload(appVersion: String): BackupPayload =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                BackupPayload(
                    schemaVersion = 1,
                    exportedAtMillis = System.currentTimeMillis(),
                    appVersion = appVersion,
                    courses = db.getAllCourses(),
                    classSessions = db.getAllClassSessions(),
                    tasks = db.getAllTasks(),
                )
            }
        }

    suspend fun restoreBackup(payload: BackupPayload, replaceExisting: Boolean): ImportSummary =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                val summary = db.importData(
                    courses = payload.courses,
                    sessions = payload.classSessions,
                    tasks = payload.tasks,
                    replaceExisting = replaceExisting,
                )
                reloadSync()
                onDataMutated()
                summary
            }
        }

    /** Seeds a realistic university semester for demo / screenshots / quick exploration. */
    suspend fun seedDemoSemester(nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()) =
        withContext(Dispatchers.IO) {
            synchronized(this@AcademicRepository) {
                db.clearAll()
                val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
                val todayDay = today.dayOfWeek.value
                val nextDay = today.plusDays(1).dayOfWeek.value
                val thirdDay = today.plusDays(2).dayOfWeek.value

                fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
                    date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

                val csId = db.upsertCourse(
                    Course(
                        title = "Data Structures & Algorithms",
                        code = "CSE 2201",
                        instructor = "Dr. Farhana Rahman",
                        colorArgb = 0xFF2C4BA0L,
                        creditHours = 3.0,
                        notes = "Lab submissions due via portal before midnight. Bring laptop on lab days.",
                    ),
                    listOf(
                        ClassSession(courseId = 0, dayOfWeek = todayDay, startMinute = 9 * 60, endMinute = 10 * 60 + 30, room = "AB 402"),
                        ClassSession(courseId = 0, dayOfWeek = thirdDay, startMinute = 9 * 60, endMinute = 10 * 60 + 30, room = "AB 402"),
                    ),
                )

                val engId = db.upsertCourse(
                    Course(
                        title = "Academic Writing & Rhetoric",
                        code = "ENG 6102",
                        instructor = "Prof. Nadia Karim",
                        colorArgb = 0xFF0F766EL,
                        creditHours = 3.0,
                        notes = "APA 7th edition required for all essays.",
                    ),
                    listOf(
                        ClassSession(courseId = 0, dayOfWeek = todayDay, startMinute = 11 * 60, endMinute = 12 * 60 + 15, room = "H 210"),
                        ClassSession(courseId = 0, dayOfWeek = nextDay, startMinute = 11 * 60, endMinute = 12 * 60 + 15, room = "H 210"),
                    ),
                )

                val mathId = db.upsertCourse(
                    Course(
                        title = "Linear Algebra & Matrices",
                        code = "MAT 2104",
                        instructor = "Dr. Tanvir Hasan",
                        colorArgb = 0xFF6D4AA8L,
                        creditHours = 3.0,
                        notes = "Weekly problem sets count 15% of final grade.",
                    ),
                    listOf(
                        ClassSession(courseId = 0, dayOfWeek = todayDay, startMinute = 14 * 60, endMinute = 15 * 60 + 30, room = "SC 108"),
                        ClassSession(courseId = 0, dayOfWeek = thirdDay, startMinute = 14 * 60, endMinute = 15 * 60 + 30, room = "SC 108"),
                    ),
                )

                val dbId = db.upsertCourse(
                    Course(
                        title = "Database Systems",
                        code = "CSE 3105",
                        instructor = "Md. Saifullah",
                        colorArgb = 0xFFB4532AL,
                        creditHours = 3.0,
                        notes = "SQLite and normalization project due end of month.",
                    ),
                    listOf(
                        ClassSession(courseId = 0, dayOfWeek = nextDay, startMinute = 13 * 60 + 30, endMinute = 15 * 60, room = "Lab 3"),
                    ),
                )

                // Overdue task
                db.upsertTask(
                    AcademicTask(
                        courseId = mathId,
                        title = "Problem Set 4: Eigenvalues",
                        description = "Complete exercises 1 to 8 from Chapter 5.",
                        activityType = ActivityType.ASSIGNMENT,
                        dueEpochMillis = at(today.minusDays(1), 23, 59),
                        priority = Priority.URGENT,
                        personalNotes = "Review question 6 diagonalization step.",
                        reminders = listOf(TaskReminder(offsetMinutes = ReminderPreset.ONE_HOUR.offsetMinutes)),
                    ),
                )

                // Today's urgent quiz
                db.upsertTask(
                    AcademicTask(
                        courseId = csId,
                        title = "Graph Traversal Quiz",
                        description = "Covers BFS, DFS, Dijkstra, and topological sort.",
                        activityType = ActivityType.QUIZ,
                        dueEpochMillis = nowMillis + 3L * 60 * 60 * 1000L,
                        priority = Priority.HIGH,
                        personalNotes = "Review priority queue complexity.",
                        reminders = listOf(
                            TaskReminder(offsetMinutes = ReminderPreset.ONE_HOUR.offsetMinutes),
                            TaskReminder(offsetMinutes = ReminderPreset.TWELVE_HOURS.offsetMinutes),
                        ),
                    ),
                )

                // Tomorrow's assignment
                db.upsertTask(
                    AcademicTask(
                        courseId = engId,
                        title = "Literature Review Draft",
                        description = "1,500 word synthesis of 5 academic sources.",
                        activityType = ActivityType.ASSIGNMENT,
                        dueEpochMillis = at(today.plusDays(1), 18, 0),
                        priority = Priority.HIGH,
                        referenceLink = "https://owl.purdue.edu/owl/research_and_citation/apa_style/",
                        reminders = listOf(TaskReminder(offsetMinutes = ReminderPreset.ONE_DAY.offsetMinutes)),
                    ),
                )

                // Upcoming Midterm
                db.upsertTask(
                    AcademicTask(
                        courseId = dbId,
                        title = "Midterm Examination",
                        description = "ER diagrams, relational algebra, BCNF normalization, and SQL joins.",
                        activityType = ActivityType.MIDTERM,
                        dueEpochMillis = at(today.plusDays(4), 10, 0),
                        priority = Priority.URGENT,
                        personalNotes = "Room AB 301. Closed book, bring student ID.",
                        reminders = listOf(
                            TaskReminder(offsetMinutes = ReminderPreset.THREE_DAYS.offsetMinutes),
                            TaskReminder(offsetMinutes = ReminderPreset.ONE_DAY.offsetMinutes),
                            TaskReminder(offsetMinutes = ReminderPreset.ONE_HOUR.offsetMinutes),
                        ),
                    ),
                )

                // Presentation next week
                db.upsertTask(
                    AcademicTask(
                        courseId = csId,
                        title = "Algorithm Complexity Presentation",
                        description = "10 minute slide deck comparing Red Black and AVL trees.",
                        activityType = ActivityType.PRESENTATION,
                        dueEpochMillis = at(today.plusDays(6), 14, 0),
                        priority = Priority.MEDIUM,
                        reminders = listOf(TaskReminder(offsetMinutes = ReminderPreset.ONE_DAY.offsetMinutes)),
                    ),
                )

                // Completed tasks for realistic weekly progress
                db.upsertTask(
                    AcademicTask(
                        courseId = engId,
                        title = "Annotated Bibliography",
                        description = "5 sources with 150-word critical summaries.",
                        activityType = ActivityType.ASSIGNMENT,
                        dueEpochMillis = at(today.minusDays(2), 17, 0),
                        priority = Priority.MEDIUM,
                        isCompleted = true,
                        completedAt = at(today.minusDays(2), 15, 30),
                    ),
                )
                db.upsertTask(
                    AcademicTask(
                        courseId = dbId,
                        title = "SQL Joins Lab Sheet",
                        description = "Lab 3 queries exported as .sql.",
                        activityType = ActivityType.PROJECT,
                        dueEpochMillis = at(today.minusDays(1), 16, 0),
                        priority = Priority.LOW,
                        isCompleted = true,
                        completedAt = at(today.minusDays(1), 14, 15),
                    ),
                )

                reloadSync()
                onDataMutated()
            }
        }
}
