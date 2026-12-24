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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarViewDay
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClassSession
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ReminderIndicatorBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalAcademicColors
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings

@Composable
fun TimetableScreen(
    classesState: UiState<List<ClassSession>>,
    onAddClass: (Int) -> Unit,
    onEditClass: (ClassSession) -> Unit,
    onToggleReminder: (ClassSession) -> Unit,
    onExportToCalendar: (ClassSession) -> Unit,
    onDeleteClass: (ClassSession) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val todayIso = remember { DateTimeUtils.currentIsoDayOfWeek() }
    var selectedDay by remember { mutableIntStateOf(todayIso) }
    var weekOverview by remember { mutableStateOf(false) }

    val allClassesData = (classesState as? UiState.Success)?.data.orEmpty()
    val totalWeeklyMinutes = remember(allClassesData) {
        allClassesData.sumOf { (it.endMinutes - it.startMinutes).coerceAtLeast(0L) }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // Header row with Day / Week toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.timetableTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = strings.recurringCount(allClassesData.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (totalWeeklyMinutes > 0L) {
                        StatusPill(
                            label = strings.weeklyHoursLabel(DateTimeUtils.formatDuration(totalWeeklyMinutes.toInt())),
                            containerColor = academic.classesContainer,
                            contentColor = academic.classesAccent,
                            icon = Icons.Filled.Schedule,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !weekOverview,
                    onClick = { weekOverview = false },
                    label = { Text(strings.dayView) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.CalendarViewDay,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.testTag("timetable_day_toggle"),
                )
                FilterChip(
                    selected = weekOverview,
                    onClick = { weekOverview = true },
                    label = { Text(strings.weekView) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.CalendarViewWeek,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    modifier = Modifier.testTag("timetable_week_toggle"),
                )
            }
        }

        when (classesState) {
            is UiState.Loading -> LoadingStateView(strings.loadingTimetable)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(classesState.message) }
            is UiState.Success -> {
                val allClasses = classesState.data
                val countsByDay = remember(allClasses) {
                    allClasses.groupingBy { it.dayOfWeek.toInt() }.eachCount()
                }

                if (!weekOverview) {
                    // Horizontal Mon–Sun selector strip
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(strings.dayShortLabels) { (isoDay, label) ->
                            val isSelected = selectedDay == isoDay
                            val isToday = isoDay == todayIso
                            val count = countsByDay[isoDay] ?: 0
                            DaySelectorPill(
                                label = label,
                                isSelected = isSelected,
                                isToday = isToday,
                                classCount = count,
                                onClick = { selectedDay = isoDay },
                                testTag = "day_pill_$isoDay",
                            )
                        }
                    }

                    val daySessions = remember(allClasses, selectedDay) {
                        allClasses.filter { it.dayOfWeek.toInt() == selectedDay }
                            .sortedBy { it.startMinutes }
                    }
                    val selectedDayName = strings.dayFullNames[selectedDay].orEmpty()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            Text(
                                text = selectedDayName + if (selectedDay == todayIso) " · ${strings.todayTag}" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (daySessions.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Class,
                                    title = "${strings.freeDay} · $selectedDayName",
                                    description = strings.noClassesFreeDesc,
                                    actionLabel = strings.addClass,
                                    onActionClick = { onAddClass(selectedDay) },
                                    accentColor = academic.classesAccent,
                                    accentContainer = academic.classesContainer,
                                    testTag = "empty_add_class_day",
                                )
                            }
                        } else {
                            items(daySessions, key = { it.id }) { session ->
                                ClassSessionCard(
                                    session = session,
                                    onEdit = { onEditClass(session) },
                                    onToggleReminder = { onToggleReminder(session) },
                                    onExportToCalendar = { onExportToCalendar(session) },
                                    onDelete = { onDeleteClass(session) },
                                )
                            }
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                } else {
                    // Week Overview grouping all 7 days cleanly
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(strings.dayShortLabels) { (isoDay, _) ->
                            val sessions = allClasses.filter { it.dayOfWeek.toInt() == isoDay }
                                .sortedBy { it.startMinutes }
                            WeekDaySection(
                                dayName = strings.dayFullNames[isoDay].orEmpty(),
                                isToday = isoDay == todayIso,
                                sessions = sessions,
                                onAddForDay = { onAddClass(isoDay) },
                                onSelectDay = {
                                    selectedDay = isoDay
                                    weekOverview = false
                                },
                                onEditClass = onEditClass,
                            )
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySelectorPill(
    label: String,
    isSelected: Boolean,
    isToday: Boolean,
    classCount: Int,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = when {
            isSelected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else -> MaterialTheme.colorScheme.surface
        },
        border = if (isSelected) null else BorderStroke(
            width = 1.dp,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (classCount == 0) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.Transparent),
                    )
                } else {
                    repeat(classCount.coerceAtMost(3)) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                    else MaterialTheme.colorScheme.primary
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassSessionCard(
    session: ClassSession,
    onEdit: () -> Unit,
    onToggleReminder: () -> Unit,
    onExportToCalendar: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val accent = academic.accentFor(session.parsedColor)
    val container = academic.containerFor(session.parsedColor)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .testTag("class_card_${session.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accent),
                )
                Column(modifier = Modifier.width(68.dp)) {
                    Text(
                        text = DateTimeUtils.formatMinutesOfDay(session.startMinutes.toInt()),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = DateTimeUtils.formatMinutesOfDay(session.endMinutes.toInt()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = DateTimeUtils.formatDuration((session.endMinutes - session.startMinutes).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    StatusPill(
                        label = session.courseCode,
                        containerColor = container,
                        contentColor = accent,
                    )
                    Text(
                        text = session.courseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (session.location.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = session.location,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (session.instructor.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Filled.PersonOutline,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = session.instructor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (session.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = session.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReminderIndicatorBadge(
                    enabled = session.reminderEnabled,
                    label = DateTimeUtils.formatReminderLead(session.reminderMinutesBefore, strings),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportToCalendar,
                        modifier = Modifier.testTag("export_class_calendar_${session.id}"),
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
                        modifier = Modifier.testTag("toggle_class_reminder_${session.id}"),
                    ) {
                        Icon(
                            imageVector = if (session.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (session.reminderEnabled) strings.reminderMutedMsg else strings.reminderEnabledMsg,
                            tint = if (session.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_class_${session.id}"),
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
                        modifier = Modifier.testTag("delete_class_${session.id}"),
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

@Composable
private fun WeekDaySection(
    dayName: String,
    isToday: Boolean,
    sessions: List<ClassSession>,
    onAddForDay: () -> Unit,
    onSelectDay: () -> Unit,
    onEditClass: (ClassSession) -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSelectDay),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    if (isToday) {
                        StatusPill(
                            label = strings.todayTag,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = if (sessions.isEmpty()) strings.freeDay else strings.classesCount(sessions.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (sessions.isEmpty()) {
                Text(
                    text = "${strings.freeDay} · ${strings.addClass}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAddForDay)
                        .padding(vertical = 4.dp),
                )
            } else {
                sessions.forEach { session ->
                    val accent = academic.accentFor(session.parsedColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(academic.containerFor(session.parsedColor).copy(alpha = 0.6f))
                            .clickable { onEditClass(session) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(accent),
                        )
                        Text(
                            text = DateTimeUtils.formatMinutesCompact(session.startMinutes.toInt()),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${session.courseCode} · ${session.courseTitle}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (session.location.isNotBlank()) {
                                Text(
                                    text = session.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
