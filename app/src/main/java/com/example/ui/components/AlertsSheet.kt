package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.Assignment
import com.example.data.ClassSession
import com.example.data.Exam
import com.example.ui.theme.LocalAcademicColors
import com.example.util.DateTimeUtils
import com.example.util.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsSheet(
    overdueAssignments: List<Assignment>,
    upcomingClassesToday: List<ClassSession>,
    approachingExams: List<Exam>,
    onSelectAssignment: (Assignment) -> Unit,
    onSelectClass: (ClassSession) -> Unit,
    onSelectExam: (Exam) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val nowMillis = System.currentTimeMillis()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isEmpty = overdueAssignments.isEmpty() && upcomingClassesToday.isEmpty() && approachingExams.isEmpty()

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
                text = strings.alertsTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.alertsSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (isEmpty) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsNone,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(strings.noAlertsTitle, style = MaterialTheme.typography.titleMedium)
                        Text(strings.noAlertsDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                if (overdueAssignments.isNotEmpty()) {
                    Text(
                        text = strings.overdueAssignmentsHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = academic.examsAccent,
                    )
                    overdueAssignments.forEach { task ->
                        AlertItemRow(
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            title = task.title,
                            subtitle = DateTimeUtils.formatRelativeDue(task.dueDateMillis, nowMillis, strings),
                            accent = academic.examsAccent,
                            container = academic.examsContainer,
                            onClick = {
                                onDismiss()
                                onSelectAssignment(task)
                            },
                        )
                    }
                }

                if (approachingExams.isNotEmpty()) {
                    Text(
                        text = strings.approachingExamsHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = academic.assignmentsAccent,
                    )
                    approachingExams.forEach { exam ->
                        val (num, unit) = DateTimeUtils.formatExamCountdownNumber(exam.examDateMillis, nowMillis, strings)
                        AlertItemRow(
                            icon = Icons.Filled.School,
                            title = exam.subject,
                            subtitle = "$num $unit · ${DateTimeUtils.formatDateTime(exam.examDateMillis)}",
                            accent = academic.examsAccent,
                            container = academic.examsContainer,
                            onClick = {
                                onDismiss()
                                onSelectExam(exam)
                            },
                        )
                    }
                }

                if (upcomingClassesToday.isNotEmpty()) {
                    Text(
                        text = strings.upcomingClassesHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = academic.classesAccent,
                    )
                    upcomingClassesToday.forEach { session ->
                        AlertItemRow(
                            icon = Icons.Filled.Schedule,
                            title = "${session.courseCode} · ${session.courseTitle}",
                            subtitle = listOfNotNull(
                                DateTimeUtils.formatMinutesOfDay(session.startMinutes.toInt()),
                                session.location.ifBlank { null },
                            ).joinToString(" · "),
                            accent = academic.classesAccent,
                            container = academic.classesContainer,
                            onClick = {
                                onDismiss()
                                onSelectClass(session)
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AlertItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = RoundedCornerShape(10.dp),
                color = container,
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
