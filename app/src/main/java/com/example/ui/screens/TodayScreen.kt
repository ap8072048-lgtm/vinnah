package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assignment
import com.example.data.AssignmentPriority
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAcademicColors
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings

@Composable
fun TodayScreen(
    displayName: String,
    profileState: UiState<UserProfile?>,
    classesState: UiState<List<ClassSession>>,
    assignmentsState: UiState<List<Assignment>>,
    examsState: UiState<List<Exam>>,
    onOpenTimetable: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenExams: () -> Unit,
    onAddClass: () -> Unit,
    onAddAssignment: () -> Unit,
    onAddExam: () -> Unit,
    onEditClass: (ClassSession) -> Unit,
    onToggleAssignmentComplete: (Assignment) -> Unit,
    onEditAssignment: (Assignment) -> Unit,
    onEditExam: (Exam) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val nowMillis = remember { System.currentTimeMillis() }
    val todayIso = remember { DateTimeUtils.currentIsoDayOfWeek() }
    val currentMinutes = remember { DateTimeUtils.currentMinutesOfDay() }

    val profile = (profileState as? UiState.Success)?.data
    val firstName = (profile?.displayName?.ifBlank { displayName } ?: displayName)
        .trim()
        .substringBefore(" ")
        .ifBlank { strings.defaultStudentName }

    val isLoading = classesState is UiState.Loading &&
        assignmentsState is UiState.Loading &&
        examsState is UiState.Loading

    val allClasses = (classesState as? UiState.Success)?.data.orEmpty()
    val allAssignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val allExams = (examsState as? UiState.Success)?.data.orEmpty()

    val todayClasses = remember(allClasses, todayIso) {
        allClasses.filter { it.dayOfWeek.toInt() == todayIso }
            .sortedBy { it.startMinutes }
    }
    val nextClassToday = remember(todayClasses, currentMinutes) {
        todayClasses.firstOrNull { it.endMinutes > currentMinutes }
    }
    val pendingAssignments = remember(allAssignments) {
        allAssignments.filter { !it.completed }.sortedBy { it.dueDateMillis }
    }
    val overdueCount = remember(pendingAssignments, nowMillis) {
        pendingAssignments.count { it.overdueAt(nowMillis) }
    }
    val upcomingExams = remember(allExams, nowMillis) {
        allExams.filter { !it.pastAt(nowMillis) }.sortedBy { it.examDateMillis }
    }
    val nextExam = upcomingExams.firstOrNull()

    val todayFullName = strings.dayFullNames[todayIso].orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Greeting + date header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = listOfNotNull(
                        todayFullName.ifBlank { null },
                        DateTimeUtils.formatShortDate(nowMillis),
                    ).joinToString(" · ").uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${DateTimeUtils.formatGreetingHeader(strings)}, $firstName",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (!profile?.institution.isNullOrBlank()) {
                    Text(
                        text = profile?.institution.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Error banners if any stream failed
        if (classesState is UiState.Error) {
            item { ErrorStateCard(classesState.message) }
        }
        if (assignmentsState is UiState.Error) {
            item { ErrorStateCard(assignmentsState.message) }
        }
        if (examsState is UiState.Error) {
            item { ErrorStateCard(examsState.message) }
        }

        if (isLoading) {
            item { LoadingStateView(strings.loadingSchedule) }
        } else {
            // Compact summary KPI strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SummaryMetricCard(
                        label = strings.classesToday,
                        value = "${todayClasses.size}",
                        icon = Icons.Filled.CalendarMonth,
                        accent = academic.classesAccent,
                        container = academic.classesContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_classes_today"),
                        onClick = onOpenTimetable,
                    )
                    SummaryMetricCard(
                        label = if (overdueCount > 0) "$overdueCount ${strings.overdueWord}" else strings.pendingTasks,
                        value = "${pendingAssignments.size}",
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        accent = if (overdueCount > 0) academic.examsAccent else academic.assignmentsAccent,
                        container = if (overdueCount > 0) academic.examsContainer else academic.assignmentsContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_pending_tasks"),
                        onClick = onOpenAssignments,
                    )
                    val examValue = nextExam?.let {
                        val (num, unit) = DateTimeUtils.formatExamCountdownNumber(it.examDateMillis, nowMillis, strings)
                        val isDays = unit == strings.dayLeft || unit == strings.daysLeft
                        if (isDays) "${num}d" else num
                    } ?: "—"
                    SummaryMetricCard(
                        label = strings.nextExam,
                        value = examValue,
                        icon = Icons.Filled.School,
                        accent = academic.examsAccent,
                        container = academic.examsContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("metric_next_exam"),
                        onClick = onOpenExams,
                    )
                }
            }

            // Up Next Hero Spotlight Card
            item {
                UpNextSpotlightCard(
                    nextClass = nextClassToday,
                    currentMinutes = currentMinutes,
                    urgentAssignment = pendingAssignments.firstOrNull(),
                    nextExam = nextExam,
                    nowMillis = nowMillis,
                    onOpenTimetable = onOpenTimetable,
                    onOpenAssignments = onOpenAssignments,
                    onOpenExams = onOpenExams,
                    onAddClass = onAddClass,
                )
            }

            // Today's Class Schedule section
            item {
                SectionHeaderRow(
                    title = strings.todaysTimetable,
                    actionLabel = strings.fullWeek,
                    onActionClick = onOpenTimetable,
                    testTag = "see_all_classes",
                )
            }

            if (todayClasses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventAvailable,
                        title = strings.noClassesTodayTitle,
                        description = strings.noClassesTodayDesc,
                        actionLabel = strings.addClass,
                        onActionClick = onAddClass,
                        accentColor = academic.classesAccent,
                        accentContainer = academic.classesContainer,
                        testTag = "today_add_class_empty",
                    )
                }
            } else {
                items(todayClasses, key = { "today_cls_${it.id}" }) { session ->
                    val isLive = currentMinutes in session.startMinutes until session.endMinutes
                    val isDone = session.endMinutes <= currentMinutes
                    val statusLabel = when {
                        isLive -> strings.statusNow
                        isDone -> strings.statusDone
                        session == nextClassToday -> strings.statusUpNext
                        else -> null
                    }
                    CompactClassRow(
                        session = session,
                        statusLabel = statusLabel,
                        isLive = isLive,
                        isDone = isDone,
                        onClick = { onEditClass(session) },
                    )
                }
            }

            // Upcoming Assignments section
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeaderRow(
                    title = strings.urgentDeadlines,
                    actionLabel = strings.allTasks,
                    onActionClick = onOpenAssignments,
                    testTag = "see_all_assignments",
                )
            }

            if (pendingAssignments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.Assignment,
                        title = strings.allCaughtUpTitle,
                        description = strings.allCaughtUpDesc,
                        actionLabel = strings.addTask,
                        onActionClick = onAddAssignment,
                        accentColor = academic.assignmentsAccent,
                        accentContainer = academic.assignmentsContainer,
                        testTag = "today_add_assignment_empty",
                    )
                }
            } else {
                items(pendingAssignments.take(3), key = { "today_asg_${it.id}" }) { task ->
                    DashboardAssignmentRow(
                        assignment = task,
                        nowMillis = nowMillis,
                        onToggleComplete = { onToggleAssignmentComplete(task) },
                        onClick = { onEditAssignment(task) },
                    )
                }
            }

            // Upcoming Exams carousel
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeaderRow(
                    title = strings.upcomingExams,
                    actionLabel = strings.viewAll,
                    onActionClick = onOpenExams,
                    testTag = "see_all_exams",
                )
            }

            if (upcomingExams.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.School,
                        title = strings.noExamsTitle,
                        description = strings.noExamsDesc,
                        actionLabel = strings.addExam,
                        onActionClick = onAddExam,
                        accentColor = academic.examsAccent,
                        accentContainer = academic.examsContainer,
                        testTag = "today_add_exam_empty",
                    )
                }
            } else {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp),
                    ) {
                        items(upcomingExams.take(5), key = { "today_exm_${it.id}" }) { exam ->
                            UpcomingExamMiniCard(
                                exam = exam,
                                nowMillis = nowMillis,
                                onClick = { onEditExam(exam) },
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.size(30.dp),
                shape = RoundedCornerShape(9.dp),
                color = container,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UpNextSpotlightCard(
    nextClass: ClassSession?,
    currentMinutes: Int,
    urgentAssignment: Assignment?,
    nextExam: Exam?,
    nowMillis: Long,
    onOpenTimetable: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenExams: () -> Unit,
    onAddClass: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val isLive = nextClass != null && currentMinutes in nextClass.startMinutes until nextClass.endMinutes

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(colors = listOf(academic.heroStart, academic.heroEnd))
            )
            .clickable {
                when {
                    nextClass != null -> onOpenTimetable()
                    urgentAssignment != null -> onOpenAssignments()
                    nextExam != null -> onOpenExams()
                    else -> onAddClass()
                }
            }
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = when {
                            isLive -> strings.inSessionNow
                            nextClass != null -> strings.upNextToday
                            urgentAssignment != null -> strings.nextDeadline
                            nextExam != null -> strings.nextExam.uppercase()
                            else -> strings.getStarted
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = strings.viewAll,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                )
            }

            when {
                nextClass != null -> {
                    Text(
                        text = "${nextClass.courseCode} · ${nextClass.courseTitle}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "${DateTimeUtils.formatMinutesOfDay(nextClass.startMinutes.toInt())} – ${DateTimeUtils.formatMinutesOfDay(nextClass.endMinutes.toInt())}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }
                        if (nextClass.location.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = nextClass.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                urgentAssignment != null -> {
                    Text(
                        text = urgentAssignment.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOfNotNull(
                            urgentAssignment.courseCode.ifBlank { null },
                            DateTimeUtils.formatRelativeDue(urgentAssignment.dueDateMillis, nowMillis, strings),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
                nextExam != null -> {
                    val (num, unit) = DateTimeUtils.formatExamCountdownNumber(nextExam.examDateMillis, nowMillis, strings)
                    Text(
                        text = "${nextExam.subject} ($num $unit)",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                    )
                    Text(
                        text = listOfNotNull(
                            DateTimeUtils.formatDateTime(nextExam.examDateMillis),
                            nextExam.venue.ifBlank { null },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
                else -> {
                    Text(
                        text = strings.buildSemesterTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                    Text(
                        text = strings.buildSemesterSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(
            onClick = onActionClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun CompactClassRow(
    session: ClassSession,
    statusLabel: String?,
    isLive: Boolean,
    isDone: Boolean,
    onClick: () -> Unit,
) {
    val academic = LocalAcademicColors.current
    val accent = academic.accentFor(session.parsedColor)
    val contentAlpha = if (isDone) 0.62f else 1f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isLive) 1.5.dp else 1.dp,
            color = if (isLive) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent.copy(alpha = contentAlpha)),
            )
            Column(modifier = Modifier.width(54.dp)) {
                Text(
                    text = DateTimeUtils.formatMinutesCompact(session.startMinutes.toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                )
                Text(
                    text = DateTimeUtils.formatMinutesCompact(session.endMinutes.toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = session.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        session.courseCode.ifBlank { null },
                        session.location.ifBlank { null },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (statusLabel != null) {
                StatusPill(
                    label = statusLabel,
                    containerColor = when {
                        isLive -> academic.successContainer
                        isDone -> MaterialTheme.colorScheme.surfaceVariant
                        else -> academic.containerFor(session.parsedColor)
                    },
                    contentColor = when {
                        isLive -> academic.successAccent
                        isDone -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> accent
                    },
                )
            }
        }
    }
}

@Composable
private fun DashboardAssignmentRow(
    assignment: Assignment,
    nowMillis: Long,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val isOverdue = assignment.overdueAt(nowMillis)
    val priorityColor = when (assignment.parsedPriority) {
        AssignmentPriority.HIGH -> academic.examsAccent
        AssignmentPriority.MEDIUM -> academic.assignmentsAccent
        AssignmentPriority.LOW -> academic.classesAccent
    }
    val priorityContainer = when (assignment.parsedPriority) {
        AssignmentPriority.HIGH -> academic.examsContainer
        AssignmentPriority.MEDIUM -> academic.assignmentsContainer
        AssignmentPriority.LOW -> academic.classesContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) academic.examsAccent.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.testTag("today_toggle_task_${assignment.id}"),
            ) {
                Icon(
                    imageVector = if (assignment.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (assignment.completed) strings.markIncomplete else strings.markComplete,
                    tint = if (assignment.completed) academic.successAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = assignment.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        assignment.courseCode.ifBlank { null },
                        DateTimeUtils.formatRelativeDue(assignment.dueDateMillis, nowMillis, strings),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) academic.examsAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            StatusPill(
                label = strings.priorityLabelOf(assignment.parsedPriority),
                containerColor = priorityContainer,
                contentColor = priorityColor,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun UpcomingExamMiniCard(
    exam: Exam,
    nowMillis: Long,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val (num, unit) = DateTimeUtils.formatExamCountdownNumber(exam.examDateMillis, nowMillis, strings)

    Surface(
        modifier = Modifier
            .width(196.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusPill(
                    label = strings.examTypeLabelOf(exam.parsedType),
                    containerColor = academic.examsContainer,
                    contentColor = academic.examsAccent,
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = num,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = academic.examsAccent,
                    )
                    Text(
                        text = unit.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = exam.subject,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = DateTimeUtils.formatDateTime(exam.examDateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            if (exam.venue.isNotBlank()) {
                Text(
                    text = exam.venue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
