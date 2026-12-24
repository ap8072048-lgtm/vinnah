package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assignment
import com.example.data.AssignmentPriority
import com.example.data.AssignmentStatus
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ReminderIndicatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAcademicColors
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings

private enum class TaskFilter {
    ALL,
    PENDING,
    IN_PROGRESS,
    OVERDUE,
    COMPLETED,
}

private enum class TaskSort {
    DUE_DATE,
    PRIORITY,
    COURSE,
}

@Composable
fun AssignmentsScreen(
    assignmentsState: UiState<List<Assignment>>,
    onAddAssignment: () -> Unit,
    onEditAssignment: (Assignment) -> Unit,
    onToggleComplete: (Assignment) -> Unit,
    onCycleStatus: (Assignment) -> Unit,
    onToggleReminder: (Assignment) -> Unit,
    onExportToCalendar: (Assignment) -> Unit,
    onDeleteAssignment: (Assignment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val nowMillis = remember { System.currentTimeMillis() }
    var selectedFilter by remember { mutableStateOf(TaskFilter.ALL) }
    var selectedSort by remember { mutableStateOf(TaskSort.DUE_DATE) }
    var searchQuery by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = strings.assignmentsTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("assignments_search_input"),
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.clearSearch)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
            )
        }

        // Filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(TaskFilter.entries) { filter ->
                val label = when (filter) {
                    TaskFilter.ALL -> strings.filterAll
                    TaskFilter.PENDING -> strings.filterPending
                    TaskFilter.IN_PROGRESS -> strings.filterInProgress
                    TaskFilter.OVERDUE -> strings.filterOverdue
                    TaskFilter.COMPLETED -> strings.filterDone
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(label) },
                    modifier = Modifier.testTag("task_filter_${filter.name.lowercase()}"),
                )
            }
        }

        // Sort chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            item {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(TaskSort.entries) { sort ->
                val label = when (sort) {
                    TaskSort.DUE_DATE -> strings.sortDueDate
                    TaskSort.PRIORITY -> strings.sortPriority
                    TaskSort.COURSE -> strings.sortCourse
                }
                FilterChip(
                    selected = selectedSort == sort,
                    onClick = { selectedSort = sort },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier.testTag("task_sort_${sort.name.lowercase()}"),
                )
            }
        }

        when (assignmentsState) {
            is UiState.Loading -> LoadingStateView(strings.loadingAssignments)
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                ErrorStateCard(assignmentsState.message)
            }
            is UiState.Success -> {
                val allTasks = assignmentsState.data
                val completedCount = allTasks.count { it.completed }
                val overdueCount = allTasks.count { it.overdueAt(nowMillis) }
                val progress = if (allTasks.isEmpty()) 0f else completedCount.toFloat() / allTasks.size

                val filtered = remember(allTasks, selectedFilter, selectedSort, searchQuery, nowMillis) {
                    val q = searchQuery.trim().lowercase()
                    val comparator: Comparator<Assignment> = when (selectedSort) {
                        TaskSort.DUE_DATE -> compareBy<Assignment> { it.completed }
                            .thenBy { it.dueDateMillis }
                        TaskSort.PRIORITY -> compareBy<Assignment> { it.completed }
                            .thenBy {
                                when (it.parsedPriority) {
                                    AssignmentPriority.HIGH -> 0
                                    AssignmentPriority.MEDIUM -> 1
                                    AssignmentPriority.LOW -> 2
                                }
                            }
                            .thenBy { it.dueDateMillis }
                        TaskSort.COURSE -> compareBy<Assignment> { it.completed }
                            .thenBy { it.courseCode.ifBlank { "zzz" }.lowercase() }
                            .thenBy { it.dueDateMillis }
                    }
                    allTasks.filter { task ->
                        val matchesQuery = q.isEmpty() ||
                            task.title.lowercase().contains(q) ||
                            task.courseCode.lowercase().contains(q)
                        val matchesFilter = when (selectedFilter) {
                            TaskFilter.ALL -> true
                            TaskFilter.PENDING -> task.parsedStatus == AssignmentStatus.PENDING
                            TaskFilter.IN_PROGRESS -> task.parsedStatus == AssignmentStatus.IN_PROGRESS
                            TaskFilter.OVERDUE -> task.overdueAt(nowMillis)
                            TaskFilter.COMPLETED -> task.completed
                        }
                        matchesQuery && matchesFilter
                    }.sortedWith(comparator)
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (allTasks.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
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
                                        Text(
                                            text = strings.completedProgress(completedCount, allTasks.size),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (overdueCount > 0) "$overdueCount ${strings.overdueWord}" else "${(progress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (overdueCount > 0) academic.examsAccent else academic.successAccent,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = academic.successAccent,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.AutoMirrored.Filled.Assignment,
                                title = if (allTasks.isEmpty()) strings.noAssignmentsYet else strings.noMatchingAssignments,
                                description = if (allTasks.isEmpty()) strings.noAssignmentsDesc else strings.noMatchingDesc,
                                actionLabel = strings.addTask,
                                onActionClick = onAddAssignment,
                                accentColor = academic.assignmentsAccent,
                                accentContainer = academic.assignmentsContainer,
                                testTag = "empty_add_assignment",
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { task ->
                            AssignmentCard(
                                assignment = task,
                                nowMillis = nowMillis,
                                onToggleComplete = { onToggleComplete(task) },
                                onCycleStatus = { onCycleStatus(task) },
                                onToggleReminder = { onToggleReminder(task) },
                                onExportToCalendar = { onExportToCalendar(task) },
                                onEdit = { onEditAssignment(task) },
                                onDelete = { onDeleteAssignment(task) },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(84.dp)) }
                }
            }
        }
    }
}

@Composable
private fun AssignmentCard(
    assignment: Assignment,
    nowMillis: Long,
    onToggleComplete: () -> Unit,
    onCycleStatus: () -> Unit,
    onToggleReminder: () -> Unit,
    onExportToCalendar: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val isOverdue = assignment.overdueAt(nowMillis)
    val contentAlpha = if (assignment.completed) 0.62f else 1f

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

    val statusColor = when (assignment.parsedStatus) {
        AssignmentStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        AssignmentStatus.IN_PROGRESS -> academic.classesAccent
        AssignmentStatus.COMPLETED -> academic.successAccent
    }
    val statusContainer = when (assignment.parsedStatus) {
        AssignmentStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
        AssignmentStatus.IN_PROGRESS -> academic.classesContainer
        AssignmentStatus.COMPLETED -> academic.successContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .testTag("assignment_card_${assignment.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) academic.examsAccent.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconButton(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("toggle_task_${assignment.id}"),
                ) {
                    Icon(
                        imageVector = if (assignment.completed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (assignment.completed) strings.markIncomplete else strings.markComplete,
                        tint = if (assignment.completed) academic.successAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp, end = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            label = strings.priorityLabelOf(assignment.parsedPriority),
                            containerColor = priorityContainer,
                            contentColor = priorityColor,
                        )
                        if (assignment.courseCode.isNotBlank()) {
                            StatusPill(
                                label = assignment.courseCode,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onCycleStatus)
                                .testTag("cycle_status_${assignment.id}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            StatusPill(
                                label = strings.statusLabelOf(assignment.parsedStatus),
                                containerColor = statusContainer,
                                contentColor = statusColor,
                            )
                        }
                    }

                    Text(
                        text = assignment.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (assignment.completed) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    if (assignment.description.isNotBlank()) {
                        Text(
                            text = assignment.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = if (assignment.completed) {
                            "${strings.completedPrefix} · ${strings.dueWord} ${DateTimeUtils.formatDateTime(assignment.dueDateMillis)}"
                        } else {
                            "${DateTimeUtils.formatRelativeDue(assignment.dueDateMillis, nowMillis, strings)} (${DateTimeUtils.formatDateTime(assignment.dueDateMillis)})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            isOverdue -> academic.examsAccent
                            assignment.completed -> academic.successAccent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReminderIndicatorBadge(
                    enabled = assignment.reminderEnabled && !assignment.completed,
                    label = DateTimeUtils.formatReminderLead(assignment.reminderMinutesBefore, strings),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportToCalendar,
                        modifier = Modifier.testTag("export_task_calendar_${assignment.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Event,
                            contentDescription = strings.addToCalendar,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleReminder,
                        modifier = Modifier.testTag("toggle_task_reminder_${assignment.id}"),
                    ) {
                        Icon(
                            imageVector = if (assignment.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (assignment.reminderEnabled) strings.reminderMutedMsg else strings.reminderEnabledMsg,
                            tint = if (assignment.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_task_${assignment.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = strings.edit,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_task_${assignment.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
