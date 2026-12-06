package com.cadence.planner.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ActivityType
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.Priority
import com.cadence.planner.domain.TaskReminder

class CadenceDatabase(
    context: Context,
    dbName: String = DATABASE_NAME,
) : SQLiteOpenHelper(context, dbName, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE courses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                code TEXT NOT NULL,
                instructor TEXT NOT NULL DEFAULT '',
                color_argb INTEGER NOT NULL,
                credit_hours REAL,
                notes TEXT NOT NULL DEFAULT '',
                is_archived INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE class_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                course_id INTEGER NOT NULL,
                day_of_week INTEGER NOT NULL,
                start_minute INTEGER NOT NULL,
                end_minute INTEGER NOT NULL,
                room TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                FOREIGN KEY(course_id) REFERENCES courses(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE academic_tasks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                course_id INTEGER,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                activity_type TEXT NOT NULL,
                due_epoch_millis INTEGER NOT NULL,
                priority TEXT NOT NULL,
                is_completed INTEGER NOT NULL DEFAULT 0,
                completed_at INTEGER,
                reference_link TEXT NOT NULL DEFAULT '',
                personal_notes TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(course_id) REFERENCES courses(id) ON DELETE SET NULL
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE task_reminders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                task_id INTEGER NOT NULL,
                offset_minutes INTEGER NOT NULL,
                custom_trigger_millis INTEGER,
                is_fired INTEGER NOT NULL DEFAULT 0,
                FOREIGN KEY(task_id) REFERENCES academic_tasks(id) ON DELETE CASCADE
            )
            """.trimIndent(),
        )

        db.execSQL("CREATE INDEX idx_sessions_course ON class_sessions(course_id)")
        db.execSQL("CREATE INDEX idx_sessions_day ON class_sessions(day_of_week)")
        db.execSQL("CREATE INDEX idx_tasks_due ON academic_tasks(due_epoch_millis)")
        db.execSQL("CREATE INDEX idx_tasks_course ON academic_tasks(course_id)")
        db.execSQL("CREATE INDEX idx_tasks_completed ON academic_tasks(is_completed)")
        db.execSQL("CREATE INDEX idx_reminders_task ON task_reminders(task_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema v1 is the initial release. Future migrations will alter tables in-place here.
    }

    private inline fun <T> SQLiteDatabase.inTx(block: (SQLiteDatabase) -> T): T {
        beginTransaction()
        try {
            val result = block(this)
            setTransactionSuccessful()
            return result
        } finally {
            endTransaction()
        }
    }

    // --- Courses ---

    fun getAllCourses(): List<Course> {
        val list = mutableListOf<Course>()
        readableDatabase.rawQuery(
            """
            SELECT id, title, code, instructor, color_argb, credit_hours, notes, is_archived, created_at
            FROM courses
            ORDER BY is_archived ASC, code ASC, title ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list += Course(
                    id = c.getLong(0),
                    title = c.getString(1),
                    code = c.getString(2),
                    instructor = c.getString(3),
                    colorArgb = c.getLong(4),
                    creditHours = if (c.isNull(5)) null else c.getDouble(5),
                    notes = c.getString(6),
                    isArchived = c.getInt(7) != 0,
                    createdAt = c.getLong(8),
                )
            }
        }
        return list
    }

    fun upsertCourse(course: Course, sessions: List<ClassSession>? = null): Long {
        return writableDatabase.inTx { db ->
            val values = ContentValues().apply {
                put("title", course.title.trim())
                put("code", course.code.trim())
                put("instructor", course.instructor.trim())
                put("color_argb", course.colorArgb)
                if (course.creditHours != null) put("credit_hours", course.creditHours) else putNull("credit_hours")
                put("notes", course.notes.trim())
                put("is_archived", if (course.isArchived) 1 else 0)
                put("created_at", if (course.createdAt > 0L) course.createdAt else System.currentTimeMillis())
            }
            val courseId = if (course.id > 0L) {
                val updated = db.update("courses", values, "id = ?", arrayOf(course.id.toString()))
                if (updated > 0) course.id else db.insertOrThrow("courses", null, values)
            } else {
                db.insertOrThrow("courses", null, values)
            }

            if (sessions != null) {
                db.delete("class_sessions", "course_id = ?", arrayOf(courseId.toString()))
                for (session in sessions) {
                    val sv = ContentValues().apply {
                        put("course_id", courseId)
                        put("day_of_week", session.dayOfWeek)
                        put("start_minute", session.startMinute)
                        put("end_minute", session.endMinute)
                        put("room", session.room.trim())
                        put("notes", session.notes.trim())
                    }
                    db.insertOrThrow("class_sessions", null, sv)
                }
            }
            courseId
        }
    }

    fun setCourseArchived(courseId: Long, archived: Boolean) {
        writableDatabase.inTx { db ->
            val cv = ContentValues().apply { put("is_archived", if (archived) 1 else 0) }
            db.update("courses", cv, "id = ?", arrayOf(courseId.toString()))
        }
    }

    fun deleteCourse(courseId: Long) {
        writableDatabase.inTx { db ->
            db.delete("courses", "id = ?", arrayOf(courseId.toString()))
        }
    }

    // --- Class Sessions ---

    fun getAllClassSessions(): List<ClassSession> {
        val list = mutableListOf<ClassSession>()
        readableDatabase.rawQuery(
            """
            SELECT id, course_id, day_of_week, start_minute, end_minute, room, notes
            FROM class_sessions
            ORDER BY day_of_week ASC, start_minute ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                list += ClassSession(
                    id = c.getLong(0),
                    courseId = c.getLong(1),
                    dayOfWeek = c.getInt(2),
                    startMinute = c.getInt(3),
                    endMinute = c.getInt(4),
                    room = c.getString(5),
                    notes = c.getString(6),
                )
            }
        }
        return list
    }

    fun upsertClassSession(session: ClassSession): Long {
        return writableDatabase.inTx { db ->
            val values = ContentValues().apply {
                put("course_id", session.courseId)
                put("day_of_week", session.dayOfWeek)
                put("start_minute", session.startMinute)
                put("end_minute", session.endMinute)
                put("room", session.room.trim())
                put("notes", session.notes.trim())
            }
            if (session.id > 0L) {
                val updated = db.update("class_sessions", values, "id = ?", arrayOf(session.id.toString()))
                if (updated > 0) session.id else db.insertOrThrow("class_sessions", null, values)
            } else {
                db.insertOrThrow("class_sessions", null, values)
            }
        }
    }

    fun deleteClassSession(sessionId: Long) {
        writableDatabase.inTx { db ->
            db.delete("class_sessions", "id = ?", arrayOf(sessionId.toString()))
        }
    }

    // --- Academic Tasks & Reminders ---

    fun getAllTasks(): List<AcademicTask> {
        val remindersByTask = mutableMapOf<Long, MutableList<TaskReminder>>()
        readableDatabase.rawQuery(
            """
            SELECT id, task_id, offset_minutes, custom_trigger_millis, is_fired
            FROM task_reminders
            ORDER BY offset_minutes DESC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val r = TaskReminder(
                    id = c.getLong(0),
                    taskId = c.getLong(1),
                    offsetMinutes = c.getLong(2),
                    customTriggerMillis = if (c.isNull(3)) null else c.getLong(3),
                    isFired = c.getInt(4) != 0,
                )
                remindersByTask.getOrPut(r.taskId) { mutableListOf() }.add(r)
            }
        }

        val list = mutableListOf<AcademicTask>()
        readableDatabase.rawQuery(
            """
            SELECT id, course_id, title, description, activity_type, due_epoch_millis,
                   priority, is_completed, completed_at, reference_link, personal_notes, created_at
            FROM academic_tasks
            ORDER BY is_completed ASC, due_epoch_millis ASC
            """.trimIndent(),
            null,
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                list += AcademicTask(
                    id = id,
                    courseId = if (c.isNull(1)) null else c.getLong(1),
                    title = c.getString(2),
                    description = c.getString(3),
                    activityType = ActivityType.fromName(c.getString(4)),
                    dueEpochMillis = c.getLong(5),
                    priority = Priority.fromName(c.getString(6)),
                    isCompleted = c.getInt(7) != 0,
                    completedAt = if (c.isNull(8)) null else c.getLong(8),
                    referenceLink = c.getString(9),
                    personalNotes = c.getString(10),
                    createdAt = c.getLong(11),
                    reminders = remindersByTask[id].orEmpty(),
                )
            }
        }
        return list
    }

    fun getTaskById(taskId: Long): AcademicTask? = getAllTasks().firstOrNull { it.id == taskId }

    fun upsertTask(task: AcademicTask): Long {
        return writableDatabase.inTx { db ->
            val values = ContentValues().apply {
                if (task.courseId != null) put("course_id", task.courseId) else putNull("course_id")
                put("title", task.title.trim())
                put("description", task.description.trim())
                put("activity_type", task.activityType.name)
                put("due_epoch_millis", task.dueEpochMillis)
                put("priority", task.priority.name)
                put("is_completed", if (task.isCompleted) 1 else 0)
                if (task.completedAt != null) put("completed_at", task.completedAt) else putNull("completed_at")
                put("reference_link", task.referenceLink.trim())
                put("personal_notes", task.personalNotes.trim())
                put("created_at", if (task.createdAt > 0L) task.createdAt else System.currentTimeMillis())
            }
            val taskId = if (task.id > 0L) {
                val updated = db.update("academic_tasks", values, "id = ?", arrayOf(task.id.toString()))
                if (updated > 0) task.id else db.insertOrThrow("academic_tasks", null, values)
            } else {
                db.insertOrThrow("academic_tasks", null, values)
            }

            db.delete("task_reminders", "task_id = ?", arrayOf(taskId.toString()))
            for (r in task.reminders) {
                val rv = ContentValues().apply {
                    put("task_id", taskId)
                    put("offset_minutes", r.offsetMinutes)
                    if (r.customTriggerMillis != null) {
                        put("custom_trigger_millis", r.customTriggerMillis)
                    } else {
                        putNull("custom_trigger_millis")
                    }
                    put("is_fired", if (r.isFired) 1 else 0)
                }
                db.insertOrThrow("task_reminders", null, rv)
            }
            taskId
        }
    }

    fun setTaskCompleted(taskId: Long, completed: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        writableDatabase.inTx { db ->
            val cv = ContentValues().apply {
                put("is_completed", if (completed) 1 else 0)
                if (completed) put("completed_at", nowMillis) else putNull("completed_at")
            }
            db.update("academic_tasks", cv, "id = ?", arrayOf(taskId.toString()))
        }
    }

    fun markReminderFired(reminderId: Long) {
        writableDatabase.inTx { db ->
            val cv = ContentValues().apply { put("is_fired", 1) }
            db.update("task_reminders", cv, "id = ?", arrayOf(reminderId.toString()))
        }
    }

    fun deleteTask(taskId: Long) {
        writableDatabase.inTx { db ->
            db.delete("academic_tasks", "id = ?", arrayOf(taskId.toString()))
        }
    }

    fun clearAll() {
        writableDatabase.inTx { db ->
            db.delete("task_reminders", null, null)
            db.delete("academic_tasks", null, null)
            db.delete("class_sessions", null, null)
            db.delete("courses", null, null)
        }
    }

    /**
     * Imports courses, sessions, and tasks atomically.
     * In merge mode, skips duplicates matched by natural keys (course code+title, session slot, task title+due).
     */
    fun importData(
        courses: List<Course>,
        sessions: List<ClassSession>,
        tasks: List<AcademicTask>,
        replaceExisting: Boolean,
    ): ImportSummary {
        var addedCourses = 0
        var addedSessions = 0
        var addedTasks = 0

        writableDatabase.inTx { db ->
            if (replaceExisting) {
                db.delete("task_reminders", null, null)
                db.delete("academic_tasks", null, null)
                db.delete("class_sessions", null, null)
                db.delete("courses", null, null)
            }

            val existingCourses = getAllCoursesInternal(db)
            val existingCourseByKey = existingCourses.associateBy {
                "${it.code.trim().lowercase()}|${it.title.trim().lowercase()}"
            }.toMutableMap()

            val oldToNewCourseId = mutableMapOf<Long, Long>()
            for (course in courses) {
                val key = "${course.code.trim().lowercase()}|${course.title.trim().lowercase()}"
                val existing = existingCourseByKey[key]
                val targetId = if (!replaceExisting && existing != null) {
                    existing.id
                } else {
                    val cv = ContentValues().apply {
                        put("title", course.title.trim())
                        put("code", course.code.trim())
                        put("instructor", course.instructor.trim())
                        put("color_argb", course.colorArgb)
                        if (course.creditHours != null) put("credit_hours", course.creditHours) else putNull("credit_hours")
                        put("notes", course.notes.trim())
                        put("is_archived", if (course.isArchived) 1 else 0)
                        put("created_at", if (course.createdAt > 0L) course.createdAt else System.currentTimeMillis())
                    }
                    val newId = db.insertOrThrow("courses", null, cv)
                    addedCourses++
                    existingCourseByKey[key] = course.copy(id = newId)
                    newId
                }
                if (course.id > 0L) oldToNewCourseId[course.id] = targetId
            }

            val existingSessions = getAllSessionsInternal(db).map {
                "${it.courseId}|${it.dayOfWeek}|${it.startMinute}|${it.endMinute}"
            }.toMutableSet()

            for (session in sessions) {
                val mappedCourseId = oldToNewCourseId[session.courseId] ?: continue
                val key = "$mappedCourseId|${session.dayOfWeek}|${session.startMinute}|${session.endMinute}"
                if (!replaceExisting && key in existingSessions) continue
                val sv = ContentValues().apply {
                    put("course_id", mappedCourseId)
                    put("day_of_week", session.dayOfWeek)
                    put("start_minute", session.startMinute)
                    put("end_minute", session.endMinute)
                    put("room", session.room.trim())
                    put("notes", session.notes.trim())
                }
                db.insertOrThrow("class_sessions", null, sv)
                existingSessions += key
                addedSessions++
            }

            val existingTasks = getAllTaskKeysInternal(db).toMutableSet()
            for (task in tasks) {
                val mappedCourseId = task.courseId?.let { oldToNewCourseId[it] }
                val key = "${mappedCourseId ?: -1}|${task.title.trim().lowercase()}|${task.dueEpochMillis}"
                if (!replaceExisting && key in existingTasks) continue
                val tv = ContentValues().apply {
                    if (mappedCourseId != null) put("course_id", mappedCourseId) else putNull("course_id")
                    put("title", task.title.trim())
                    put("description", task.description.trim())
                    put("activity_type", task.activityType.name)
                    put("due_epoch_millis", task.dueEpochMillis)
                    put("priority", task.priority.name)
                    put("is_completed", if (task.isCompleted) 1 else 0)
                    if (task.completedAt != null) put("completed_at", task.completedAt) else putNull("completed_at")
                    put("reference_link", task.referenceLink.trim())
                    put("personal_notes", task.personalNotes.trim())
                    put("created_at", if (task.createdAt > 0L) task.createdAt else System.currentTimeMillis())
                }
                val newTaskId = db.insertOrThrow("academic_tasks", null, tv)
                for (r in task.reminders) {
                    val rv = ContentValues().apply {
                        put("task_id", newTaskId)
                        put("offset_minutes", r.offsetMinutes)
                        if (r.customTriggerMillis != null) {
                            put("custom_trigger_millis", r.customTriggerMillis)
                        } else {
                            putNull("custom_trigger_millis")
                        }
                        put("is_fired", if (r.isFired) 1 else 0)
                    }
                    db.insertOrThrow("task_reminders", null, rv)
                }
                existingTasks += key
                addedTasks++
            }
        }
        return ImportSummary(addedCourses, addedSessions, addedTasks)
    }

    private fun getAllCoursesInternal(db: SQLiteDatabase): List<Course> {
        val list = mutableListOf<Course>()
        db.rawQuery("SELECT id, title, code, instructor, color_argb, credit_hours, notes, is_archived, created_at FROM courses", null).use { c ->
            while (c.moveToNext()) {
                list += Course(
                    id = c.getLong(0),
                    title = c.getString(1),
                    code = c.getString(2),
                    instructor = c.getString(3),
                    colorArgb = c.getLong(4),
                    creditHours = if (c.isNull(5)) null else c.getDouble(5),
                    notes = c.getString(6),
                    isArchived = c.getInt(7) != 0,
                    createdAt = c.getLong(8),
                )
            }
        }
        return list
    }

    private fun getAllSessionsInternal(db: SQLiteDatabase): List<ClassSession> {
        val list = mutableListOf<ClassSession>()
        db.rawQuery("SELECT id, course_id, day_of_week, start_minute, end_minute, room, notes FROM class_sessions", null).use { c ->
            while (c.moveToNext()) {
                list += ClassSession(
                    id = c.getLong(0),
                    courseId = c.getLong(1),
                    dayOfWeek = c.getInt(2),
                    startMinute = c.getInt(3),
                    endMinute = c.getInt(4),
                    room = c.getString(5),
                    notes = c.getString(6),
                )
            }
        }
        return list
    }

    private fun getAllTaskKeysInternal(db: SQLiteDatabase): List<String> {
        val list = mutableListOf<String>()
        db.rawQuery("SELECT course_id, title, due_epoch_millis FROM academic_tasks", null).use { c ->
            while (c.moveToNext()) {
                val cid = if (c.isNull(0)) -1L else c.getLong(0)
                list += "$cid|${c.getString(1).trim().lowercase()}|${c.getLong(2)}"
            }
        }
        return list
    }

    companion object {
        const val DATABASE_NAME = "cadence_planner.db"
        const val DATABASE_VERSION = 1
    }
}

data class ImportSummary(
    val coursesAdded: Int,
    val sessionsAdded: Int,
    val tasksAdded: Int,
)
