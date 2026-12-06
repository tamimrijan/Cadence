package com.cadence.planner.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.planner.BuildConfig
import com.cadence.planner.CadenceApp
import com.cadence.planner.domain.AcademicStats
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.BackupCodec
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.NextClassInfo
import com.cadence.planner.domain.PermissionStatus
import com.cadence.planner.domain.ScheduleConflict
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.notifications.ReminderScheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.ZoneId

data class CadenceUiState(
    val courses: List<Course> = emptyList(),
    val sessions: List<ClassSession> = emptyList(),
    val tasks: List<AcademicTask> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val permissions: PermissionStatus = PermissionStatus(),
    val nowMillis: Long = System.currentTimeMillis(),
    val coursesById: Map<Long, Course> = emptyMap(),
    val nextTask: AcademicTask? = null,
    val nextClass: NextClassInfo? = null,
    val conflicts: List<ScheduleConflict> = emptyList(),
    val stats: AcademicStats = AcademicStats(0, 0, 0, 0, 0, 0, 0, 0, 0, emptyList()),
)

class CadenceViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CadenceApp
    private val repo = app.academicRepository
    private val settingsRepo = app.settingsRepository

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages: Flow<String> = _messages.receiveAsFlow()

    private val _permissions = MutableStateFlow(readPermissions())

    private val clockTicker: Flow<Long> = flow {
        while (currentCoroutineContext().isActive) {
            emit(System.currentTimeMillis())
            delay(60_000L)
        }
    }

    private fun readPermissions(): PermissionStatus = PermissionStatus(
        canPostNotifications = ReminderScheduler.canPostNotifications(app),
        canScheduleExactAlarms = ReminderScheduler.canScheduleExactAlarms(app),
    )

    fun refreshPermissions() {
        val previous = _permissions.value
        val current = readPermissions()
        _permissions.value = current
        if ((!previous.canPostNotifications && current.canPostNotifications) ||
            (!previous.canScheduleExactAlarms && current.canScheduleExactAlarms)
        ) {
            app.syncBackgroundHooks()
        }
        if (current.canPostNotifications && settingsRepo.settings.value.notificationBannerDismissed) {
            settingsRepo.update { it.copy(notificationBannerDismissed = false) }
        }
    }

    val uiState: StateFlow<CadenceUiState> = combine(
        combine(repo.courses, repo.sessions, repo.tasks) { c, s, t -> Triple(c, s, t) },
        settingsRepo.settings,
        _permissions,
        clockTicker,
    ) { (courses, sessions, tasks), settings, permissions, now ->
        val coursesById = courses.associateBy { it.id }
        val activeIds = courses.filter { !it.isArchived }.map { it.id }.toSet()
        val zone = ZoneId.systemDefault()
        CadenceUiState(
            courses = courses,
            sessions = sessions,
            tasks = tasks,
            settings = settings,
            permissions = permissions,
            nowMillis = now,
            coursesById = coursesById,
            nextTask = ScheduleEngine.nearestIncompleteTask(tasks, now),
            nextClass = ScheduleEngine.findNextClass(sessions, coursesById, now, zone),
            conflicts = ScheduleEngine.detectConflicts(sessions, activeIds),
            stats = ScheduleEngine.computeStats(courses, tasks, now, zone),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CadenceUiState(
            courses = repo.courses.value,
            sessions = repo.sessions.value,
            tasks = repo.tasks.value,
            settings = settingsRepo.settings.value,
            permissions = _permissions.value,
        ),
    )

    fun saveCourse(course: Course, sessions: List<ClassSession>? = null) {
        viewModelScope.launch {
            repo.saveCourse(course, sessions)
            _messages.trySend(if (course.id > 0L) "Course updated" else "Course added")
        }
    }

    fun setCourseArchived(courseId: Long, archived: Boolean) {
        viewModelScope.launch {
            repo.setCourseArchived(courseId, archived)
            _messages.trySend(if (archived) "Course archived" else "Course restored")
        }
    }

    fun deleteCourse(courseId: Long) {
        viewModelScope.launch {
            repo.deleteCourse(courseId)
            _messages.trySend("Course deleted")
        }
    }

    fun saveClassSessions(sessions: List<ClassSession>) {
        viewModelScope.launch {
            sessions.forEach { repo.saveClassSession(it) }
            _messages.trySend(if (sessions.size == 1) "Class saved" else "${sessions.size} classes saved")
        }
    }

    fun deleteClassSession(sessionId: Long) {
        viewModelScope.launch {
            repo.deleteClassSession(sessionId)
            _messages.trySend("Class removed")
        }
    }

    fun saveTask(task: AcademicTask) {
        viewModelScope.launch {
            repo.saveTask(task)
            _messages.trySend(if (task.id > 0L) "Task updated" else "Task added")
        }
    }

    fun toggleTaskCompleted(task: AcademicTask) {
        viewModelScope.launch {
            val next = !task.isCompleted
            repo.setTaskCompleted(task.id, next)
            _messages.trySend(if (next) "Marked complete" else "Reopened task")
        }
    }

    fun duplicateTask(taskId: Long) {
        viewModelScope.launch {
            val id = repo.duplicateTask(taskId)
            if (id != null) _messages.trySend("Task duplicated")
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repo.deleteTask(taskId)
            _messages.trySend("Task deleted")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepo.update(transform)
    }

    suspend fun exportBackupJson(): String {
        val payload = repo.buildBackupPayload(BuildConfig.VERSION_NAME)
        return BackupCodec.encode(payload)
    }

    fun importBackupJson(rawJson: String, replaceExisting: Boolean) {
        viewModelScope.launch {
            val decoded = BackupCodec.decode(rawJson)
            decoded.fold(
                onSuccess = { payload ->
                    val summary = repo.restoreBackup(payload, replaceExisting)
                    _messages.trySend(
                        "Restored ${summary.coursesAdded} courses, ${summary.sessionsAdded} classes, ${summary.tasksAdded} tasks",
                    )
                },
                onFailure = { err ->
                    _messages.trySend(err.message ?: "Could not read that backup file.")
                },
            )
        }
    }

    fun seedDemoSemester() {
        viewModelScope.launch {
            repo.seedDemoSemester()
            _messages.trySend("Sample semester loaded")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAll()
            _messages.trySend("All academic data cleared")
        }
    }

    fun showMessage(message: String) {
        _messages.trySend(message)
    }
}
