package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Assignment
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.data.UiState
import com.example.ui.components.AlertsSheet
import com.example.ui.components.AssignmentSheet
import com.example.ui.components.ClassSessionSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ExamSheet
import com.example.ui.components.FocusTimerSheet
import com.example.ui.components.QuickAddSheet
import com.example.ui.screens.AssignmentsScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.TodayScreen
import com.example.util.AppLanguage
import com.example.util.CalendarHelper
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings
import com.example.viewmodel.StudentReminderViewModel

private enum class AppTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TODAY("today", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    TIMETABLE("timetable", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TASKS("tasks", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment),
    EXAMS("exams", Icons.Filled.School, Icons.Outlined.School),
    SETTINGS("settings", Icons.Filled.Settings, Icons.Outlined.Settings),
}

private sealed interface ActiveSheet {
    data object QuickAdd : ActiveSheet
    data object Alerts : ActiveSheet
    data object FocusTimer : ActiveSheet
    data class ClassForm(val existing: ClassSession?, val defaultDay: Int) : ActiveSheet
    data class AssignmentForm(val existing: Assignment?) : ActiveSheet
    data class ExamForm(val existing: Exam?) : ActiveSheet
}

private sealed interface PendingDelete {
    data class ClassItem(val session: ClassSession) : PendingDelete
    data class AssignmentItem(val assignment: Assignment) : PendingDelete
    data class ExamItem(val exam: Exam) : PendingDelete
    data class ClearCompleted(val count: Int) : PendingDelete
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    viewModel: StudentReminderViewModel,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val classesState by viewModel.classesState.collectAsStateWithLifecycle()
    val assignmentsState by viewModel.assignmentsState.collectAsStateWithLifecycle()
    val examsState by viewModel.examsState.collectAsStateWithLifecycle()
    val localItemCount by viewModel.localItemCount.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val isSyncingLocal by viewModel.isSyncingLocal.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.TODAY) }
    var activeSheet by remember { mutableStateOf<ActiveSheet?>(null) }
    var pendingDelete by remember { mutableStateOf<PendingDelete?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
    }

    // Ask once gently for notification permission on Android 13+ when entering the planner
    var requestedPermOnce by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!requestedPermOnce && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestedPermOnce = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestNotificationIfNeeded(reminderEnabled: Boolean) {
        if (reminderEnabled && !hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back button on secondary tabs returns cleanly to Today
    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    val profile = (profileState as? UiState.Success)?.data
    val defaultReminderMinutes = profile?.defaultReminderMinutes ?: 15L
    val displayName = profile?.displayName?.ifBlank { null }
        ?: currentUser?.displayName?.ifBlank { null }
        ?: currentUser?.email?.substringBefore("@")?.ifBlank { null }
        ?: strings.defaultStudentName

    val nowMillis = remember(classesState, assignmentsState, examsState) { System.currentTimeMillis() }
    val todayIso = remember { DateTimeUtils.currentIsoDayOfWeek() }
    val currentMinutes = remember(classesState) { DateTimeUtils.currentMinutesOfDay() }

    val allClasses = (classesState as? UiState.Success)?.data.orEmpty()
    val allAssignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val allExams = (examsState as? UiState.Success)?.data.orEmpty()

    val completedTasksCount = remember(allAssignments) { allAssignments.count { it.completed } }
    val overdueAssignments = remember(allAssignments, nowMillis) {
        allAssignments.filter { it.overdueAt(nowMillis) }.sortedBy { it.dueDateMillis }
    }
    val remainingClassesToday = remember(allClasses, todayIso, currentMinutes) {
        allClasses.filter { it.dayOfWeek.toInt() == todayIso && it.endMinutes > currentMinutes }
            .sortedBy { it.startMinutes }
    }
    val approachingExams = remember(allExams, nowMillis) {
        val sevenDaysMs = 7L * 86_400_000L
        allExams.filter { !it.pastAt(nowMillis) && (it.examDateMillis - nowMillis) <= sevenDaysMs }
            .sortedBy { it.examDateMillis }
    }
    val totalAlertsCount = overdueAssignments.size + approachingExams.size + remainingClassesToday.size

    fun tabLabel(tab: AppTab): String = when (tab) {
        AppTab.TODAY -> strings.tabToday
        AppTab.TIMETABLE -> strings.tabTimetable
        AppTab.TASKS -> strings.tabTasks
        AppTab.EXAMS -> strings.tabExams
        AppTab.SETTINGS -> strings.tabSettings
    }

    val onFabClick = {
        activeSheet = when (currentTab) {
            AppTab.TODAY -> ActiveSheet.QuickAdd
            AppTab.TIMETABLE -> ActiveSheet.ClassForm(null, DateTimeUtils.currentIsoDayOfWeek())
            AppTab.TASKS -> ActiveSheet.AssignmentForm(null)
            AppTab.EXAMS -> ActiveSheet.ExamForm(null)
            AppTab.SETTINGS -> null
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    title = {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val next = if (language == AppLanguage.ENGLISH) {
                                    AppLanguage.SWAHILI
                                } else {
                                    AppLanguage.ENGLISH
                                }
                                viewModel.setLanguage(next)
                            },
                            modifier = Modifier.testTag("quick_language_toggle"),
                        ) {
                            Text(
                                text = language.shortLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        IconButton(
                            onClick = { activeSheet = ActiveSheet.FocusTimer },
                            modifier = Modifier.testTag("open_focus_timer_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = strings.focusTimerTitle,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { activeSheet = ActiveSheet.Alerts },
                            modifier = Modifier.testTag("open_alerts_button"),
                        ) {
                            BadgedBox(
                                badge = {
                                    if (totalAlertsCount > 0) {
                                        Badge {
                                            Text(text = if (totalAlertsCount > 9) "9+" else "$totalAlertsCount")
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = strings.alertsTitle,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tabLabel(tab)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (currentTab) {
                    AppTab.TODAY -> FloatingActionButton(
                        onClick = onFabClick,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.addItem)
                    }
                    AppTab.TIMETABLE -> ExtendedFloatingActionButton(
                        onClick = onFabClick,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(strings.addClass) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add"),
                    )
                    AppTab.TASKS -> ExtendedFloatingActionButton(
                        onClick = onFabClick,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(strings.addTask) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add"),
                    )
                    AppTab.EXAMS -> ExtendedFloatingActionButton(
                        onClick = onFabClick,
                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                        text = { Text(strings.addExam) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add"),
                    )
                    AppTab.SETTINGS -> Unit
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        Spacer(Modifier.weight(0.1f))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = tabLabel(tab)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.route}"),
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    ) {
                        when (currentTab) {
                            AppTab.TODAY -> TodayScreen(
                                displayName = displayName,
                                profileState = profileState,
                                classesState = classesState,
                                assignmentsState = assignmentsState,
                                examsState = examsState,
                                onOpenTimetable = { currentTab = AppTab.TIMETABLE },
                                onOpenAssignments = { currentTab = AppTab.TASKS },
                                onOpenExams = { currentTab = AppTab.EXAMS },
                                onAddClass = {
                                    activeSheet = ActiveSheet.ClassForm(null, DateTimeUtils.currentIsoDayOfWeek())
                                },
                                onAddAssignment = { activeSheet = ActiveSheet.AssignmentForm(null) },
                                onAddExam = { activeSheet = ActiveSheet.ExamForm(null) },
                                onEditClass = {
                                    activeSheet = ActiveSheet.ClassForm(it, it.dayOfWeek.toInt())
                                },
                                onToggleAssignmentComplete = { viewModel.toggleAssignmentCompleted(it) },
                                onEditAssignment = { activeSheet = ActiveSheet.AssignmentForm(it) },
                                onEditExam = { activeSheet = ActiveSheet.ExamForm(it) },
                            )
                            AppTab.TIMETABLE -> TimetableScreen(
                                classesState = classesState,
                                onAddClass = { day ->
                                    activeSheet = ActiveSheet.ClassForm(null, day)
                                },
                                onEditClass = {
                                    activeSheet = ActiveSheet.ClassForm(it, it.dayOfWeek.toInt())
                                },
                                onToggleReminder = { viewModel.toggleClassReminder(it) },
                                onExportToCalendar = { session ->
                                    if (!CalendarHelper.exportClassToCalendar(context, session, strings)) {
                                        viewModel.emitMessage(strings.noCalendarAppMsg)
                                    }
                                },
                                onDeleteClass = { pendingDelete = PendingDelete.ClassItem(it) },
                            )
                            AppTab.TASKS -> AssignmentsScreen(
                                assignmentsState = assignmentsState,
                                onAddAssignment = { activeSheet = ActiveSheet.AssignmentForm(null) },
                                onEditAssignment = { activeSheet = ActiveSheet.AssignmentForm(it) },
                                onToggleComplete = { viewModel.toggleAssignmentCompleted(it) },
                                onCycleStatus = { viewModel.cycleAssignmentStatus(it) },
                                onToggleReminder = { viewModel.toggleAssignmentReminder(it) },
                                onExportToCalendar = { task ->
                                    if (!CalendarHelper.exportAssignmentToCalendar(context, task, strings)) {
                                        viewModel.emitMessage(strings.noCalendarAppMsg)
                                    }
                                },
                                onDeleteAssignment = { pendingDelete = PendingDelete.AssignmentItem(it) },
                            )
                            AppTab.EXAMS -> ExamsScreen(
                                examsState = examsState,
                                onAddExam = { activeSheet = ActiveSheet.ExamForm(null) },
                                onEditExam = { activeSheet = ActiveSheet.ExamForm(it) },
                                onToggleReminder = { viewModel.toggleExamReminder(it) },
                                onExportToCalendar = { exam ->
                                    if (!CalendarHelper.exportExamToCalendar(context, exam, strings)) {
                                        viewModel.emitMessage(strings.noCalendarAppMsg)
                                    }
                                },
                                onDeleteExam = { pendingDelete = PendingDelete.ExamItem(it) },
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                currentUser = currentUser,
                                profile = profile,
                                language = language,
                                themeMode = themeMode,
                                localItemCount = localItemCount,
                                completedTasksCount = completedTasksCount,
                                isSaving = isSaving,
                                isSyncingLocal = isSyncingLocal,
                                hasNotificationPermission = hasNotificationPermission,
                                onLanguageChange = viewModel::setLanguage,
                                onThemeModeChange = viewModel::setThemeMode,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onSavePreferences = { name, inst, lead, enabled ->
                                    viewModel.saveProfile(name, inst, lead, enabled)
                                },
                                onSendTestNotification = {
                                    if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.sendTestNotification()
                                    }
                                },
                                onSyncLocalData = viewModel::syncLocalDataToCloud,
                                onShareSchedule = {
                                    val summary = viewModel.buildScheduleShareText(strings)
                                    CalendarHelper.shareText(context, strings.appName, summary)
                                },
                                onAddSampleSchedule = viewModel::addSampleSchedule,
                                onClearCompletedTasks = {
                                    if (completedTasksCount > 0) {
                                        pendingDelete = PendingDelete.ClearCompleted(completedTasksCount)
                                    }
                                },
                                onOpenFocusTimer = { activeSheet = ActiveSheet.FocusTimer },
                            )
                        }
                    }
                }
            }
        }
    }

    // Active modal bottom sheet orchestration
    when (val sheet = activeSheet) {
        is ActiveSheet.QuickAdd -> QuickAddSheet(
            onAddClass = {
                activeSheet = ActiveSheet.ClassForm(null, DateTimeUtils.currentIsoDayOfWeek())
            },
            onAddAssignment = { activeSheet = ActiveSheet.AssignmentForm(null) },
            onAddExam = { activeSheet = ActiveSheet.ExamForm(null) },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.Alerts -> AlertsSheet(
            overdueAssignments = overdueAssignments,
            upcomingClassesToday = remainingClassesToday,
            approachingExams = approachingExams,
            onSelectAssignment = { activeSheet = ActiveSheet.AssignmentForm(it) },
            onSelectClass = { activeSheet = ActiveSheet.ClassForm(it, it.dayOfWeek.toInt()) },
            onSelectExam = { activeSheet = ActiveSheet.ExamForm(it) },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.FocusTimer -> FocusTimerSheet(
            onSessionComplete = { msg -> viewModel.emitMessage(msg) },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.ClassForm -> ClassSessionSheet(
            existing = sheet.existing,
            defaultDayOfWeek = sheet.defaultDay,
            defaultReminderMinutes = defaultReminderMinutes,
            isSaving = isSaving,
            findConflict = viewModel::findClassConflict,
            onSave = { session ->
                requestNotificationIfNeeded(session.reminderEnabled)
                viewModel.saveClassSession(session) { activeSheet = null }
            },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.AssignmentForm -> AssignmentSheet(
            existing = sheet.existing,
            isSaving = isSaving,
            onSave = { assignment ->
                requestNotificationIfNeeded(assignment.reminderEnabled)
                viewModel.saveAssignment(assignment) { activeSheet = null }
            },
            onDismiss = { activeSheet = null },
        )
        is ActiveSheet.ExamForm -> ExamSheet(
            existing = sheet.existing,
            isSaving = isSaving,
            onSave = { exam ->
                requestNotificationIfNeeded(exam.reminderEnabled)
                viewModel.saveExam(exam) { activeSheet = null }
            },
            onDismiss = { activeSheet = null },
        )
        null -> Unit
    }

    // Delete & clear confirmation dialogs
    when (val target = pendingDelete) {
        is PendingDelete.ClassItem -> ConfirmDeleteDialog(
            title = strings.deleteClassTitle,
            message = strings.confirmDeleteMsg("${target.session.courseCode} · ${target.session.courseTitle}"),
            onConfirm = {
                viewModel.deleteClassSession(target.session)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
        is PendingDelete.AssignmentItem -> ConfirmDeleteDialog(
            title = strings.deleteTaskTitle,
            message = strings.confirmDeleteMsg(target.assignment.title),
            onConfirm = {
                viewModel.deleteAssignment(target.assignment)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
        is PendingDelete.ExamItem -> ConfirmDeleteDialog(
            title = strings.deleteExamTitle,
            message = strings.confirmDeleteMsg(target.exam.subject),
            onConfirm = {
                viewModel.deleteExam(target.exam)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
        is PendingDelete.ClearCompleted -> ConfirmDeleteDialog(
            title = strings.clearCompletedDialogTitle,
            message = strings.clearCompletedDialogMsg(target.count),
            onConfirm = {
                viewModel.clearCompletedAssignments()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
        null -> Unit
    }
}
