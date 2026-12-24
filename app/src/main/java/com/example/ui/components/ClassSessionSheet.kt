package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ClassColor
import com.example.data.ClassSession
import com.example.ui.theme.LocalAcademicColors
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings

private val CLASS_REMINDER_OPTIONS = listOf(0L, 5L, 10L, 15L, 30L, 60L)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassSessionSheet(
    existing: ClassSession?,
    defaultDayOfWeek: Int,
    defaultReminderMinutes: Long,
    isSaving: Boolean,
    findConflict: (ClassSession) -> ClassSession?,
    onSave: (ClassSession) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val academic = LocalAcademicColors.current

    var courseCode by remember(existing) { mutableStateOf(existing?.courseCode.orEmpty()) }
    var courseTitle by remember(existing) { mutableStateOf(existing?.courseTitle.orEmpty()) }
    var instructor by remember(existing) { mutableStateOf(existing?.instructor.orEmpty()) }
    var location by remember(existing) { mutableStateOf(existing?.location.orEmpty()) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var dayOfWeek by remember(existing, defaultDayOfWeek) {
        mutableIntStateOf(existing?.dayOfWeek?.toInt() ?: defaultDayOfWeek.coerceIn(1, 7))
    }
    var startMinutes by remember(existing) { mutableIntStateOf(existing?.startMinutes?.toInt() ?: 540) }
    var endMinutes by remember(existing) { mutableIntStateOf(existing?.endMinutes?.toInt() ?: 600) }
    var colorKey by remember(existing) { mutableStateOf(existing?.parsedColor ?: ClassColor.TEAL) }
    var reminderEnabled by remember(existing) { mutableStateOf(existing?.reminderEnabled ?: true) }
    var reminderMinutes by remember(existing, defaultReminderMinutes) {
        mutableLongStateOf((existing?.reminderMinutesBefore ?: defaultReminderMinutes).coerceIn(0L, 120L))
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val candidateForConflict = remember(existing, dayOfWeek, startMinutes, endMinutes) {
        ClassSession(
            id = existing?.id.orEmpty(),
            dayOfWeek = dayOfWeek.toLong(),
            startMinutes = startMinutes.toLong(),
            endMinutes = endMinutes.toLong(),
        )
    }
    val conflict = remember(candidateForConflict) {
        if (endMinutes > startMinutes) findConflict(candidateForConflict) else null
    }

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
                text = if (existing == null) strings.addClassTitle else strings.editClassTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { if (it.length <= 24) courseCode = it },
                    label = { Text(strings.courseCodeLabel) },
                    placeholder = { Text("CSC 301") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.42f)
                        .testTag("class_code_input"),
                )
                OutlinedTextField(
                    value = courseTitle,
                    onValueChange = { if (it.length <= 80) courseTitle = it },
                    label = { Text(strings.courseTitleLabel) },
                    placeholder = { Text("Data Structures") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.58f)
                        .testTag("class_title_input"),
                )
            }

            Text(strings.dayOfWeekLabel, style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(strings.dayShortLabels) { (iso, label) ->
                    FilterChip(
                        selected = dayOfWeek == iso,
                        onClick = { dayOfWeek = iso },
                        label = { Text(label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { showStartPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_start_time_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("${strings.startTimeLabel} · ${DateTimeUtils.formatMinutesOfDay(startMinutes)}")
                }
                OutlinedButton(
                    onClick = { showEndPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_end_time_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("${strings.endTimeLabel} · ${DateTimeUtils.formatMinutesOfDay(endMinutes)}")
                }
            }

            if (conflict != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = academic.assignmentsContainer,
                    border = BorderStroke(1.dp, academic.assignmentsAccent.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.WarningAmber,
                            contentDescription = null,
                            tint = academic.assignmentsAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${strings.overlapWarning} (${conflict.courseCode} ${DateTimeUtils.formatMinutesCompact(conflict.startMinutes.toInt())}–${DateTimeUtils.formatMinutesCompact(conflict.endMinutes.toInt())})",
                            style = MaterialTheme.typography.bodySmall,
                            color = academic.assignmentsOnContainer,
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { if (it.length <= 60) location = it },
                    label = { Text(strings.roomLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_location_input"),
                )
                OutlinedTextField(
                    value = instructor,
                    onValueChange = { if (it.length <= 60) instructor = it },
                    label = { Text(strings.instructorLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("class_instructor_input"),
                )
            }

            Text(strings.colorAccentLabel, style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClassColor.entries.forEach { option ->
                    val swatch = academic.accentFor(option)
                    val selected = option == colorKey
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .clickable { colorKey = option },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = option.label,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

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
                        Text(strings.classReminderLabel, style = MaterialTheme.typography.titleSmall)
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                        )
                    }
                    if (reminderEnabled) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(CLASS_REMINDER_OPTIONS) { mins ->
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

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text(strings.notesOptionalLabel) },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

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
                        when {
                            courseCode.isBlank() -> validationError = strings.enterCourseCodeErr
                            courseTitle.isBlank() -> validationError = strings.enterCourseTitleErr
                            endMinutes <= startMinutes -> validationError = strings.endAfterStartErr
                            else -> {
                                validationError = null
                                onSave(
                                    ClassSession(
                                        id = existing?.id.orEmpty(),
                                        userId = existing?.userId.orEmpty(),
                                        courseCode = courseCode.trim(),
                                        courseTitle = courseTitle.trim(),
                                        instructor = instructor.trim(),
                                        location = location.trim(),
                                        dayOfWeek = dayOfWeek.toLong(),
                                        startMinutes = startMinutes.toLong(),
                                        endMinutes = endMinutes.toLong(),
                                        reminderMinutesBefore = reminderMinutes,
                                        reminderEnabled = reminderEnabled,
                                        colorKey = colorKey.name,
                                        notes = notes.trim(),
                                        createdAt = existing?.createdAt,
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("save_class_button"),
                ) {
                    Text(if (existing == null) strings.saveClassBtn else strings.updateClassBtn)
                }
            }
        }
    }

    if (showStartPicker) {
        TimePickerDialog(
            title = strings.startTimeLabel,
            initialHour = startMinutes / 60,
            initialMinute = startMinutes % 60,
            onConfirm = { h, m ->
                startMinutes = h * 60 + m
                if (endMinutes <= startMinutes) {
                    endMinutes = (startMinutes + 60).coerceAtMost(1439)
                }
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false },
        )
    }

    if (showEndPicker) {
        TimePickerDialog(
            title = strings.endTimeLabel,
            initialHour = endMinutes / 60,
            initialMinute = endMinutes % 60,
            onConfirm = { h, m ->
                endMinutes = (h * 60 + m).coerceAtLeast(1)
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    title: String,
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(strings.ok)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
