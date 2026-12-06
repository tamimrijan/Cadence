package com.cadence.planner

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.cadence.planner.ui.AppTab
import com.cadence.planner.ui.CadenceRoot
import com.cadence.planner.ui.CadenceViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class CourseEditorFlowTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: CadenceApp
    private lateinit var viewModel: CadenceViewModel

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext<Application>() as CadenceApp
        runBlocking { app.academicRepository.clearAll() }
        viewModel = CadenceViewModel(app)
    }

    @Test
    fun addCourseFlow_scrollsEveryInput_addsAndRemovesSessions_andSavesCourse() {
        composeRule.setContent {
            CadenceRoot(viewModel = viewModel, initialTab = AppTab.COURSES)
        }
        composeRule.waitForIdle()

        // Open New Course overlay
        composeRule.onNodeWithContentDescription("Add course").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("New Course").assertIsDisplayed()

        // Type into Course code, title, instructor, credits
        composeRule.onNodeWithText("Course code (e.g. ENG 6102)").performScrollTo().performTextInput("PHY 1101")
        composeRule.onNodeWithText("Course title").performScrollTo().performTextInput("Classical Mechanics")
        composeRule.onNodeWithText("Instructor").performScrollTo().performTextInput("Dr. Kamal Uddin")
        composeRule.onNodeWithText("Credits").performScrollTo().performTextInput("3.0")

        // Select weekday (Wed), enter room number, and add a class session
        composeRule.onNodeWithText("Wed").performScrollTo().performClick()
        composeRule.onNodeWithText("Room number").performScrollTo().performTextInput("SC 204")
        composeRule.onNodeWithText("Add").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weekly class schedule (1)").performScrollTo().assertIsDisplayed()

        // Remove the session and re-add to verify AnimatedVisibility add/remove lifecycle
        composeRule.onNodeWithContentDescription("Remove session").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weekly class schedule (0)").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("Room number").performScrollTo().performTextInput("SC 204")
        composeRule.onNodeWithText("Add").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Weekly class schedule (1)").performScrollTo().assertIsDisplayed()

        // Scroll to lower Notes field and type
        composeRule.onNodeWithText("Syllabus, grading, or portal info")
            .performScrollTo()
            .performTextInput("Midterm covers Newton laws and rotational dynamics.")

        // Scroll to Save course button and save
        composeRule.onNodeWithText("Save course").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify course and session persisted and rendered in CoursesScreen
        val savedCourses = app.academicRepository.courses.value
        assertEquals(1, savedCourses.size)
        assertEquals("PHY 1101", savedCourses[0].code)
        assertEquals("Classical Mechanics", savedCourses[0].title)
        assertEquals("Dr. Kamal Uddin", savedCourses[0].instructor)
        assertTrue(savedCourses[0].notes.contains("rotational dynamics"))

        val savedSessions = app.academicRepository.sessions.value
        assertEquals(1, savedSessions.size)
        assertEquals(3, savedSessions[0].dayOfWeek)
        assertEquals("SC 204", savedSessions[0].room)

        composeRule.onNodeWithText("PHY 1101: Classical Mechanics").assertIsDisplayed()
    }
}
