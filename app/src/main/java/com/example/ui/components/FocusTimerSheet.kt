package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAcademicColors
import com.example.util.LocalAppStrings
import kotlinx.coroutines.delay
import java.util.Locale

private data class FocusPreset(val studyMin: Int, val breakMin: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerSheet(
    onSessionComplete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val academic = LocalAcademicColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val presets = remember {
        listOf(
            FocusPreset(15, 3),
            FocusPreset(25, 5),
            FocusPreset(50, 10),
        )
    }

    var studyMinutes by remember { mutableIntStateOf(25) }
    var breakMinutes by remember { mutableIntStateOf(5) }
    var showCustomControls by remember { mutableStateOf(false) }
    var isBreakPhase by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(studyMinutes * 60) }
    var studyLabel by remember { mutableStateOf("") }

    val totalSeconds = (if (isBreakPhase) breakMinutes else studyMinutes) * 60
    val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds else 0f

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            onSessionComplete(strings.focusCompleteMsg)
            isBreakPhase = !isBreakPhase
            remainingSeconds = (if (isBreakPhase) breakMinutes else studyMinutes) * 60
        }
    }

    fun applyDuration(nextStudy: Int, nextBreak: Int) {
        val clampedStudy = nextStudy.coerceIn(1, 180)
        val clampedBreak = nextBreak.coerceIn(1, 60)
        studyMinutes = clampedStudy
        breakMinutes = clampedBreak
        isRunning = false
        isBreakPhase = false
        remainingSeconds = clampedStudy * 60
    }

    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val formattedClock = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

    val ringColor = if (isBreakPhase) academic.successAccent else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activePreset = presets.firstOrNull { it.studyMin == studyMinutes && it.breakMin == breakMinutes }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = strings.focusTimerTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.focusSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    val label = when (preset.studyMin) {
                        15 -> strings.focusPresetQuick
                        25 -> strings.focusPresetPomodoro
                        else -> strings.focusPresetDeep
                    }
                    FilterChip(
                        selected = !showCustomControls && activePreset == preset,
                        onClick = {
                            showCustomControls = false
                            applyDuration(preset.studyMin, preset.breakMin)
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("focus_preset_${preset.studyMin}"),
                    )
                }
                item {
                    FilterChip(
                        selected = showCustomControls || activePreset == null,
                        onClick = { showCustomControls = !showCustomControls },
                        label = { Text(strings.focusPresetCustom) },
                        modifier = Modifier.testTag("focus_preset_custom"),
                    )
                }
            }

            if (showCustomControls || activePreset == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DurationAdjusterRow(
                            label = strings.focusStudyMinutesLabel,
                            minutes = studyMinutes,
                            unitLabel = strings.focusMinutesUnit,
                            minValue = 1,
                            maxValue = 180,
                            step = 5,
                            testTagPrefix = "focus_study",
                            onValueChange = { applyDuration(it, breakMinutes) },
                        )
                        DurationAdjusterRow(
                            label = strings.focusBreakMinutesLabel,
                            minutes = breakMinutes,
                            unitLabel = strings.focusMinutesUnit,
                            minValue = 1,
                            maxValue = 60,
                            step = 1,
                            testTagPrefix = "focus_break",
                            onValueChange = { applyDuration(studyMinutes, it) },
                        )
                    }
                }
            }

            // Circular countdown dial
            Box(
                modifier = Modifier.size(196.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(184.dp)) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = stroke,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isBreakPhase) strings.focusPhaseBreak else strings.focusPhaseStudy,
                        style = MaterialTheme.typography.labelSmall,
                        color = ringColor,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formattedClock,
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            OutlinedTextField(
                value = studyLabel,
                onValueChange = { if (it.length <= 60) studyLabel = it },
                placeholder = { Text(strings.focusLabelPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        isBreakPhase = false
                        remainingSeconds = studyMinutes * 60
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("focus_reset_button"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.focusReset)
                }
                Button(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("focus_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isRunning) strings.focusPause else strings.focusStart)
                }
            }
        }
    }
}

@Composable
private fun DurationAdjusterRow(
    label: String,
    minutes: Int,
    unitLabel: String,
    minValue: Int,
    maxValue: Int,
    step: Int,
    testTagPrefix: String,
    onValueChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onValueChange((minutes - step).coerceIn(minValue, maxValue)) },
                    enabled = minutes > minValue,
                    modifier = Modifier.testTag("${testTagPrefix}_minus"),
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "$label -")
                }
                Text(
                    text = "$minutes $unitLabel",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(
                    onClick = { onValueChange((minutes + step).coerceIn(minValue, maxValue)) },
                    enabled = minutes < maxValue,
                    modifier = Modifier.testTag("${testTagPrefix}_plus"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "$label +")
                }
            }
        }
        Slider(
            value = minutes.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(minValue, maxValue)) },
            valueRange = minValue.toFloat()..maxValue.toFloat(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_slider"),
        )
    }
}
