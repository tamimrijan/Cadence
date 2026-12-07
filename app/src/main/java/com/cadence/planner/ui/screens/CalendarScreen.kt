package com.cadence.planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.EmptyState
import com.cadence.planner.ui.components.FloatingNavSpace
import com.cadence.planner.ui.components.ListRow
import com.cadence.planner.ui.components.NoticeCard
import com.cadence.planner.ui.components.PageTitle
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup
import com.cadence.planner.ui.components.SettingsTabs
import com.cadence.planner.ui.theme.LocalStatusColors
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class CalendarMode { CALENDAR, TIMETABLE }

private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US)

@Composable
fun CalendarScreen(
    state: CadenceUiState,
    initialMode: CalendarMode = CalendarMode.CALENDAR,
    onOpenTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
    onOpenCourse: (Long) -> Unit,
    onAddClassSession: () -> Unit,
    onDeleteClassSession: (Long) -> Unit,
    onQuickAddTask: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(state.nowMillis).atZone(zone).toLocalDate()
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    var currentMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val activeCourseIds = state.courses.filter { !it.isArchived }.map { it.id }.toSet()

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
                title = if (mode == CalendarMode.CALENDAR) "Calendar" else "Timetable",
                subtitle = if (mode == CalendarMode.CALENDAR) {
                    ScheduleEngine.formatDateShort(selectedDate)
                } else {
                    "${state.sessions.count { it.courseId in activeCourseIds }} weekly classes"
                },
                trailing = {
                    FilledTonalIconButton(
                        onClick = {
                            if (mode == CalendarMode.TIMETABLE) onAddClassSession() else onQuickAddTask()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = if (mode == CalendarMode.TIMETABLE) "Add class" else "Add task",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        }

        item {
            SettingsTabs(
                tabs = listOf(
                    CalendarMode.CALENDAR to "Month & Day",
                    CalendarMode.TIMETABLE to "Weekly Timetable",
                ),
                selected = mode,
                onSelect = { mode = it },
            )
        }

        if (mode == CalendarMode.CALENDAR) {
            item {
                MonthCalendarCard(
                    month = currentMonth,
                    selectedDate = selectedDate,
                    today = today,
                    firstDayOfWeek = state.settings.firstDayOfWeek,
                    state = state,
                    activeCourseIds = activeCourseIds,
                    zone = zone,
                    onPrevMonth = { currentMonth = currentMonth.minusMonths(1) },
                    onNextMonth = { currentMonth = currentMonth.plusMonths(1) },
                    onJumpToday = {
                        currentMonth = YearMonth.from(today)
                        selectedDate = today
                    },
                    onSelectDate = { selectedDate = it },
                )
            }

            // Selected Day's Classes
            val daySessions = ScheduleEngine.sessionsForDay(
                state.sessions,
                selectedDate.dayOfWeek.value,
                activeCourseIds,
            )
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Classes on ${ScheduleEngine.formatDateShort(selectedDate)} (${daySessions.size})")
                    if (daySessions.isEmpty()) {
                        Text(
                            text = "No classes on this day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    } else {
                        SegmentedGroup {
                            val statusColors = LocalStatusColors.current
                            daySessions.forEachIndexed { idx, session ->
                                val course = state.coursesById[session.courseId]
                                ListRow(
                                    index = idx,
                                    count = daySessions.size,
                                    title = course?.let { "${it.code} • ${it.title}" } ?: "Class",
                                    subtitle = buildString {
                                        append(ScheduleEngine.formatSessionRange(session))
                                        if (session.room.isNotBlank()) append(" • Room ${session.room}")
                                    },
                                    leading = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(course?.colorArgb ?: 0xFF0D9488L)),
                                        )
                                    },
                                    trailing = {
                                        Pill(
                                            text = "Class",
                                            containerColor = statusColors.classEventContainer,
                                            contentColor = statusColors.onClassEventContainer,
                                        )
                                    },
                                    onClick = { course?.let { onOpenCourse(it.id) } },
                                )
                            }
                        }
                    }
                }
            }

            // Selected Day's Deadlines
            val dayTasks = ScheduleEngine.tasksOnDate(state.tasks, selectedDate, zone)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Deadlines on ${ScheduleEngine.formatDateShort(selectedDate)} (${dayTasks.size})")
                    if (dayTasks.isEmpty()) {
                        Text(
                            text = "No assignments, quizzes, or exams due on this date.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    } else {
                        SegmentedGroup {
                            dayTasks.forEachIndexed { idx, task ->
                                DashboardTaskRow(
                                    index = idx,
                                    count = dayTasks.size,
                                    task = task,
                                    course = task.courseId?.let { state.coursesById[it] },
                                    nowMillis = state.nowMillis,
                                    onOpen = { onOpenTask(task.id) },
                                    onToggle = { onToggleTask(task) },
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // WEEKLY TIMETABLE MODE
            if (state.conflicts.isNotEmpty()) {
                item {
                    val statusColors = LocalStatusColors.current
                    val firstConflict = state.conflicts.first()
                    val c1 = state.coursesById[firstConflict.first.courseId]?.code ?: "Class"
                    val c2 = state.coursesById[firstConflict.second.courseId]?.code ?: "Class"
                    NoticeCard(
                        title = "${state.conflicts.size} schedule conflict${if (state.conflicts.size > 1) "s" else ""} detected",
                        body = "${ScheduleEngine.fullDayName(firstConflict.dayOfWeek)}: $c1 (${ScheduleEngine.formatSessionRange(firstConflict.first)}) overlaps with $c2 (${ScheduleEngine.formatSessionRange(firstConflict.second)}).",
                        icon = Icons.Rounded.WarningAmber,
                        containerColor = statusColors.overdueContainer,
                        contentColor = statusColors.onOverdueContainer,
                    )
                }
            }

            if (state.nextClass != null) {
                item {
                    val next = state.nextClass
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCourse(next.course.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(next.course.colorArgb)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (next.isOngoing) "IN PROGRESS NOW" else "NEXT CLASS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                )
                                Text(
                                    text = "${next.course.code}: ${next.course.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = buildString {
                                        append(ScheduleEngine.shortDayName(next.session.dayOfWeek))
                                        append(" • ")
                                        append(ScheduleEngine.formatSessionRange(next.session))
                                        if (next.session.room.isNotBlank()) append(" • Room ${next.session.room}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            val orderedDays = ScheduleEngine.orderedDaysOfWeek(state.settings.firstDayOfWeek)
            val totalActiveSessions = state.sessions.count { it.courseId in activeCourseIds }
            if (totalActiveSessions == 0) {
                item {
                    EmptyState(
                        icon = Icons.Outlined.Schedule,
                        title = "Your weekly timetable is empty",
                        subtitle = "Add recurring weekly classes to see your full schedule and conflict checks.",
                        polygon = MaterialShapes.Cookie6Sided,
                        action = {
                            Button(onClick = onAddClassSession, shapes = ButtonDefaults.shapes()) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add class")
                            }
                        },
                    )
                }
            } else {
                orderedDays.forEach { day ->
                    val daySessions = ScheduleEngine.sessionsForDay(state.sessions, day.value, activeCourseIds)
                    val isToday = day == today.dayOfWeek
                    val conflictIds = state.conflicts
                        .filter { it.dayOfWeek == day.value }
                        .flatMap { listOf(it.first.id, it.second.id) }
                        .toSet()

                    item(key = "day_${day.value}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel(
                                text = if (isToday) "${day.getDisplayName(TextStyle.FULL, Locale.US)} • Today" else day.getDisplayName(TextStyle.FULL, Locale.US),
                            )
                            if (daySessions.isEmpty()) {
                                Text(
                                    text = "No classes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                )
                            } else {
                                SegmentedGroup {
                                    daySessions.forEachIndexed { idx, session ->
                                        val course = state.coursesById[session.courseId]
                                        val hasConflict = session.id in conflictIds
                                        ListRow(
                                            index = idx,
                                            count = daySessions.size,
                                            title = course?.let { "${it.code} • ${it.title}" } ?: "Class",
                                            subtitle = buildString {
                                                append(ScheduleEngine.formatSessionRange(session))
                                                if (session.room.isNotBlank()) append(" • Room ${session.room}")
                                            },
                                            leading = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(course?.colorArgb ?: 0xFF006A65L)),
                                                )
                                            },
                                            trailing = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (hasConflict) {
                                                        Pill(
                                                            text = "Overlap",
                                                            containerColor = LocalStatusColors.current.overdueContainer,
                                                            contentColor = LocalStatusColors.current.onOverdueContainer,
                                                        )
                                                    }
                                                    IconButton(onClick = { onDeleteClassSession(session.id) }) {
                                                        Icon(
                                                            Icons.Outlined.Delete,
                                                            contentDescription = "Remove class",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            },
                                            containerColor = if (isToday) {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                            onClick = { course?.let { onOpenCourse(it.id) } },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthCalendarCard(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    firstDayOfWeek: Int,
    state: CadenceUiState,
    activeCourseIds: Set<Long>,
    zone: ZoneId,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToday: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val orderedDays = ScheduleEngine.orderedDaysOfWeek(firstDayOfWeek)
    val firstOfMonth = month.atDay(1)
    val leadingBlanks = orderedDays.indexOf(firstOfMonth.dayOfWeek).coerceAtLeast(0)
    val totalDays = month.lengthOfMonth()
    val totalCells = ((leadingBlanks + totalDays + 6) / 7) * 7

    val tasksByDate = remember(state.tasks, month) {
        state.tasks
            .filter {
                val d = Instant.ofEpochMilli(it.dueEpochMillis).atZone(zone).toLocalDate()
                YearMonth.from(d) == month
            }
            .groupBy { Instant.ofEpochMilli(it.dueEpochMillis).atZone(zone).toLocalDate() }
    }
    val activeDaysWithClasses = remember(state.sessions, activeCourseIds) {
        state.sessions.filter { it.courseId in activeCourseIds }.map { it.dayOfWeek }.toSet()
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = month.format(monthYearFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (selectedDate != today || month != YearMonth.from(today)) {
                        TextButton(onClick = onJumpToday) { Text("Today") }
                    }
                    IconButton(onClick = onPrevMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    IconButton(onClick = onNextMonth) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            // Weekday header row
            Row(modifier = Modifier.fillMaxWidth()) {
                orderedDays.forEach { day ->
                    Text(
                        text = day.getDisplayName(TextStyle.NARROW, Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Weeks
            for (weekStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = weekStart + col
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum !in 1..totalDays) {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = month.atDay(dayNum)
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val dayTasks = tasksByDate[date].orEmpty()
                            val hasExam = dayTasks.any { !it.isCompleted && it.activityType.isExamLike }
                            val hasTask = dayTasks.any { !it.isCompleted && !it.activityType.isExamLike }
                            val hasClass = date.dayOfWeek.value in activeDaysWithClasses

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.primaryContainer
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clickable { onSelectDate(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFeatureSettings = "tnum",
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        if (hasExam) {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) statusColors.examEventOnSelected else statusColors.examEvent,
                                                    ),
                                            )
                                        }
                                        if (hasTask) {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) statusColors.assignmentEventOnSelected else statusColors.assignmentEvent,
                                                    ),
                                            )
                                        }
                                        if (hasClass) {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) statusColors.classEventOnSelected else statusColors.classEvent,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact Legend
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(statusColors.examEvent, "Exam/Quiz")
                LegendDot(statusColors.assignmentEvent, "Assignment")
                LegendDot(statusColors.classEvent, "Class")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
