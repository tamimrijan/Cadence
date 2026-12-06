package com.cadence.planner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.planner.ui.components.FloatingNav
import com.cadence.planner.ui.components.MaxContentWidth
import com.cadence.planner.ui.components.NavTabItem
import com.cadence.planner.ui.screens.CalendarMode
import com.cadence.planner.ui.screens.CalendarScreen
import com.cadence.planner.ui.screens.ClassSessionEditorOverlay
import com.cadence.planner.ui.screens.CourseDetailOverlay
import com.cadence.planner.ui.screens.CourseEditorOverlay
import com.cadence.planner.ui.screens.CoursesScreen
import com.cadence.planner.ui.screens.GlobalSearchOverlay
import com.cadence.planner.ui.screens.HomeScreen
import com.cadence.planner.ui.screens.ProgressStatsOverlay
import com.cadence.planner.ui.screens.SettingsScreen
import com.cadence.planner.ui.screens.TaskDetailOverlay
import com.cadence.planner.ui.screens.TaskEditorOverlay
import com.cadence.planner.ui.screens.TasksScreen
import com.cadence.planner.ui.theme.CadenceTheme

enum class AppTab { HOME, COURSES, CALENDAR, TASKS, SETTINGS }

sealed interface Overlay {
    data class CourseDetail(val courseId: Long) : Overlay
    data class CourseEditor(val courseId: Long? = null) : Overlay
    data class TaskDetail(val taskId: Long) : Overlay
    data class TaskEditor(val taskId: Long? = null, val courseId: Long? = null) : Overlay
    data class ClassSessionEditor(val courseId: Long? = null) : Overlay
    data object Search : Overlay
    data object Stats : Overlay
}

data class DeepLinkRequest(
    val openTaskId: Long? = null,
    val openCourseId: Long? = null,
    val openQuickAdd: Boolean = false,
)

@Composable
fun CadenceRoot(
    viewModel: CadenceViewModel,
    deepLink: DeepLinkRequest? = null,
    onDeepLinkConsumed: () -> Unit = {},
    onRequestNotificationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    initialTab: AppTab = AppTab.HOME,
    initialCalendarMode: CalendarMode = CalendarMode.CALENDAR,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    var selectedTab by remember { mutableStateOf(initialTab) }
    var calendarMode by remember { mutableStateOf(initialCalendarMode) }
    val overlays = remember { mutableStateListOf<Overlay>() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(deepLink) {
        if (deepLink != null) {
            when {
                deepLink.openQuickAdd -> overlays.add(Overlay.TaskEditor())
                deepLink.openTaskId != null && deepLink.openTaskId > 0L -> overlays.add(Overlay.TaskDetail(deepLink.openTaskId))
                deepLink.openCourseId != null && deepLink.openCourseId > 0L -> overlays.add(Overlay.CourseDetail(deepLink.openCourseId))
            }
            onDeepLinkConsumed()
        }
    }

    BackHandler(enabled = overlays.isNotEmpty() || selectedTab != AppTab.HOME) {
        if (overlays.isNotEmpty()) {
            overlays.removeAt(overlays.lastIndex)
        } else {
            selectedTab = AppTab.HOME
        }
    }

    val navItems = remember {
        listOf(
            NavTabItem(AppTab.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
            NavTabItem(AppTab.COURSES, "Courses", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
            NavTabItem(AppTab.CALENDAR, "Calendar", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
            NavTabItem(AppTab.TASKS, "Tasks", Icons.Outlined.TaskAlt, Icons.Filled.TaskAlt),
            NavTabItem(AppTab.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
        )
    }

    CadenceTheme(
        themeMode = state.settings.themeMode,
        dynamicColor = state.settings.dynamicColor,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = MaxContentWidth),
                ) {
                    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    val slideSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
                    val fastSlideSpec = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
                    val scaleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                    val topOverlay = overlays.lastOrNull()

                    AnimatedContent(
                        targetState = topOverlay,
                        transitionSpec = {
                            when {
                                initialState == null && targetState != null -> {
                                    (slideInVertically(slideSpec) { it / 8 } + fadeIn(fadeSpec)) togetherWith
                                        (scaleOut(scaleSpec, targetScale = 0.96f) + fadeOut(fadeSpec))
                                }
                                initialState != null && targetState == null -> {
                                    (scaleIn(scaleSpec, initialScale = 0.96f) + fadeIn(fadeSpec)) togetherWith
                                        (slideOutVertically(slideSpec) { it / 8 } + fadeOut(fadeSpec))
                                }
                                else -> {
                                    (slideInHorizontally(fastSlideSpec) { it / 10 } + fadeIn(fadeSpec)) togetherWith
                                        (slideOutHorizontally(fastSlideSpec) { -it / 10 } + fadeOut(fadeSpec))
                                }
                            }
                        },
                        label = "rootOverlayTransition",
                    ) { overlay ->
                        if (overlay != null) {
                            when (overlay) {
                                is Overlay.CourseDetail -> CourseDetailOverlay(
                                    courseId = overlay.courseId,
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onEditCourse = { overlays.add(Overlay.CourseEditor(it)) },
                                    onArchiveToggle = { viewModel.setCourseArchived(it.id, !it.isArchived) },
                                    onDeleteCourse = { viewModel.deleteCourse(it) },
                                    onAddClassSession = { overlays.add(Overlay.ClassSessionEditor(it)) },
                                    onDeleteClassSession = { viewModel.deleteClassSession(it) },
                                    onAddTaskForCourse = { overlays.add(Overlay.TaskEditor(courseId = it)) },
                                    onOpenTask = { overlays.add(Overlay.TaskDetail(it)) },
                                    onToggleTask = { viewModel.toggleTaskCompleted(it) },
                                )
                                is Overlay.CourseEditor -> CourseEditorOverlay(
                                    courseId = overlay.courseId,
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onSave = { course, sessions -> viewModel.saveCourse(course, sessions) },
                                )
                                is Overlay.TaskDetail -> TaskDetailOverlay(
                                    taskId = overlay.taskId,
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onEdit = { overlays.add(Overlay.TaskEditor(taskId = it)) },
                                    onDuplicate = { viewModel.duplicateTask(it) },
                                    onDelete = { viewModel.deleteTask(it) },
                                    onToggleComplete = { viewModel.toggleTaskCompleted(it) },
                                    onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                )
                                is Overlay.TaskEditor -> TaskEditorOverlay(
                                    taskId = overlay.taskId,
                                    preselectedCourseId = overlay.courseId,
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onSave = { viewModel.saveTask(it) },
                                )
                                is Overlay.ClassSessionEditor -> ClassSessionEditorOverlay(
                                    preselectedCourseId = overlay.courseId,
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onSave = { viewModel.saveClassSessions(it) },
                                )
                                Overlay.Search -> GlobalSearchOverlay(
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                    onOpenTask = { overlays.add(Overlay.TaskDetail(it)) },
                                    onToggleTask = { viewModel.toggleTaskCompleted(it) },
                                )
                                Overlay.Stats -> ProgressStatsOverlay(
                                    state = state,
                                    onBack = { overlays.removeLastOrNull() },
                                    onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                )
                            }
                        } else {
                            Scaffold(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                                snackbarHost = {
                                    SnackbarHost(
                                        hostState = snackbarHostState,
                                        modifier = Modifier.padding(bottom = 84.dp),
                                    )
                                },
                                floatingActionButton = {
                                    if (selectedTab == AppTab.HOME || selectedTab == AppTab.TASKS) {
                                        FloatingActionButton(
                                            onClick = { overlays.add(Overlay.TaskEditor()) },
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(bottom = 90.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Quick add task")
                                        }
                                    }
                                },
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            val forward = targetState.ordinal >= initialState.ordinal
                                            val dir = if (forward) 1 else -1
                                            (slideInHorizontally(fastSlideSpec) { dir * (it / 16) } + fadeIn(fadeSpec)) togetherWith
                                                (slideOutHorizontally(fastSlideSpec) { -dir * (it / 16) } + fadeOut(fadeSpec))
                                        },
                                        label = "tabContent",
                                    ) { tab ->
                                        when (tab) {
                                            AppTab.HOME -> HomeScreen(
                                                state = state,
                                                onOpenTask = { overlays.add(Overlay.TaskDetail(it)) },
                                                onToggleTask = { viewModel.toggleTaskCompleted(it) },
                                                onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                                onQuickAddTask = { overlays.add(Overlay.TaskEditor()) },
                                                onOpenSearch = { overlays.add(Overlay.Search) },
                                                onOpenStats = { overlays.add(Overlay.Stats) },
                                                onOpenTasksTab = { selectedTab = AppTab.TASKS },
                                                onOpenTimetable = {
                                                    calendarMode = CalendarMode.TIMETABLE
                                                    selectedTab = AppTab.CALENDAR
                                                },
                                                onAddCourse = { overlays.add(Overlay.CourseEditor()) },
                                                onRequestNotificationPermission = onRequestNotificationPermission,
                                                onDismissNotificationBanner = {
                                                    viewModel.updateSettings { it.copy(notificationBannerDismissed = true) }
                                                },
                                            )
                                            AppTab.COURSES -> CoursesScreen(
                                                state = state,
                                                onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                                onAddCourse = { overlays.add(Overlay.CourseEditor()) },
                                            )
                                            AppTab.CALENDAR -> CalendarScreen(
                                                state = state,
                                                initialMode = calendarMode,
                                                onOpenTask = { overlays.add(Overlay.TaskDetail(it)) },
                                                onToggleTask = { viewModel.toggleTaskCompleted(it) },
                                                onOpenCourse = { overlays.add(Overlay.CourseDetail(it)) },
                                                onAddClassSession = { overlays.add(Overlay.ClassSessionEditor()) },
                                                onDeleteClassSession = { viewModel.deleteClassSession(it) },
                                                onQuickAddTask = { overlays.add(Overlay.TaskEditor()) },
                                            )
                                            AppTab.TASKS -> TasksScreen(
                                                state = state,
                                                onOpenTask = { overlays.add(Overlay.TaskDetail(it)) },
                                                onAddTask = { overlays.add(Overlay.TaskEditor()) },
                                                onEditTask = { overlays.add(Overlay.TaskEditor(taskId = it)) },
                                                onDuplicateTask = { viewModel.duplicateTask(it) },
                                                onDeleteTask = { viewModel.deleteTask(it) },
                                                onToggleTask = { viewModel.toggleTaskCompleted(it) },
                                                onOpenSearch = { overlays.add(Overlay.Search) },
                                            )
                                            AppTab.SETTINGS -> SettingsScreen(
                                                state = state,
                                                onUpdateSettings = { viewModel.updateSettings(it) },
                                                onExportJson = { viewModel.exportBackupJson() },
                                                onImportJson = { raw, replace -> viewModel.importBackupJson(raw, replace) },
                                                onLoadDemo = { viewModel.seedDemoSemester() },
                                                onClearAll = { viewModel.clearAllData() },
                                                onOpenStats = { overlays.add(Overlay.Stats) },
                                                onRequestNotificationPermission = onRequestNotificationPermission,
                                                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                                                onMessage = { viewModel.showMessage(it) },
                                            )
                                        }
                                    }

                                    FloatingNav(
                                        items = navItems,
                                        selected = selectedTab,
                                        onSelect = { selectedTab = it },
                                        modifier = Modifier.align(Alignment.BottomCenter),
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
