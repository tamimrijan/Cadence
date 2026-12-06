package com.cadence.planner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun roundTrip_preservesCoursesSessionsTasksAndReminders() {
        val original = BackupPayload(
            schemaVersion = 1,
            exportedAtMillis = 1_765_000_000_000L,
            appVersion = "1.0.0",
            courses = listOf(
                Course(
                    id = 1,
                    title = "Academic Writing & \"Rhetoric\"",
                    code = "ENG 6102",
                    instructor = "Prof. Nadia Karim",
                    colorArgb = 0xFF3B5BA9L,
                    creditHours = 3.0,
                    notes = "Line 1\nLine 2",
                    isArchived = false,
                    createdAt = 1000L,
                ),
            ),
            classSessions = listOf(
                ClassSession(
                    id = 10,
                    courseId = 1,
                    dayOfWeek = 2,
                    startMinute = 660,
                    endMinute = 735,
                    room = "H-210",
                ),
            ),
            tasks = listOf(
                AcademicTask(
                    id = 100,
                    courseId = 1,
                    title = "Midterm Exam",
                    description = "Chapters 1-5",
                    activityType = ActivityType.MIDTERM,
                    dueEpochMillis = 1_765_100_000_000L,
                    priority = Priority.URGENT,
                    isCompleted = false,
                    referenceLink = "https://example.edu/syllabus",
                    personalNotes = "Bring student ID",
                    reminders = listOf(
                        TaskReminder(offsetMinutes = 1440L),
                        TaskReminder(offsetMinutes = 60L),
                    ),
                ),
            ),
        )

        val encoded = BackupCodec.encode(original)
        val decodedResult = BackupCodec.decode(encoded)
        assertTrue(decodedResult.isSuccess)
        val decoded = decodedResult.getOrThrow()

        assertEquals(1, decoded.schemaVersion)
        assertEquals(1, decoded.courses.size)
        assertEquals("Academic Writing & \"Rhetoric\"", decoded.courses[0].title)
        assertEquals("Line 1\nLine 2", decoded.courses[0].notes)
        assertEquals(3.0, decoded.courses[0].creditHours!!, 0.001)
        assertEquals(1, decoded.classSessions.size)
        assertEquals("H-210", decoded.classSessions[0].room)
        assertEquals(1, decoded.tasks.size)
        assertEquals(ActivityType.MIDTERM, decoded.tasks[0].activityType)
        assertEquals(2, decoded.tasks[0].reminders.size)
    }

    @Test
    fun decode_rejectsInvalidJsonAndUnsupportedSchema() {
        assertTrue(BackupCodec.decode("{not valid").isFailure)
        assertTrue(BackupCodec.decode("""{"schemaVersion":99,"courses":[],"tasks":[]}""").isFailure)
        assertTrue(BackupCodec.decode("""{"schemaVersion":1}""").isFailure)
    }
}
