package com.cadence.planner

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.cadence.planner.domain.AppSettings
import com.cadence.planner.domain.ThemeMode
import com.cadence.planner.ui.AppTab
import com.cadence.planner.ui.CadenceRoot
import com.cadence.planner.ui.CadenceViewModel
import com.cadence.planner.ui.screens.CalendarMode
import com.cadence.planner.widget.WidgetUpdater
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode
import java.io.File

abstract class BaseScreenshotTest(
    private val themeMode: ThemeMode,
    private val suffix: String,
) {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: CadenceApp
    private lateinit var viewModel: CadenceViewModel
    private val outDir = File("../docs/screenshots").apply { mkdirs() }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as CadenceApp
        runBlocking {
            app.academicRepository.seedDemoSemester()
        }
        app.settingsRepository.update {
            it.copy(
                studentName = "Tamim",
                themeMode = themeMode,
                dynamicColor = false,
            )
        }
        viewModel = CadenceViewModel(app)
    }

    @Test
    fun captureHome() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.HOME)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "home_$suffix.png"))
    }

    @Test
    fun captureCourses() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.COURSES)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "courses_$suffix.png"))
    }

    @Test
    fun captureCalendar() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.CALENDAR, initialCalendarMode = CalendarMode.CALENDAR)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "calendar_$suffix.png"))
    }

    @Test
    fun captureTimetable() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.CALENDAR, initialCalendarMode = CalendarMode.TIMETABLE)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "timetable_$suffix.png"))
    }

    @Test
    fun captureTasks() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.TASKS)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "tasks_$suffix.png"))
    }

    @Test
    fun captureSettings() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.SETTINGS)
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "settings_$suffix.png"))
    }

    @Test
    fun captureTaskEditor() {
        composeRule.setContent {
            CadenceRoot(
                viewModel = viewModel,
                deepLink = com.cadence.planner.ui.DeepLinkRequest(openQuickAdd = true),
            )
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage(File(outDir, "task_editor_$suffix.png"))
    }

    @Test
    fun captureWidgets() {
        val now = System.currentTimeMillis()
        val courses = app.academicRepository.courses.value
        val sessions = app.academicRepository.sessions.value
        val tasks = app.academicRepository.tasks.value
        val settings = AppSettings()

        captureRemoteView(
            rv = WidgetUpdater.buildSmallViews(app, courses, tasks, now),
            widthDp = 180,
            heightDp = 170,
            fileName = "widget_small_$suffix.png",
        )
        captureRemoteView(
            rv = WidgetUpdater.buildMediumViews(app, courses, tasks, settings, now),
            widthDp = 340,
            heightDp = 210,
            fileName = "widget_medium_$suffix.png",
        )
        captureRemoteView(
            rv = WidgetUpdater.buildLargeViews(app, courses, sessions, tasks, settings, now),
            widthDp = 340,
            heightDp = 420,
            fileName = "widget_large_$suffix.png",
        )
    }

    private fun captureRemoteView(
        rv: android.widget.RemoteViews,
        widthDp: Int,
        heightDp: Int,
        fileName: String,
    ) {
        val density = app.resources.displayMetrics.density
        val widthPx = (widthDp * density).toInt()
        val heightPx = (heightDp * density).toInt()
        val container = FrameLayout(app)
        val view = rv.apply(app, container)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, widthPx, heightPx)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        File(outDir, fileName).outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class LightScreenshotTest : BaseScreenshotTest(ThemeMode.LIGHT, "light")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-night-xxhdpi")
class DarkScreenshotTest : BaseScreenshotTest(ThemeMode.DARK, "dark")
