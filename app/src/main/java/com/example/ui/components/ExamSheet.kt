package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Exam
import com.example.data.ExamType
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings
import java.util.Calendar

private val EXAM_DURATION_OPTIONS = listOf(45, 60, 90, 120, 150, 180)
private val EXAM_REMINDER_OPTIONS = listOf(60L, 180L, 1440L, 2880L, 10080L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamSheet(
    existing: Exam?,
    isSaving: Boolean,
    onSave: (Exam) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var courseCode by remember(existing) { mutableStateOf(existing?.courseCode.orEmpty()) }
    var venue by remember(existing) { mutableStateOf(existing?.venue.orEmpty()) }
    var seatInfo by remember(existing) { mutableStateOf(existing?.seatInfo.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var examDateMillis by remember(existing) {
        mutableLongStateOf(
            existing?.examDateMillis?.takeIf { it > 0L }
                ?: DateTimeUtils.defaultDateMillis(daysFromNow = 7, hourOfDay = 9, minute = 0)
        )
    }
    var durationMinutes by remember(existing) { mutableIntStateOf(existing?.durationMinutes?.toInt() ?: 120) }
    var examType by remember(existing) { mutableStateOf(existing?.parsedType ?: ExamType.MIDTERM) }
    var reminderEnabled by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }
    var reminderMinutes by remember(existing) {
        mutableLongStateOf((existing?.reminderMinutesBefore ?: 1440L).coerceIn(0L, 20160L))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (existing == null) strings.scheduleExamTitle else strings.editExamTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
                value = subject,
                onValueChange = { if (it.length <= 100) subject = it },
                label = { Text(strings.examSubjectLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_subject_input"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { if (it.length <= 24) courseCode = it },
                    label = { Text(strings.courseCodeLabel.removeSuffix(" *")) },
                    placeholder = { Text("CSC 312") },
                    singleLine = true,
                    modifier = Modifier.weight(0.45f),
                )
                OutlinedTextField(
                    value = seatInfo,
                    onValueChange = { if (it.length <= 40) seatInfo = it },
                    label = { Text(strings.seatRowLabel) },
                    placeholder = { Text("Row C · 14") },
                    singleLine = true,
                    modifier = Modifier.weight(0.55f),
                )
            }

            OutlinedTextField(
                value = venue,
                onValueChange = { if (it.length <= 80) venue = it },
                label = { Text(strings.venueLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_venue_input"),
            )

            Text(strings.examTypeLabel, style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExamType.entries) { option ->
                    FilterChip(
                        selected = examType == option,
                        onClick = { examType = option },
                        label = { Text(strings.examTypeLabelOf(option)) },
                    )
                }
            }

            Text(strings.dateStartTimeLabel, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_date_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(DateTimeUtils.formatShortDate(examDateMillis))
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exam_time_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(DateTimeUtils.formatTime(examDateMillis))
                }
            }

            Text(strings.durationLabel, style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EXAM_DURATION_OPTIONS) { mins ->
                    FilterChip(
                        selected = durationMinutes == mins,
                        onClick = { durationMinutes = mins },
                        label = { Text(DateTimeUtils.formatDuration(mins)) },
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 400) notes = it },
                label = { Text(strings.studyTopicsLabel) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(strings.examReminderLabel, style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                        )
                    }
                    if (reminderEnabled) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(EXAM_REMINDER_OPTIONS) { mins ->
                                FilterChip(
                                    selected = reminderMinutes == mins,
                                    onClick = { reminderMinutes = mins },
                                    label = { Text(DateTimeUtils.formatReminderLead(mins, strings)) },
                                )
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(strings.cancel)
                }
                Button(
                    enabled = !isSaving,
                    onClick = {
                        if (subject.isBlank()) {
                            validationError = strings.enterExamSubjectErr
                        } else {
                            validationError = null
                            onSave(
                                Exam(
                                    id = existing?.id.orEmpty(),
                                    userId = existing?.userId.orEmpty(),
                                    subject = subject.trim(),
                                    courseCode = courseCode.trim(),
                                    examDateMillis = examDateMillis,
                                    durationMinutes = durationMinutes.toLong(),
                                    venue = venue.trim(),
                                    seatInfo = seatInfo.trim(),
                                    examType = examType.name,
                                    notes = notes.trim(),
                                    reminderMinutesBefore = reminderMinutes,
                                    reminderEnabled = reminderEnabled,
                                    createdAt = existing?.createdAt,
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_exam_button"),
                ) {
                    Text(if (existing == null) strings.saveExamBtn else strings.updateExamBtn)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = examDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = datePickerState.selectedDateMillis
                    if (selected != null) {
                        val cal = Calendar.getInstance().apply { timeInMillis = examDateMillis }
                        examDateMillis = DateTimeUtils.combineDateAndTime(
                            dateMillisUtcFromPicker = selected,
                            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
                            minute = cal.get(Calendar.MINUTE),
                        )
                    }
                    showDatePicker = false
                }) { Text(strings.ok) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = examDateMillis }
        TimePickerDialog(
            title = strings.dateStartTimeLabel,
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            onConfirm = { h, m ->
                examDateMillis = Calendar.getInstance().apply {
                    timeInMillis = examDateMillis
                    set(Calendar.HOUR_OF_DAY, h)
                    set(Calendar.MINUTE, m)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false },
        )
    }
}
