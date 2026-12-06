package com.cadence.planner

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.cadence.planner.data.CadenceDatabase
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ActivityType
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.Priority
import com.cadence.planner.domain.TaskReminder
import com.cadence.planner.widget.WidgetUpdater
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34])
class DatabaseAndWidgetTest {

    private lateinit var db: CadenceDatabase

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        db = CadenceDatabase(ctx, "test_cadence_${System.nanoTime()}.db")
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun database_persistsCoursesSessionsTasksRemindersAndDeduplicatesMerge() {
        val courseId = db.upsertCourse(
            Course(title = "Algorithms", code = "CSE 2201", creditHours = 3.0),
            listOf(ClassSession(courseId = 0, dayOfWeek = 1, startMinute = 540, endMinute = 630, room = "AB-402")),
        )
        assertTrue(courseId > 0L)
        assertEquals(1, db.getAllCourses().size)
        assertEquals(1, db.getAllClassSessions().size)

        val taskId = db.upsertTask(
            AcademicTask(
                courseId = courseId,
                title = "Midterm Exam",
                activityType = ActivityType.MIDTERM,
                dueEpochMillis = System.currentTimeMillis() + 86_400_000L,
                priority = Priority.URGENT,
                reminders = listOf(TaskReminder(offsetMinutes = 60L), TaskReminder(offsetMinutes = 1440L)),
            ),
        )
        assertTrue(taskId > 0L)
        val loaded = db.getTaskById(taskId)
        assertNotNull(loaded)
        assertEquals(2, loaded!!.reminders.size)

        db.setTaskCompleted(taskId, true)
        assertTrue(db.getTaskById(taskId)!!.isCompleted)

        // Merge import with same data should add 0 duplicates
        val summary = db.importData(
            courses = db.getAllCourses(),
            sessions = db.getAllClassSessions(),
            tasks = db.getAllTasks(),
            replaceExisting = false,
        )
        assertEquals(0, summary.coursesAdded)
        assertEquals(0, summary.sessionsAdded)
        assertEquals(0, summary.tasksAdded)
    }

    @Test
    fun widgets_renderAllThreeSizesWithoutCrashing() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val now = System.currentTimeMillis()
        val course = Course(id = 1, title = "Algorithms", code = "CSE 2201", colorArgb = 0xFF006A65L)
        val session = ClassSession(id = 1, courseId = 1, dayOfWeek = 1, startMinute = 540, endMinute = 630, room = "AB-402")
        val task = AcademicTask(id = 1, courseId = 1, title = "Graph Quiz", activityType = ActivityType.QUIZ, dueEpochMillis = now + 7_200_000L)

        val small = WidgetUpdater.buildSmallViews(ctx, listOf(course), listOf(task), now)
        val medium = WidgetUpdater.buildMediumViews(ctx, listOf(course), listOf(task), AppSettings(), now)
        val large = WidgetUpdater.buildLargeViews(ctx, listOf(course), listOf(session), listOf(task), AppSettings(), now)

        assertNotNull(small)
        assertNotNull(medium)
        assertNotNull(large)
    }

    @Test
    fun permissions_refreshDetectsStateWithoutCrashing() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val app = ctx as CadenceApp
        val vm = com.cadence.planner.ui.CadenceViewModel(app)
        vm.refreshPermissions()
        assertNotNull(vm.uiState.value.permissions)
    }
}
