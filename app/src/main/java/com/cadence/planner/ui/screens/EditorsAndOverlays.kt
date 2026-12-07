package com.cadence.planner.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.cadence.planner.domain.AcademicTask
import com.cadence.planner.domain.ActivityType
import com.cadence.planner.domain.ClassSession
import com.cadence.planner.domain.Course
import com.cadence.planner.domain.Priority
import com.cadence.planner.domain.ReminderPreset
import com.cadence.planner.domain.ScheduleEngine
import com.cadence.planner.domain.TaskReminder
import com.cadence.planner.ui.CadenceUiState
import com.cadence.planner.ui.components.EmptyState
import com.cadence.planner.ui.components.ListRow
import com.cadence.planner.ui.components.NoticeCard
import com.cadence.planner.ui.components.Pill
import com.cadence.planner.ui.components.ScreenPadding
import com.cadence.planner.ui.components.SectionLabel
import com.cadence.planner.ui.components.SegmentedGroup
import com.cadence.planner.ui.components.StatTile
import com.cadence.planner.ui.theme.CoursePalette
import com.cadence.planner.ui.theme.LocalStatusColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@Composable
private fun OverlayTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) trailing()
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentDot: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val containerColor by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.surfaceContainerHigh,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.onSurface,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "pillFg",
    )
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.95f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pillScale",
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (accentDot != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (selected) cs.onPrimary else accentDot),
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Brings a focused text field cleanly above the soft keyboard on real Android devices.
 */
@Composable
private fun Modifier.bringIntoViewOnFocus(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent { state ->
            if (state.isFocused) {
                scope.launch {
                    delay(180L)
                    requester.bringIntoView()
                }
            }
        }
}

@Composable
private fun PickerTile(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

// ============================================================
// 1. TASK DETAIL OVERLAY
// ============================================================

@Composable
fun TaskDetailOverlay(
    taskId: Long,
    state: CadenceUiState,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDuplicate: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleComplete: (AcademicTask) -> Unit,
    onOpenCourse: (Long) -> Unit,
) {
    val task = state.tasks.firstOrNull { it.id == taskId }
    if (task == null) {
        onBack()
        return
    }
    val course = task.courseId?.let { state.coursesById[it] }
    val statusColors = LocalStatusColors.current
    val overdue = ScheduleEngine.isOverdue(task, state.nowMillis)
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete task?") },
            text = { Text("\"${task.title}\" and its reminders will be removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(task.id)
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
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            OverlayTopBar(
                title = task.activityType.label,
                onBack = onBack,
                trailing = {
                    Row {
                        IconButton(onClick = { onEdit(task.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                        }
                        IconButton(onClick = {
                            onDuplicate(task.id)
                            onBack()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate task")
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete task")
                        }
                    }
                },
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = when {
                    task.isCompleted -> statusColors.successContainer
                    overdue -> statusColors.overdueContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Pill(
                            text = if (task.isCompleted) "Completed" else ScheduleEngine.formatCountdown(task.dueEpochMillis, state.nowMillis),
                            containerColor = when {
                                task.isCompleted -> statusColors.success
                                overdue -> statusColors.overdue
                                else -> MaterialTheme.colorScheme.primary
                            },
                            contentColor = when {
                                task.isCompleted -> statusColors.onSuccess
                                overdue -> statusColors.onOverdue
                                else -> MaterialTheme.colorScheme.onPrimary
                            },
                        )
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
                        Pill(text = "${task.priority.label} priority")
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Due ${ScheduleEngine.formatDueShort(task.dueEpochMillis)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { onToggleComplete(task) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (task.isCompleted) "Reopen task" else "Mark as completed",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        if (course != null) {
            item {
                SegmentedGroup {
                    ListRow(
                        index = 0,
                        count = 1,
                        title = "${course.code}: ${course.title}",
                        subtitle = course.instructor.ifBlank { "Tap to open course" },
                        leading = {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(course.colorArgb)),
                            )
                        },
                        onClick = { onOpenCourse(course.id) },
                    )
                }
            }
        }

        if (task.description.isNotBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Description and instructions")
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
        }

        if (task.personalNotes.isNotBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Personal notes")
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = task.personalNotes,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }
        }

        if (task.referenceLink.isNotBlank()) {
            item {
                SegmentedGroup {
                    ListRow(
                        index = 0,
                        count = 1,
                        title = "Reference link",
                        subtitle = task.referenceLink,
                        leading = { Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(22.dp)) },
                        onClick = {
                            runCatching {
                                val url = if (task.referenceLink.startsWith("http")) {
                                    task.referenceLink
                                } else {
                                    "https://${task.referenceLink}"
                                }
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Reminders (${task.reminders.size})")
                if (task.reminders.isEmpty()) {
                    Text(
                        text = "No reminders set for this task.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    SegmentedGroup {
                        task.reminders.forEachIndexed { idx, r ->
                            ListRow(
                                index = idx,
                                count = task.reminders.size,
                                title = ReminderPreset.labelFor(r.offsetMinutes),
                                subtitle = ScheduleEngine.formatDueShort(r.triggerMillis(task.dueEpochMillis)),
                                leading = { Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(22.dp)) },
                                trailing = {
                                    if (r.isFired) Pill("Sent")
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// 2. SPACIOUS, STRUCTURED TASK EDITOR OVERLAY
// ============================================================

@Composable
fun TaskEditorOverlay(
    taskId: Long?,
    preselectedCourseId: Long?,
    state: CadenceUiState,
    onBack: () -> Unit,
    onSave: (AcademicTask) -> Unit,
) {
    val existing = remember(taskId, state.tasks) {
        taskId?.let { id -> state.tasks.firstOrNull { it.id == id } }
    }
    val zone = ZoneId.systemDefault()
    val initialZdt = remember(existing) {
        if (existing != null) {
            Instant.ofEpochMilli(existing.dueEpochMillis).atZone(zone)
        } else {
            LocalDate.now(zone).plusDays(1).atTime(LocalTime.of(23, 59)).atZone(zone)
        }
    }

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var selectedCourseId by remember { mutableStateOf(existing?.courseId ?: preselectedCourseId) }
    var activityType by remember { mutableStateOf(existing?.activityType ?: ActivityType.ASSIGNMENT) }
    var priority by remember { mutableStateOf(existing?.priority ?: Priority.MEDIUM) }
    var dueDate by remember { mutableStateOf(initialZdt.toLocalDate()) }
    var dueHour by remember { mutableIntStateOf(initialZdt.hour) }
    var dueMinute by remember { mutableIntStateOf(initialZdt.minute) }
    var referenceLink by remember { mutableStateOf(existing?.referenceLink ?: "") }
    var personalNotes by remember { mutableStateOf(existing?.personalNotes ?: "") }

    val selectedOffsets = remember {
        mutableStateListOf<Long>().apply {
            if (existing != null) {
                addAll(existing.reminders.map { it.offsetMinutes })
            } else {
                add(state.settings.defaultReminderMinutes)
            }
        }
    }
    var customMinutesText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            dueDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = dueHour,
            initialMinute = dueMinute,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Due time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dueHour = timePickerState.hour
                        dueMinute = timePickerState.minute
                        showTimePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
        )
    }

    val activeCourses = state.courses.filter { !it.isArchived }
    val today = LocalDate.now(zone)
    val statusColors = LocalStatusColors.current

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 12.dp,
                bottom = 32.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        OverlayTopBar(
            title = if (existing == null) "New Task" else "Edit Task",
            onBack = onBack,
        )

        // Section 1: Title & Course
        FormSectionCard(title = "Task details") {
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = false
                },
                label = { Text("Task title") },
                placeholder = { Text("e.g. Chapter 4 Quiz or Lab Report") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Please enter a title for this task.") }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )

            if (activeCourses.isNotEmpty()) {
                Text(
                    text = "Course",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        SelectablePill(
                            label = "General",
                            selected = selectedCourseId == null,
                            onClick = { selectedCourseId = null },
                        )
                    }
                    items(activeCourses, key = { it.id }) { c ->
                        SelectablePill(
                            label = c.code,
                            selected = selectedCourseId == c.id,
                            accentDot = Color(c.colorArgb),
                            onClick = { selectedCourseId = c.id },
                        )
                    }
                }
            }
        }

        // Section 2: Activity Type
        FormSectionCard(title = "Activity type") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ActivityType.entries) { type ->
                    SelectablePill(
                        label = type.label,
                        selected = activityType == type,
                        onClick = { activityType = type },
                    )
                }
            }
        }

        // Section 3: Due Date & Time
        FormSectionCard(title = "Due date and time") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(
                    listOf(
                        "Today" to today,
                        "Tomorrow" to today.plusDays(1),
                        "In 3 days" to today.plusDays(3),
                        "Next week" to today.plusDays(7),
                    ),
                ) { (label, date) ->
                    SelectablePill(
                        label = label,
                        selected = dueDate == date,
                        onClick = { dueDate = date },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PickerTile(
                    label = "Date",
                    value = ScheduleEngine.formatDateShort(dueDate),
                    icon = Icons.Outlined.CalendarToday,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f),
                )
                PickerTile(
                    label = "Time",
                    value = ScheduleEngine.formatMinutesOfDay(dueHour * 60 + dueMinute),
                    icon = Icons.Outlined.AccessTime,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Section 4: Priority
        FormSectionCard(title = "Priority") {
            val priorityRows = listOf(
                listOf(Priority.LOW, Priority.MEDIUM),
                listOf(Priority.HIGH, Priority.URGENT),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                priorityRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { p ->
                            val dotColor = when (p) {
                                Priority.LOW -> statusColors.success
                                Priority.MEDIUM -> MaterialTheme.colorScheme.primary
                                Priority.HIGH -> statusColors.warning
                                Priority.URGENT -> statusColors.overdue
                            }
                            SelectablePill(
                                label = p.label,
                                selected = priority == p,
                                accentDot = dotColor,
                                onClick = { priority = p },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Section 5: Reminders
        FormSectionCard(title = "Reminders") {
            val presetPairs = ReminderPreset.entries.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presetPairs.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { preset ->
                            val active = preset.offsetMinutes in selectedOffsets
                            SelectablePill(
                                label = preset.label,
                                selected = active,
                                onClick = {
                                    if (active) selectedOffsets.remove(preset.offsetMinutes)
                                    else selectedOffsets.add(preset.offsetMinutes)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            val customOffsets = selectedOffsets.filter { off ->
                ReminderPreset.entries.none { it.offsetMinutes == off }
            }
            AnimatedVisibility(
                visible = customOffsets.isNotEmpty(),
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(customOffsets) { customOff ->
                        SelectablePill(
                            label = "${ReminderPreset.labelFor(customOff)} ×",
                            selected = true,
                            onClick = { selectedOffsets.remove(customOff) },
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = customMinutesText,
                    onValueChange = { customMinutesText = it.filter(Char::isDigit) },
                    label = { Text("Custom minutes before") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewOnFocus(),
                )
                FilledTonalButton(
                    onClick = {
                        val mins = customMinutesText.toLongOrNull()
                        if (mins != null && mins > 0L && mins !in selectedOffsets) {
                            selectedOffsets.add(mins)
                            customMinutesText = ""
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.height(54.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    Text("Add", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Section 6: Description, Link & Notes
        FormSectionCard(title = "Notes and links") {
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description or instructions") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = referenceLink,
                onValueChange = { referenceLink = it },
                label = { Text("Attachment or reference link") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = personalNotes,
                onValueChange = { personalNotes = it },
                label = { Text("Personal notes") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
        }

        // Primary Save Button
        Button(
            onClick = {
                if (title.isBlank()) {
                    titleError = true
                    return@Button
                }
                val dueMillis = dueDate.atTime(LocalTime.of(dueHour, dueMinute))
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
                val task = AcademicTask(
                    id = existing?.id ?: 0L,
                    courseId = selectedCourseId,
                    title = title.trim(),
                    description = description.trim(),
                    activityType = activityType,
                    dueEpochMillis = dueMillis,
                    priority = priority,
                    isCompleted = existing?.isCompleted ?: false,
                    completedAt = existing?.completedAt,
                    referenceLink = referenceLink.trim(),
                    personalNotes = personalNotes.trim(),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    reminders = selectedOffsets.distinct().map { off ->
                        TaskReminder(offsetMinutes = off, isFired = false)
                    },
                )
                onSave(task)
                onBack()
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
        ) {
            Text(
                text = if (existing == null) "Save task" else "Update task",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

// ============================================================
// 3. COURSE EDITOR OVERLAY (SPACIOUS CARD FORM)
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseEditorOverlay(
    courseId: Long?,
    state: CadenceUiState,
    onBack: () -> Unit,
    onSave: (Course, List<ClassSession>) -> Unit,
) {
    val existing = remember(courseId, state.courses) {
        courseId?.let { id -> state.courses.firstOrNull { it.id == id } }
    }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var code by remember { mutableStateOf(existing?.code ?: "") }
    var instructor by remember { mutableStateOf(existing?.instructor ?: "") }
    var creditText by remember { mutableStateOf(existing?.creditHours?.toString() ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var colorArgb by remember { mutableLongStateOf(existing?.colorArgb ?: CoursePalette.first()) }
    var titleError by remember { mutableStateOf(false) }

    val draftSessions = remember(courseId) {
        mutableStateListOf<ClassSession>().apply {
            if (courseId != null) {
                addAll(state.sessions.filter { it.courseId == courseId })
            }
        }
    }
    var newDay by remember { mutableIntStateOf(1) }
    var newStartHour by remember { mutableIntStateOf(9) }
    var newStartMin by remember { mutableIntStateOf(0) }
    var newEndHour by remember { mutableIntStateOf(10) }
    var newEndMin by remember { mutableIntStateOf(30) }
    var newRoom by remember { mutableStateOf("") }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    if (pickingStart || pickingEnd) {
        val tState = rememberTimePickerState(
            initialHour = if (pickingStart) newStartHour else newEndHour,
            initialMinute = if (pickingStart) newStartMin else newEndMin,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = {
                pickingStart = false
                pickingEnd = false
            },
            title = { Text(if (pickingStart) "Class start time" else "Class end time") },
            text = { TimePicker(state = tState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pickingStart) {
                            newStartHour = tState.hour
                            newStartMin = tState.minute
                        } else {
                            newEndHour = tState.hour
                            newEndMin = tState.minute
                        }
                        pickingStart = false
                        pickingEnd = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingStart = false
                        pickingEnd = false
                    },
                ) { Text("Cancel") }
            },
        )
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 12.dp,
                bottom = 32.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        OverlayTopBar(
            title = if (existing == null) "New Course" else "Edit Course",
            onBack = onBack,
        )

        FormSectionCard(title = "Course information") {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it },
                label = { Text("Course code (e.g. ENG 6102)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    titleError = false
                },
                label = { Text("Course title") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Please enter a course title.") }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Instructor") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.5f)
                        .bringIntoViewOnFocus(),
                )
                OutlinedTextField(
                    value = creditText,
                    onValueChange = { creditText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Credits") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.8f)
                        .bringIntoViewOnFocus(),
                )
            }
        }

        FormSectionCard(title = "Course color") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CoursePalette.forEach { argb ->
                    val selected = argb == colorArgb
                    val swatchScale by animateFloatAsState(
                        targetValue = if (selected) 1.12f else 1f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "swatchScale",
                    )
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = swatchScale
                                scaleY = swatchScale
                            }
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .then(
                                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onBackground, CircleShape)
                                else Modifier,
                            )
                            .clickable { colorArgb = argb },
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = selected,
                            enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                            exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                        ) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Selected color",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }

        FormSectionCard(title = "Weekly class schedule (${draftSessions.size})") {
            AnimatedVisibility(
                visible = draftSessions.isNotEmpty(),
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                SegmentedGroup {
                    draftSessions.forEachIndexed { idx, s ->
                        key("${s.dayOfWeek}_${s.startMinute}_${s.endMinute}_${s.room}_$idx") {
                            ListRow(
                                index = idx,
                                count = draftSessions.size,
                                title = ScheduleEngine.fullDayName(s.dayOfWeek),
                                subtitle = buildString {
                                    append(ScheduleEngine.formatSessionRange(s))
                                    if (s.room.isNotBlank()) append(" • Room ${s.room}")
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                trailing = {
                                    IconButton(onClick = { draftSessions.removeAt(idx) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove session")
                                    }
                                },
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((1..7).toList()) { day ->
                    SelectablePill(
                        label = ScheduleEngine.shortDayName(day),
                        selected = newDay == day,
                        onClick = { newDay = day },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickerTile(
                    label = "Start",
                    value = ScheduleEngine.formatMinutesOfDay(newStartHour * 60 + newStartMin),
                    icon = Icons.Outlined.AccessTime,
                    onClick = { pickingStart = true },
                    modifier = Modifier.weight(1f),
                )
                PickerTile(
                    label = "End",
                    value = ScheduleEngine.formatMinutesOfDay(newEndHour * 60 + newEndMin),
                    icon = Icons.Outlined.AccessTime,
                    onClick = { pickingEnd = true },
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = newRoom,
                    onValueChange = { newRoom = it },
                    label = { Text("Room number") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewOnFocus(),
                )
                FilledTonalButton(
                    onClick = {
                        val startM = newStartHour * 60 + newStartMin
                        val endM = newEndHour * 60 + newEndMin
                        if (endM > startM) {
                            draftSessions += ClassSession(
                                courseId = existing?.id ?: 0L,
                                dayOfWeek = newDay,
                                startMinute = startM,
                                endMinute = endM,
                                room = newRoom.trim(),
                            )
                            newRoom = ""
                        }
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.height(54.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        FormSectionCard(title = "Notes") {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Syllabus, grading, or portal info") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewOnFocus(),
            )
        }

        Button(
            onClick = {
                if (title.isBlank()) {
                    titleError = true
                    return@Button
                }
                val course = Course(
                    id = existing?.id ?: 0L,
                    title = title.trim(),
                    code = code.trim().ifEmpty { title.trim().take(6).uppercase() },
                    instructor = instructor.trim(),
                    colorArgb = colorArgb,
                    creditHours = creditText.toDoubleOrNull(),
                    notes = notes.trim(),
                    isArchived = existing?.isArchived ?: false,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                )
                onSave(course, draftSessions.toList())
                onBack()
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
        ) {
            Text(
                text = if (existing == null) "Save course" else "Update course",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

// ============================================================
// 4. CLASS SESSION EDITOR OVERLAY
// ============================================================

@Composable
fun ClassSessionEditorOverlay(
    preselectedCourseId: Long?,
    state: CadenceUiState,
    onBack: () -> Unit,
    onSave: (List<ClassSession>) -> Unit,
) {
    val activeCourses = state.courses.filter { !it.isArchived }
    var selectedCourseId by remember {
        mutableStateOf(preselectedCourseId ?: activeCourses.firstOrNull()?.id)
    }
    val selectedDays = remember { mutableStateListOf(1) }
    var startHour by remember { mutableIntStateOf(9) }
    var startMin by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(10) }
    var endMin by remember { mutableIntStateOf(30) }
    var room by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    if (pickingStart || pickingEnd) {
        val tState = rememberTimePickerState(
            initialHour = if (pickingStart) startHour else endHour,
            initialMinute = if (pickingStart) startMin else endMin,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = {
                pickingStart = false
                pickingEnd = false
            },
            title = { Text(if (pickingStart) "Start time" else "End time") },
            text = { TimePicker(state = tState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (pickingStart) {
                            startHour = tState.hour
                            startMin = tState.minute
                        } else {
                            endHour = tState.hour
                            endMin = tState.minute
                        }
                        pickingStart = false
                        pickingEnd = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pickingStart = false
                        pickingEnd = false
                    },
                ) { Text("Cancel") }
            },
        )
    }

    val startTotal = startHour * 60 + startMin
    val endTotal = endHour * 60 + endMin
    val candidateSessions = if (selectedCourseId != null && endTotal > startTotal) {
        selectedDays.map { day ->
            ClassSession(
                courseId = selectedCourseId!!,
                dayOfWeek = day,
                startMinute = startTotal,
                endMinute = endTotal,
                room = room.trim(),
                notes = notes.trim(),
            )
        }
    } else emptyList()

    val previewConflicts = remember(candidateSessions, state.sessions) {
        val activeIds = activeCourses.map { it.id }.toSet()
        val combined = state.sessions.filter { it.courseId in activeIds } + candidateSessions
        ScheduleEngine.detectConflicts(combined)
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(
                start = ScreenPadding,
                end = ScreenPadding,
                top = 12.dp,
                bottom = 32.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        OverlayTopBar(title = "Add Weekly Class", onBack = onBack)

        if (activeCourses.isEmpty()) {
            NoticeCard(
                title = "Add a course first",
                body = "Create at least one course before scheduling recurring classes.",
                icon = Icons.Rounded.WarningAmber,
            )
        } else {
            FormSectionCard(title = "Course") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activeCourses, key = { it.id }) { c ->
                        SelectablePill(
                            label = "${c.code}: ${c.title}",
                            selected = selectedCourseId == c.id,
                            accentDot = Color(c.colorArgb),
                            onClick = { selectedCourseId = c.id },
                        )
                    }
                }
            }

            FormSectionCard(title = "Weekdays") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items((1..7).toList()) { day ->
                        val active = day in selectedDays
                        SelectablePill(
                            label = ScheduleEngine.shortDayName(day),
                            selected = active,
                            onClick = {
                                if (active && selectedDays.size > 1) selectedDays.remove(day)
                                else if (!active) selectedDays.add(day)
                            },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PickerTile(
                        label = "Start time",
                        value = ScheduleEngine.formatMinutesOfDay(startTotal),
                        icon = Icons.Outlined.AccessTime,
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f),
                    )
                    PickerTile(
                        label = "End time",
                        value = ScheduleEngine.formatMinutesOfDay(endTotal),
                        icon = Icons.Outlined.AccessTime,
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            AnimatedVisibility(
                visible = endTotal <= startTotal || previewConflicts.size > state.conflicts.size,
                enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn(),
                exit = shrinkVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeOut(),
            ) {
                if (endTotal <= startTotal) {
                    NoticeCard(
                        title = "Check class times",
                        body = "End time must be after start time.",
                        icon = Icons.Rounded.WarningAmber,
                        containerColor = LocalStatusColors.current.overdueContainer,
                        contentColor = LocalStatusColors.current.onOverdueContainer,
                    )
                } else {
                    NoticeCard(
                        title = "Schedule overlap warning",
                        body = "This class overlaps with an existing class in your weekly timetable. You can still save it if needed.",
                        icon = Icons.Rounded.WarningAmber,
                        containerColor = LocalStatusColors.current.warningContainer,
                        contentColor = LocalStatusColors.current.onWarningContainer,
                    )
                }
            }

            FormSectionCard(title = "Location and notes") {
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Classroom or room number") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bringIntoViewOnFocus(),
                )
            }

            Button(
                onClick = {
                    if (candidateSessions.isNotEmpty()) {
                        onSave(candidateSessions)
                        onBack()
                    }
                },
                enabled = candidateSessions.isNotEmpty(),
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
            ) {
                Text("Save class", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// ============================================================
// 5. GLOBAL SEARCH OVERLAY
// ============================================================

@Composable
fun GlobalSearchOverlay(
    state: CadenceUiState,
    onBack: () -> Unit,
    onOpenCourse: (Long) -> Unit,
    onOpenTask: (Long) -> Unit,
    onToggleTask: (AcademicTask) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, state.courses, state.tasks, state.nowMillis) {
        ScheduleEngine.search(query, state.courses, state.tasks, state.nowMillis)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            OverlayTopBar(title = "Search", onBack = onBack)
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Courses, exams, quizzes, notes") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (query.isBlank()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "Find anything fast",
                    subtitle = "Search across course codes, instructors, assignments, quizzes, exams, and personal notes.",
                    polygon = MaterialShapes.Cookie6Sided,
                )
            }
        } else if (results.courses.isEmpty() && results.tasks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Outlined.Search,
                    title = "No matches for \"$query\"",
                    subtitle = "Try a course code, exam title, or keyword from your notes.",
                    polygon = MaterialShapes.Cookie6Sided,
                )
            }
        } else {
            if (results.courses.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Courses (${results.courses.size})")
                        SegmentedGroup {
                            results.courses.forEachIndexed { idx, course ->
                                ListRow(
                                    index = idx,
                                    count = results.courses.size,
                                    title = "${course.code}: ${course.title}",
                                    subtitle = course.instructor.ifBlank { course.notes.take(60) },
                                    leading = {
                                        Box(
                                            Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(Color(course.colorArgb)),
                                        )
                                    },
                                    onClick = { onOpenCourse(course.id) },
                                )
                            }
                        }
                    }
                }
            }
            if (results.tasks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("Tasks and Exams (${results.tasks.size})")
                        SegmentedGroup {
                            results.tasks.forEachIndexed { idx, task ->
                                DashboardTaskRow(
                                    index = idx,
                                    count = results.tasks.size,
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

// ============================================================
// 6. ACADEMIC PROGRESS & STATISTICS OVERLAY
// ============================================================

@Composable
fun ProgressStatsOverlay(
    state: CadenceUiState,
    onBack: () -> Unit,
    onOpenCourse: (Long) -> Unit,
) {
    val stats = state.stats
    val statusColors = LocalStatusColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            OverlayTopBar(title = "Academic Progress", onBack = onBack)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    value = stats.activeCourses.toString(),
                    label = "Active courses",
                    icon = Icons.Outlined.School,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = stats.pendingTasks.toString(),
                    label = "Pending tasks",
                    icon = Icons.AutoMirrored.Outlined.Assignment,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    value = stats.completedTasks.toString(),
                    label = "Completed",
                    icon = Icons.Outlined.CheckCircle,
                    accent = statusColors.success,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = stats.overdueTasks.toString(),
                    label = "Overdue",
                    icon = Icons.Rounded.WarningAmber,
                    accent = if (stats.overdueTasks > 0) statusColors.overdue else MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = if (stats.overdueTasks > 0) statusColors.overdueContainer else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatTile(
                    value = stats.upcomingQuizzes.toString(),
                    label = "Upcoming quizzes",
                    icon = Icons.Outlined.Quiz,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = stats.upcomingExams.toString(),
                    label = "Upcoming exams",
                    icon = Icons.Outlined.CalendarToday,
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Weekly Completion Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Last 7 days completion", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${(stats.weeklyCompletionRatio * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearWavyProgressIndicator(
                        progress = { stats.weeklyCompletionRatio },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "${stats.weeklyCompleted} completed out of ${stats.weeklyTotal} tasks due in the past 7 days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Tasks by Course
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel("Tasks by course")
                if (stats.courseDistribution.isEmpty()) {
                    Text(
                        text = "Add courses and tasks to see how your workload is spread out.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    val maxTotal = stats.courseDistribution
                        .maxOfOrNull { it.pendingCount + it.completedCount }
                        ?.coerceAtLeast(1) ?: 1

                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            stats.courseDistribution.forEach { dist ->
                                val total = dist.pendingCount + dist.completedCount
                                val fraction = total.toFloat() / maxTotal.toFloat()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenCourse(dist.courseId) },
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Box(
                                                Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(dist.colorArgb)),
                                            )
                                            Text(
                                                text = "${dist.courseCode}: ${dist.courseTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${dist.pendingCount} due, ${dist.completedCount} done",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        color = Color(dist.colorArgb),
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(CircleShape),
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
