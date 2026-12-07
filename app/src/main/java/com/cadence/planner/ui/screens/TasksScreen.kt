package com.cadence.planner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ActivityType
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.Priority
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.domain.TaskFilter
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.EmptyState
import com.cadence.planner.ui.components.FloatingNavSpace
import com.cadence.planner.ui.components.PageTitle
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup
import com.cadence.planner.ui.components.segmentShape
import com.cadence.planner.ui.theme.LocalStatusColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    state: CadenceUiState,
    onOpenTask: (Long) -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (Long) -> Unit,
    onDuplicateTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var selectedCourseId by remember { mutableStateOf<Long?>(null) }
    var selectedType by remember { mutableStateOf<ActivityType?>(null) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val activeExtraFilters = (if (selectedCourseId != null) 1 else 0) + (if (selectedType != null) 1 else 0)
    val activeCourses = state.courses.filter { !it.isArchived }

    val filtered = remember(state.tasks, selectedFilter, selectedCourseId, selectedType, state.nowMillis) {
        ScheduleEngine.filterTasks(
            tasks = state.tasks,
            filter = selectedFilter,
            courseId = selectedCourseId,
            activityType = selectedType,
            nowMillis = state.nowMillis,
        )
    }
    val grouped = remember(filtered, state.nowMillis) {
        ScheduleEngine.groupByDateBucket(filtered, state.nowMillis)
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Filter tasks", style = MaterialTheme.typography.headlineSmall)
                    if (activeExtraFilters > 0) {
                        TextButton(
                            onClick = {
                                selectedCourseId = null
                                selectedType = null
                            },
                        ) { Text("Reset") }
                    }
                }

                if (activeCourses.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Course",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TaskFilterPill(
                                label = "All courses",
                                selected = selectedCourseId == null,
                                onClick = { selectedCourseId = null },
                            )
                            activeCourses.forEach { course ->
                                TaskFilterPill(
                                    label = course.code,
                                    selected = selectedCourseId == course.id,
                                    accentDot = Color(course.colorArgb),
                                    onClick = {
                                        selectedCourseId = if (selectedCourseId == course.id) null else course.id
                                    },
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Activity type",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TaskFilterPill(
                            label = "All types",
                            selected = selectedType == null,
                            onClick = { selectedType = null },
                        )
                        ActivityType.entries.forEach { type ->
                            TaskFilterPill(
                                label = type.label,
                                selected = selectedType == type,
                                onClick = {
                                    selectedType = if (selectedType == type) null else type
                                },
                            )
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Text("Apply filters", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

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
                title = "Tasks",
                subtitle = "${state.stats.pendingTasks} pending • ${state.stats.overdueTasks} overdue",
                trailing = {
                    FilledTonalIconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.size(48.dp),
                    ) {
                        BadgedBox(
                            badge = {
                                if (activeExtraFilters > 0) {
                                    Badge { Text(activeExtraFilters.toString()) }
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.FilterList, contentDescription = "Filter tasks", modifier = Modifier.size(22.dp))
                        }
                    }
                    FilledTonalIconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", modifier = Modifier.size(22.dp))
                    }
                },
            )
        }

        // Single clean horizontal filter row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TaskFilter.entries) { filter ->
                        TaskFilterPill(
                            label = filter.label,
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                        )
                    }
                }

                // Active secondary filter chips (shown only when selected)
                if (activeExtraFilters > 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedCourseId?.let { cid ->
                            val course = state.coursesById[cid]
                            if (course != null) {
                                ActiveFilterChip(
                                    label = course.code,
                                    onClear = { selectedCourseId = null },
                                )
                            }
                        }
                        selectedType?.let { type ->
                            ActiveFilterChip(
                                label = type.label,
                                onClear = { selectedType = null },
                            )
                        }
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.AssignmentTurnedIn,
                    title = "No matching tasks",
                    subtitle = "Try another filter or add a new assignment, quiz, or exam.",
                    polygon = MaterialShapes.Cookie9Sided,
                    action = {
                        Button(
                            onClick = onAddTask,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.height(50.dp),
                            contentPadding = PaddingValues(horizontal = 22.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add task", style = MaterialTheme.typography.labelLarge)
                        }
                    },
                )
            }
        } else {
            grouped.forEach { (bucket, tasks) ->
                item(key = "bucket_${bucket.name}") {
                    Column(
                        modifier = Modifier.animateItem(
                            fadeInSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                            fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SectionLabel("${bucket.label} (${tasks.size})")
                        SegmentedGroup {
                            tasks.forEachIndexed { idx, task ->
                                ProfessionalTaskCard(
                                    index = idx,
                                    count = tasks.size,
                                    task = task,
                                    course = task.courseId?.let { state.coursesById[it] },
                                    nowMillis = state.nowMillis,
                                    onOpen = { onOpenTask(task.id) },
                                    onToggle = { onToggleTask(task) },
                                    onEdit = { onEditTask(task.id) },
                                    onDuplicate = { onDuplicateTask(task.id) },
                                    onDelete = { onDeleteTask(task.id) },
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
private fun TaskFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentDot: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (selected) cs.primary else cs.surfaceContainer,
        contentColor = if (selected) cs.onPrimary else cs.onSurface,
        modifier = Modifier
            .height(42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (accentDot != null) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) cs.onPrimary else accentDot),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    onClear: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClear),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Icon(Icons.Rounded.Close, contentDescription = "Remove filter", modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun ProfessionalTaskCard(
    index: Int,
    count: Int,
    task: AcademicTask,
    course: Course?,
    nowMillis: Long,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val statusColors = LocalStatusColors.current
    val overdue = ScheduleEngine.isOverdue(task, nowMillis)
    val courseColor = Color(course?.colorArgb ?: 0xFF52525BL)

    Surface(
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 10.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Row 1: Checkbox + Full-width Task Title + Overflow Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.RadioButtonUnchecked
                        },
                        contentDescription = if (task.isCompleted) "Reopen" else "Complete",
                        tint = when {
                            task.isCompleted -> statusColors.success
                            overdue -> statusColors.overdue
                            else -> courseColor
                        },
                        modifier = Modifier.size(24.dp),
                    )
                }

                Spacer(Modifier.width(10.dp))

                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "More actions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDuplicate()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            // Row 2: Full-width Course, Activity Type, and Priority (never squeezes or wraps)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (course != null) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(courseColor),
                    )
                    Text(
                        text = course.code,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Pill(
                    text = task.activityType.label,
                    containerColor = if (task.activityType.isExamLike) {
                        statusColors.examEventContainer
                    } else {
                        statusColors.assignmentEventContainer
                    },
                    contentColor = if (task.activityType.isExamLike) {
                        statusColors.onExamEventContainer
                    } else {
                        statusColors.onAssignmentEventContainer
                    },
                )
                if (!task.isCompleted && (task.priority == Priority.HIGH || task.priority == Priority.URGENT)) {
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = task.priority.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (task.priority == Priority.URGENT) statusColors.overdue else statusColors.warning,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            // Row 3: Due Date/Time on Left + Countdown Pill on Right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 46.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = ScheduleEngine.formatDueShort(task.dueEpochMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                Spacer(Modifier.width(10.dp))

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
            }
        }
    }
}
