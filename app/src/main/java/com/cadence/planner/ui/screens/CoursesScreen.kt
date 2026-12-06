package com.cadence.planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.EmptyState
import com.cadence.planner.ui.components.FloatingNavSpace
import com.cadence.planner.ui.components.IconShape
import com.cadence.planner.ui.components.ListRow
import com.cadence.planner.ui.components.PageTitle
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup

@Composable
fun CoursesScreen(
    state: CadenceUiState,
    onOpenCourse: (Long) -> Unit,
    onAddCourse: () -> Unit,
) {
    var showArchived by remember { mutableStateOf(false) }
    val visibleCourses = state.courses.filter { if (showArchived) true else !it.isArchived }
    val archivedCount = state.courses.count { it.isArchived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 16.dp,
            bottom = FloatingNavSpace + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            PageTitle(
                title = "Courses",
                subtitle = "${state.stats.activeCourses} active this term",
                trailing = {
                    FilledTonalIconButton(
                        onClick = onAddCourse,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add course", modifier = Modifier.size(22.dp))
                    }
                },
            )
        }

        if (archivedCount > 0) {
            item {
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text(if (showArchived) "Showing archived ($archivedCount)" else "Show archived ($archivedCount)") },
                )
            }
        }

        if (visibleCourses.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "No courses yet",
                    subtitle = "Add your university courses with schedules, instructors, and colors.",
                    polygon = MaterialShapes.Cookie6Sided,
                    action = {
                        Button(onClick = onAddCourse, shapes = ButtonDefaults.shapes()) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add course")
                        }
                    },
                )
            }
        } else {
            itemsIndexed(
                items = visibleCourses,
                key = { _, c -> c.id },
            ) { idx, course ->
                val courseSessions = state.sessions.filter { it.courseId == course.id }
                val pendingTasks = state.tasks.count { it.courseId == course.id && !it.isCompleted }
                val scheduleSummary = courseSessions
                    .sortedWith(compareBy({ it.dayOfWeek }, { it.startMinute }))
                    .joinToString(" • ") {
                        "${ScheduleEngine.shortDayName(it.dayOfWeek)} ${ScheduleEngine.formatMinutesOfDay(it.startMinute)}"
                    }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        ),
                ) {
                    ListRow(
                        index = idx,
                        count = visibleCourses.size,
                        title = "${course.code}: ${course.title}",
                        subtitle = buildString {
                            if (course.instructor.isNotBlank()) append(course.instructor)
                            if (scheduleSummary.isNotBlank()) {
                                if (isNotEmpty()) append("\n")
                                append(scheduleSummary)
                            }
                        }.ifBlank { "Tap to view classes & tasks" },
                        leading = {
                            IconShape(
                                polygon = MaterialShapes.Cookie9Sided,
                                containerColor = Color(course.colorArgb).copy(alpha = 0.18f),
                                contentColor = Color(course.colorArgb),
                                icon = Icons.AutoMirrored.Outlined.MenuBook,
                                size = 48.dp,
                                iconSize = 24.dp,
                            )
                        },
                        trailing = {
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (course.isArchived) {
                                    Pill("Archived")
                                } else {
                                    Pill(
                                        text = if (pendingTasks == 0) "Clear" else "$pendingTasks due",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                if (course.creditHours != null) {
                                    Text(
                                        text = "${course.creditHours} cr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        onClick = { onOpenCourse(course.id) },
                    )
                }
            }
        }
    }
}

@Composable
fun CourseDetailOverlay(
    courseId: Long,
    state: CadenceUiState,
    onBack: () -> Unit,
    onEditCourse: (Long) -> Unit,
    onArchiveToggle: (Course) -> Unit,
    onDeleteCourse: (Long) -> Unit,
    onAddClassSession: (Long) -> Unit,
    onDeleteClassSession: (Long) -> Unit,
    onAddTaskForCourse: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
) {
    val course = state.coursesById[courseId]
    if (course == null) {
        onBack()
        return
    }
    val sessions = state.sessions
        .filter { it.courseId == course.id }
        .sortedWith(compareBy({ it.dayOfWeek }, { it.startMinute }))
    val courseTasks = ScheduleEngine.sortTasks(
        state.tasks.filter { it.courseId == course.id },
        state.nowMillis,
    )
    val pendingTasks = courseTasks.filter { !it.isCompleted }
    val completedTasks = courseTasks.filter { it.isCompleted }
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${course.code}?") },
            text = { Text("This removes the course and its recurring classes. Existing tasks will remain unlinked.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteCourse(course.id)
                        onBack()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Row {
                    IconButton(onClick = { onEditCourse(course.id) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                    }
                    IconButton(onClick = { onArchiveToggle(course) }) {
                        Icon(
                            if (course.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                            contentDescription = if (course.isArchived) "Unarchive" else "Archive",
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete course")
                    }
                }
            }
        }

        // Course Header Card
        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(course.colorArgb).copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(course.colorArgb)),
                        )
                        Text(
                            text = course.code,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(course.colorArgb),
                        )
                        if (course.creditHours != null) {
                            Pill("${course.creditHours} credits")
                        }
                        if (course.isArchived) {
                            Pill("Archived")
                        }
                    }
                    Text(
                        text = course.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (course.instructor.isNotBlank()) {
                        Text(
                            text = "Instructor: ${course.instructor}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (course.notes.isNotBlank()) {
                        Text(
                            text = course.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onAddTaskForCourse(course.id) },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add task")
                        }
                        FilledTonalButton(
                            onClick = { onAddClassSession(course.id) },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add class")
                        }
                    }
                }
            }
        }

        // Weekly Classes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Class schedule (${sessions.size})")
                if (sessions.isEmpty()) {
                    Text(
                        text = "No weekly classes added yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    SegmentedGroup {
                        sessions.forEachIndexed { idx, session ->
                            ListRow(
                                index = idx,
                                count = sessions.size,
                                title = ScheduleEngine.fullDayName(session.dayOfWeek),
                                subtitle = buildString {
                                    append(ScheduleEngine.formatSessionRange(session))
                                    if (session.room.isNotBlank()) append(" • Room ${session.room}")
                                },
                                trailing = {
                                    IconButton(onClick = { onDeleteClassSession(session.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Remove class",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        // Pending Tasks & Exams
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Active tasks & exams (${pendingTasks.size})")
                if (pendingTasks.isEmpty()) {
                    Text(
                        text = "No pending activities for this course.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    SegmentedGroup {
                        pendingTasks.forEachIndexed { idx, task ->
                            DashboardTaskRow(
                                index = idx,
                                count = pendingTasks.size,
                                task = task,
                                course = course,
                                nowMillis = state.nowMillis,
                                onOpen = { onOpenTask(task.id) },
                                onToggle = { onToggleTask(task) },
                            )
                        }
                    }
                }
            }
        }

        // Completed Activities
        if (completedTasks.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Completed (${completedTasks.size})")
                    SegmentedGroup {
                        completedTasks.forEachIndexed { idx, task ->
                            DashboardTaskRow(
                                index = idx,
                                count = completedTasks.size,
                                task = task,
                                course = course,
                                nowMillis = state.nowMillis,
                                onOpen = { onOpenTask(task.id) },
                                onToggle = { onToggleTask(task) },
                            )
                        }
                    }
                }
            }
        }
    }
}
