package com.cadence.planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.EmptyState
import com.cadence.planner.ui.components.FloatingNavSpace
import com.cadence.planner.ui.components.IconShape
import com.cadence.planner.ui.components.ListRow
import com.cadence.planner.ui.components.NoticeCard
import com.cadence.planner.ui.components.PageTitle
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup
import com.cadence.planner.ui.components.StatTile
import com.cadence.planner.ui.theme.LocalStatusColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val homeDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)

@Composable
fun HomeScreen(
    state: CadenceUiState,
    onOpenTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
    onOpenCourse: (Long) -> Unit,
    onQuickAddTask: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenTimetable: () -> Unit,
    onAddCourse: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onDismissNotificationBanner: () -> Unit = {},
) {
    val zone = ZoneId.systemDefault()
    val zdt = Instant.ofEpochMilli(state.nowMillis).atZone(zone)
    val today = zdt.toLocalDate()
    val greeting = ScheduleEngine.greeting(zdt.hour, state.settings.studentName)
    val dateLabel = today.format(homeDateFormatter)
    val statusColors = LocalStatusColors.current

    val activeCourses = state.courses.filter { !it.isArchived }
    val activeIds = activeCourses.map { it.id }.toSet()
    val todayClasses = ScheduleEngine.sessionsForDay(state.sessions, today.dayOfWeek.value, activeIds)
    val upcomingTasks = ScheduleEngine.sortTasks(
        state.tasks.filter { !it.isCompleted },
        state.nowMillis,
    )
    val recentCompleted = ScheduleEngine.sortTasks(
        state.tasks.filter { it.isCompleted },
        state.nowMillis,
    ).take(2)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenPadding,
            end = ScreenPadding,
            top = 16.dp,
            bottom = FloatingNavSpace + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Cadence",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(start = 2.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search", modifier = Modifier.size(22.dp))
                        }
                        FilledTonalIconButton(
                            onClick = onOpenStats,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Outlined.BarChart, contentDescription = "Progress and stats", modifier = Modifier.size(22.dp))
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(start = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.settings.notificationsEnabled &&
            !state.permissions.canPostNotifications &&
            !state.settings.notificationBannerDismissed
        ) {
            item {
                NoticeCard(
                    title = "Notifications are off",
                    body = "Enable notifications in Android Settings so Cadence can remind you before quizzes, exams, and deadlines.",
                    icon = Icons.Outlined.NotificationsOff,
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onRequestNotificationPermission,
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text("Enable notifications", style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(onClick = onDismissNotificationBanner) {
                                Text("Not now")
                            }
                        }
                    },
                )
            }
        }

        // First-run welcome / quick setup if completely empty
        if (state.courses.isEmpty() && state.tasks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.School,
                    title = "Plan your semester",
                    subtitle = "Add your courses, class schedules, and upcoming exams to get started.",
                    polygon = MaterialShapes.Cookie9Sided,
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = onQuickAddTask,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add task", style = MaterialTheme.typography.labelLarge)
                            }
                            TextButton(
                                onClick = onAddCourse,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Add course", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    },
                )
            }
        } else {
            // Prominent "Next Up" Hero Card
            item {
                NextUpHeroCard(
                    nextTask = state.nextTask,
                    course = state.nextTask?.courseId?.let { state.coursesById[it] },
                    nowMillis = state.nowMillis,
                    onOpenTask = onOpenTask,
                    onToggleTask = onToggleTask,
                    onQuickAddTask = onQuickAddTask,
                )
            }

            // Quick Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatTile(
                        value = state.stats.pendingTasks.toString(),
                        label = "Pending",
                        icon = Icons.AutoMirrored.Outlined.Assignment,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTasksTab,
                    )
                    StatTile(
                        value = state.stats.overdueTasks.toString(),
                        label = "Overdue",
                        icon = Icons.Rounded.WarningAmber,
                        accent = if (state.stats.overdueTasks > 0) statusColors.overdue else MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = if (state.stats.overdueTasks > 0) statusColors.overdueContainer else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTasksTab,
                    )
                    StatTile(
                        value = state.stats.completedTasks.toString(),
                        label = "Done",
                        icon = Icons.Outlined.CheckCircle,
                        accent = statusColors.success,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStats,
                    )
                }
            }

            // Weekly Progress Card with M3 Expressive Wavy Indicator
            item {
                WeeklyProgressCard(
                    completed = state.stats.weeklyCompleted,
                    total = state.stats.weeklyTotal,
                    ratio = state.stats.weeklyCompletionRatio,
                    onClick = onOpenStats,
                )
            }

            // Today's Classes
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(
                        text = "Today's classes (${todayClasses.size})",
                        trailing = {
                            TextButton(onClick = onOpenTimetable) {
                                Text("Timetable")
                            }
                        },
                    )
                    if (todayClasses.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (state.nextClass != null) {
                                        "No classes today. Next: ${state.nextClass.course.code} (${ScheduleEngine.shortDayName(state.nextClass.session.dayOfWeek)} ${ScheduleEngine.formatMinutesOfDay(state.nextClass.session.startMinute)})"
                                    } else {
                                        "No classes scheduled today."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        val nowMinute = zdt.hour * 60 + zdt.minute
                        SegmentedGroup {
                            todayClasses.forEachIndexed { idx, session ->
                                val course = state.coursesById[session.courseId]
                                val isOngoing = nowMinute in session.startMinute until session.endMinute
                                TodayClassRow(
                                    index = idx,
                                    count = todayClasses.size,
                                    session = session,
                                    course = course,
                                    isOngoing = isOngoing,
                                    onClick = { course?.let { onOpenCourse(it.id) } },
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Deadlines
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel(
                        text = "Upcoming deadlines",
                        trailing = {
                            TextButton(onClick = onOpenTasksTab) {
                                Text("View all")
                            }
                        },
                    )
                    if (upcomingTasks.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = statusColors.success,
                                )
                                Text(
                                    text = "All caught up! No pending assignments or exams.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        val shown = upcomingTasks.take(5)
                        SegmentedGroup {
                            shown.forEachIndexed { idx, task ->
                                DashboardTaskRow(
                                    index = idx,
                                    count = shown.size,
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

            // Course Overview Strip
            if (activeCourses.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(text = "Courses (${activeCourses.size})")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(activeCourses, key = { it.id }) { course ->
                                val pendingForCourse = state.tasks.count { it.courseId == course.id && !it.isCompleted }
                                CourseChipCard(
                                    course = course,
                                    pendingCount = pendingForCourse,
                                    onClick = { onOpenCourse(course.id) },
                                )
                            }
                        }
                    }
                }
            }

            // Recently Completed
            if (recentCompleted.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel(text = "Recently completed")
                        SegmentedGroup {
                            recentCompleted.forEachIndexed { idx, task ->
                                DashboardTaskRow(
                                    index = idx,
                                    count = recentCompleted.size,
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
        }
    }
}

@Composable
private fun NextUpHeroCard(
    nextTask: AcademicTask?,
    course: Course?,
    nowMillis: Long,
    onOpenTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
    onQuickAddTask: () -> Unit,
) {
    val statusColors = LocalStatusColors.current
    if (nextTask == null) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                IconShape(
                    polygon = MaterialShapes.Sunny,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = Icons.Rounded.Check,
                    size = 52.dp,
                    iconSize = 24.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NEXT UP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                    )
                    Text(
                        text = "Nothing urgent right now",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "Add a new assignment, quiz, or exam anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
                FilledTonalIconButton(onClick = onQuickAddTask) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add task")
                }
            }
        }
        return
    }

    val overdue = ScheduleEngine.isOverdue(nextTask, nowMillis)
    val cardColor = if (overdue) statusColors.overdueContainer else MaterialTheme.colorScheme.primaryContainer
    val onCardColor = if (overdue) statusColors.onOverdueContainer else MaterialTheme.colorScheme.onPrimaryContainer
    val badgeBg = if (overdue) statusColors.overdue else MaterialTheme.colorScheme.primary
    val onBadge = if (overdue) statusColors.onOverdue else MaterialTheme.colorScheme.onPrimary

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = cardColor,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenTask(nextTask.id) },
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (overdue) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = statusColors.overdue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = if (overdue) "Overdue • Next up" else "Next up • ${nextTask.activityType.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = onCardColor.copy(alpha = 0.85f),
                    )
                }
                Pill(
                    text = ScheduleEngine.formatCountdown(nextTask.dueEpochMillis, nowMillis),
                    containerColor = badgeBg,
                    contentColor = onBadge,
                )
            }

            Text(
                text = nextTask.title,
                style = MaterialTheme.typography.headlineSmall,
                color = onCardColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (course != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(course.colorArgb)),
                        )
                    }
                    Text(
                        text = buildString {
                            if (course != null) append("${course.code} • ")
                            append(ScheduleEngine.formatDueShort(nextTask.dueEpochMillis))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = onCardColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.width(10.dp))

                Button(
                    onClick = { onToggleTask(nextTask) },
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = badgeBg,
                        contentColor = onBadge,
                    ),
                    modifier = Modifier.height(44.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Done", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun WeeklyProgressCard(
    completed: Int,
    total: Int,
    ratio: Float,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Weekly progress",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (total == 0) "No tasks this week" else "$completed of $total completed",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            LinearWavyProgressIndicator(
                progress = { ratio },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TodayClassRow(
    index: Int,
    count: Int,
    session: ClassSession,
    course: Course?,
    isOngoing: Boolean,
    onClick: () -> Unit,
) {
    val dotColor = Color(course?.colorArgb ?: 0xFF006A65L)
    ListRow(
        index = index,
        count = count,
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
                    .background(dotColor),
            )
        },
        trailing = {
            if (isOngoing) {
                Pill(
                    text = "Now",
                    containerColor = LocalStatusColors.current.classEventContainer,
                    contentColor = LocalStatusColors.current.onClassEventContainer,
                )
            }
        },
        onClick = onClick,
    )
}

@Composable
fun DashboardTaskRow(
    index: Int,
    count: Int,
    task: AcademicTask,
    course: Course?,
    nowMillis: Long,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val overdue = ScheduleEngine.isOverdue(task, nowMillis)
    val courseColor = Color(course?.colorArgb ?: 0xFF006A65L)

    ListRow(
        index = index,
        count = count,
        title = task.title,
        subtitle = buildString {
            if (course != null) append("${course.code} • ")
            append(task.activityType.shortLabel)
            append(" • ")
            append(ScheduleEngine.formatDueShort(task.dueEpochMillis))
        },
        leading = {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (task.isCompleted) "Reopen task" else "Complete task",
                    tint = when {
                        task.isCompleted -> statusColors.success
                        overdue -> statusColors.overdue
                        else -> courseColor
                    },
                )
            }
        },
        trailing = {
            if (task.isCompleted) {
                Pill(
                    text = "Done",
                    containerColor = statusColors.successContainer,
                    contentColor = statusColors.onSuccessContainer,
                )
            } else {
                val pillContainer = when {
                    overdue -> statusColors.overdueContainer
                    task.activityType.isExamLike -> statusColors.examEventContainer
                    else -> statusColors.assignmentEventContainer
                }
                val pillContent = when {
                    overdue -> statusColors.onOverdueContainer
                    task.activityType.isExamLike -> statusColors.onExamEventContainer
                    else -> statusColors.onAssignmentEventContainer
                }
                Pill(
                    text = ScheduleEngine.formatCountdown(task.dueEpochMillis, nowMillis),
                    containerColor = pillContainer,
                    contentColor = pillContent,
                )
            }
        },
        onClick = onOpen,
    )
}

@Composable
private fun CourseChipCard(
    course: Course,
    pendingCount: Int,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(184.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(course.colorArgb)),
                )
                Text(
                    text = course.code,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = course.title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (pendingCount == 0) "All clear" else "$pendingCount pending",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
