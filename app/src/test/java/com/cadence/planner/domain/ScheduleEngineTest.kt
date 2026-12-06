package com.cadence.planner.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class ScheduleEngineTest {

    private val utc = ZoneId.of("UTC")
    private val baseDate = LocalDate.of(2026, 12, 7) // Monday
    private val now = baseDate.atTime(LocalTime.of(10, 0)).atZone(utc).toInstant().toEpochMilli()

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(utc).toInstant().toEpochMilli()

    @Test
    fun sortTasks_putsOverdueFirst_thenUpcomingByDue_thenCompletedLast() {
        val completed = AcademicTask(
            id = 1,
            title = "Done HW",
            dueEpochMillis = at(baseDate, 9, 0),
            isCompleted = true,
            completedAt = at(baseDate, 8, 30),
        )
        val upcomingLater = AcademicTask(
            id = 2,
            title = "Midterm",
            dueEpochMillis = at(baseDate.plusDays(3), 10, 0),
            priority = Priority.URGENT,
        )
        val overdue = AcademicTask(
            id = 3,
            title = "Late Lab",
            dueEpochMillis = at(baseDate.minusDays(1), 23, 59),
            priority = Priority.MEDIUM,
        )
        val upcomingSoon = AcademicTask(
            id = 4,
            title = "Quiz Today",
            dueEpochMillis = at(baseDate, 14, 0),
            priority = Priority.HIGH,
        )

        val sorted = ScheduleEngine.sortTasks(listOf(completed, upcomingLater, overdue, upcomingSoon), now)
        assertEquals(listOf(3L, 4L, 2L, 1L), sorted.map { it.id })
        assertEquals(3L, ScheduleEngine.nearestIncompleteTask(sorted, now)?.id)
    }

    @Test
    fun bucketFor_categorizesDatesAccuratelyAcrossTimezone() {
        val overdue = AcademicTask(title = "A", dueEpochMillis = at(baseDate, 9, 0))
        val today = AcademicTask(title = "B", dueEpochMillis = at(baseDate, 18, 0))
        val tomorrow = AcademicTask(title = "C", dueEpochMillis = at(baseDate.plusDays(1), 12, 0))
        val thisWeek = AcademicTask(title = "D", dueEpochMillis = at(baseDate.plusDays(5), 12, 0))
        val nextWeek = AcademicTask(title = "E", dueEpochMillis = at(baseDate.plusDays(10), 12, 0))
        val later = AcademicTask(title = "F", dueEpochMillis = at(baseDate.plusDays(25), 12, 0))
        val done = AcademicTask(title = "G", dueEpochMillis = at(baseDate, 9, 0), isCompleted = true)

        assertEquals(DateBucket.OVERDUE, ScheduleEngine.bucketFor(overdue, now, utc))
        assertEquals(DateBucket.TODAY, ScheduleEngine.bucketFor(today, now, utc))
        assertEquals(DateBucket.TOMORROW, ScheduleEngine.bucketFor(tomorrow, now, utc))
        assertEquals(DateBucket.THIS_WEEK, ScheduleEngine.bucketFor(thisWeek, now, utc))
        assertEquals(DateBucket.NEXT_WEEK, ScheduleEngine.bucketFor(nextWeek, now, utc))
        assertEquals(DateBucket.LATER, ScheduleEngine.bucketFor(later, now, utc))
        assertEquals(DateBucket.COMPLETED, ScheduleEngine.bucketFor(done, now, utc))
    }

    @Test
    fun formatCountdown_formatsUpcomingAndOverdue() {
        assertEquals("In 2h 30m", ScheduleEngine.formatCountdown(now + 150L * 60_000L, now))
        assertEquals("Overdue by 1h", ScheduleEngine.formatCountdown(now - 60L * 60_000L, now))
        assertEquals("In 3d 2h", ScheduleEngine.formatCountdown(now + (3L * 24 + 2L) * 3_600_000L, now))
    }

    @Test
    fun detectConflicts_findsOverlappingClasses_andIgnoresBackToBack() {
        val s1 = ClassSession(id = 1, courseId = 10, dayOfWeek = 1, startMinute = 540, endMinute = 630) // 9:00-10:30
        val s2 = ClassSession(id = 2, courseId = 11, dayOfWeek = 1, startMinute = 600, endMinute = 690) // 10:00-11:30 (overlap)
        val s3 = ClassSession(id = 3, courseId = 12, dayOfWeek = 1, startMinute = 690, endMinute = 780) // 11:30-1:00 (back-to-back, OK)

        val conflicts = ScheduleEngine.detectConflicts(listOf(s1, s2, s3))
        assertEquals(1, conflicts.size)
        assertEquals(1L, conflicts[0].first.id)
        assertEquals(2L, conflicts[0].second.id)
    }

    @Test
    fun findNextClass_detectsOngoingAndUpcoming() {
        val c1 = Course(id = 1, title = "Algorithms", code = "CSE 2201")
        val ongoingSession = ClassSession(id = 1, courseId = 1, dayOfWeek = DayOfWeek.MONDAY.value, startMinute = 9 * 60, endMinute = 10 * 60 + 30)
        val info = ScheduleEngine.findNextClass(listOf(ongoingSession), mapOf(1L to c1), now, utc)
        assertNotNull(info)
        assertTrue(info!!.isOngoing)

        val laterSession = ClassSession(id = 2, courseId = 1, dayOfWeek = DayOfWeek.MONDAY.value, startMinute = 14 * 60, endMinute = 15 * 60)
        val nextInfo = ScheduleEngine.findNextClass(listOf(laterSession), mapOf(1L to c1), now, utc)
        assertNotNull(nextInfo)
        assertFalse(nextInfo!!.isOngoing)
        assertEquals(240L, nextInfo.startsInMinutes)
    }

    @Test
    fun search_matchesCoursesTasksAndNotes() {
        val c = Course(id = 1, title = "Database Systems", code = "CSE 3105", instructor = "Md. Saifullah")
        val t = AcademicTask(id = 5, courseId = 1, title = "Normalization Quiz", personalNotes = "Review BCNF", dueEpochMillis = now + 3_600_000L)

        val byNote = ScheduleEngine.search("bcnf", listOf(c), listOf(t), now)
        assertEquals(1, byNote.tasks.size)

        val byCourseCode = ScheduleEngine.search("3105", listOf(c), listOf(t), now)
        assertEquals(1, byCourseCode.courses.size)
        assertEquals(1, byCourseCode.tasks.size)
    }

    @Test
    fun computeStats_countsWeeklyCompletionAndCourseDistribution() {
        val c1 = Course(id = 1, title = "Algorithms", code = "CSE 2201")
        val tasks = listOf(
            AcademicTask(id = 1, courseId = 1, title = "Quiz 1", activityType = ActivityType.QUIZ, dueEpochMillis = at(baseDate, 14, 0)),
            AcademicTask(id = 2, courseId = 1, title = "Midterm", activityType = ActivityType.MIDTERM, dueEpochMillis = at(baseDate.plusDays(2), 10, 0)),
            AcademicTask(id = 3, courseId = 1, title = "Old HW", dueEpochMillis = at(baseDate.minusDays(1), 12, 0), isCompleted = true),
            AcademicTask(id = 4, courseId = 1, title = "Late HW", dueEpochMillis = at(baseDate.minusDays(1), 9, 0)),
        )

        val stats = ScheduleEngine.computeStats(listOf(c1), tasks, now, utc)
        assertEquals(1, stats.activeCourses)
        assertEquals(3, stats.pendingTasks)
        assertEquals(1, stats.completedTasks)
        assertEquals(1, stats.upcomingQuizzes)
        assertEquals(1, stats.upcomingExams)
        assertEquals(1, stats.overdueTasks)
        assertEquals(1, stats.weeklyCompleted)
        assertEquals(3, stats.weeklyTotal)
        assertEquals(1, stats.courseDistribution.size)
    }
}
