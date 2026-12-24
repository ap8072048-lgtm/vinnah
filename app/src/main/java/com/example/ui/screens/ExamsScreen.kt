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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventSeat
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Exam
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
fun ExamsScreen(
    examsState: UiState<List<Exam>>,
    onAddExam: () -> Unit,
    onEditExam: (Exam) -> Unit,
    onToggleReminder: (Exam) -> Unit,
    onExportToCalendar: (Exam) -> Unit,
    onDeleteExam: (Exam) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val nowMillis = remember { System.currentTimeMillis() }
    var showPast by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.examScheduleTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = strings.examSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showPast,
                    onClick = { showPast = false },
                    label = { Text(strings.upcoming) },
                    modifier = Modifier.testTag("exams_upcoming_chip"),
                )
                FilterChip(
                    selected = showPast,
                    onClick = { showPast = true },
                    label = { Text(strings.past) },
                    modifier = Modifier.testTag("exams_past_chip"),
                )
            }
        }

        when (examsState) {
            is UiState.Loading -> LoadingStateView(strings.loadingExams)
            is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(examsState.message) }
            is UiState.Success -> {
                val allExams = examsState.data
                val upcomingExams = remember(allExams, nowMillis) {
                    allExams.filter { !it.pastAt(nowMillis) }.sortedBy { it.examDateMillis }
                }
                val pastExams = remember(allExams, nowMillis) {
                    allExams.filter { it.pastAt(nowMillis) }.sortedByDescending { it.examDateMillis }
                }
                val listToDisplay = if (showPast) pastExams else upcomingExams

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!showPast && upcomingExams.isNotEmpty()) {
                        item {
                            NextExamHeroCard(
                                exam = upcomingExams.first(),
                                nowMillis = nowMillis,
                                onClick = { onEditExam(upcomingExams.first()) },
                            )
                        }
                    }

                    if (listToDisplay.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.School,
                                title = if (showPast) strings.noPastExams else strings.noUpcomingExams,
                                description = if (showPast) strings.noPastExamsDesc else strings.noUpcomingExamsDesc,
                                actionLabel = strings.scheduleExam,
                                onActionClick = onAddExam,
                                accentColor = academic.examsAccent,
                                accentContainer = academic.examsContainer,
                                testTag = "empty_add_exam",
                            )
                        }
                    } else {
                        items(listToDisplay, key = { it.id }) { exam ->
                            ExamCard(
                                exam = exam,
                                nowMillis = nowMillis,
                                isPast = showPast,
                                onEdit = { onEditExam(exam) },
                                onToggleReminder = { onToggleReminder(exam) },
                                onExportToCalendar = { onExportToCalendar(exam) },
                                onDelete = { onDeleteExam(exam) },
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
private fun NextExamHeroCard(
    exam: Exam,
    nowMillis: Long,
    onClick: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val (countValue, countUnit) = DateTimeUtils.formatExamCountdownNumber(exam.examDateMillis, nowMillis, strings)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(academic.examsAccent, academic.examsAccent.copy(alpha = 0.82f)),
                )
            )
            .clickable(onClick = onClick)
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.2f),
                ) {
                    Text(
                        text = "${strings.nextBadgePrefix} ${strings.examTypeLabelOf(exam.parsedType).uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = exam.subject,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = DateTimeUtils.formatDateWithYear(exam.examDateMillis) +
                        " · " + DateTimeUtils.formatTime(exam.examDateMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
                if (exam.venue.isNotBlank()) {
                    Text(
                        text = listOfNotNull(exam.venue, exam.seatInfo.ifBlank { null }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.18f),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = countValue,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                    Text(
                        text = countUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamCard(
    exam: Exam,
    nowMillis: Long,
    isPast: Boolean,
    onEdit: () -> Unit,
    onToggleReminder: () -> Unit,
    onExportToCalendar: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val (countValue, countUnit) = DateTimeUtils.formatExamCountdownNumber(exam.examDateMillis, nowMillis, strings)
    val contentAlpha = if (isPast) 0.65f else 1f

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onEdit)
            .testTag("exam_card_${exam.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    modifier = Modifier.width(66.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPast) MaterialTheme.colorScheme.surfaceVariant else academic.examsContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = if (isPast) strings.statusDone.uppercase() else countValue,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else academic.examsAccent,
                            maxLines = 1,
                        )
                        Text(
                            text = if (isPast) DateTimeUtils.formatShortDate(exam.examDateMillis) else countUnit,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusPill(
                            label = strings.examTypeLabelOf(exam.parsedType),
                            containerColor = academic.examsContainer,
                            contentColor = academic.examsAccent,
                        )
                        if (exam.courseCode.isNotBlank()) {
                            StatusPill(
                                label = exam.courseCode,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Text(
                        text = exam.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${DateTimeUtils.formatDateTime(exam.examDateMillis)} · ${DateTimeUtils.formatDuration(exam.durationMinutes.toInt())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (exam.venue.isNotBlank()) {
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
                                text = exam.venue,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (exam.seatInfo.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Filled.EventSeat,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = exam.seatInfo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (exam.notes.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = exam.notes,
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
                    enabled = exam.reminderEnabled && !isPast,
                    label = DateTimeUtils.formatReminderLead(exam.reminderMinutesBefore, strings),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportToCalendar,
                        modifier = Modifier.testTag("export_exam_calendar_${exam.id}"),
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
                        modifier = Modifier.testTag("toggle_exam_reminder_${exam.id}"),
                    ) {
                        Icon(
                            imageVector = if (exam.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                            contentDescription = if (exam.reminderEnabled) strings.reminderMutedMsg else strings.reminderEnabledMsg,
                            tint = if (exam.reminderEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_exam_${exam.id}"),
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
                        modifier = Modifier.testTag("delete_exam_${exam.id}"),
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
