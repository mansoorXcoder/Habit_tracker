package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogType
import com.example.ui.theme.AccentError
import com.example.ui.theme.AccentErrorBg
import com.example.ui.theme.AccentSuccess
import com.example.ui.theme.AccentSuccessBg
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite

/**
 * Tailored, validated log entry dialog for Minutes, Points, Chapters, Done / Missed, Ideas, and Problems.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitLogEntryDialog(
    habit: HabitEntity,
    dateLabel: String,
    initialValue: Int,
    initialCompleted: Boolean,
    initialStatus: String,
    initialNote: String,
    onDismiss: () -> Unit,
    onSaveLog: (logValue: Int, completed: Boolean, logNote: String, logStatus: String) -> Unit
) {
    val logType = habit.resolvedLogType()
    val target = habit.resolvedTargetValue()
    val logStyle = HabitIcons.getLogTypeColorStyle(logType, IsDarkTheme)

    var valueText by remember(habit.id, initialValue) {
        mutableStateOf(if (initialValue > 0) initialValue.toString() else "")
    }
    var selectedDoneMissed by remember(habit.id, initialCompleted, initialStatus) {
        mutableStateOf(
            when {
                initialCompleted -> HabitLogType.STATUS_DONE
                initialStatus.equals(HabitLogType.STATUS_MISSED, ignoreCase = true) -> HabitLogType.STATUS_MISSED
                else -> HabitLogType.STATUS_DONE
            }
        )
    }
    var noteText by remember(habit.id, initialNote) { mutableStateOf(initialNote) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedValue = valueText.trim().toIntOrNull()
    val safePreviewValue = (parsedValue ?: 0).coerceAtLeast(0)
    val progressFraction = if (logType.isQuantitative) {
        (safePreviewValue.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    } else {
        if (selectedDoneMissed == HabitLogType.STATUS_DONE) 1f else 0f
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(logStyle.containerBg)
                        .border(BorderStroke(1.dp, logStyle.border), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = HabitIcons.getLogTypeIcon(logType),
                        contentDescription = logType.label,
                        tint = logStyle.accent,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = habit.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Text(
                        text = "${logType.label} · $dateLabel",
                        fontSize = 11.sp,
                        color = MonoGrayMedium
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (logType == HabitLogType.DONE_MISSED) {
                    Text(
                        text = "Select status for this entry",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MonoBlack
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DoneMissedChoiceCard(
                            label = "Done",
                            isSelected = selectedDoneMissed == HabitLogType.STATUS_DONE,
                            accentColor = AccentSuccess,
                            containerColor = AccentSuccessBg,
                            icon = Icons.Default.Check,
                            onClick = {
                                selectedDoneMissed = HabitLogType.STATUS_DONE
                                validationError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("log_choice_done")
                        )
                        DoneMissedChoiceCard(
                            label = "Missed",
                            isSelected = selectedDoneMissed == HabitLogType.STATUS_MISSED,
                            accentColor = AccentError,
                            containerColor = AccentErrorBg,
                            icon = Icons.Default.Close,
                            onClick = {
                                selectedDoneMissed = HabitLogType.STATUS_MISSED
                                validationError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("log_choice_missed")
                        )
                    }
                } else {
                    // Quantitative Input (Minutes, Points, Chapters, Ideas, Problems)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(logStyle.containerBg.copy(alpha = 0.55f))
                            .border(BorderStroke(1.dp, logStyle.border), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Goal Progress",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                            Text(
                                text = logType.formatProgress(safePreviewValue, target),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = logStyle.accent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = logStyle.accent,
                            trackColor = MonoSurfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    // Stepper + Direct Numeric Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val step = logType.quickAddIncrements.firstOrNull() ?: 1
                                val next = (safePreviewValue - step).coerceAtLeast(0)
                                valueText = next.toString()
                                validationError = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MonoSurfaceVariant)
                                .border(BorderStroke(1.dp, MonoBorder), CircleShape)
                                .testTag("log_value_decrement")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Decrease ${logType.label}",
                                tint = MonoBlack
                            )
                        }

                        OutlinedTextField(
                            value = valueText,
                            onValueChange = { raw ->
                                if (raw.length <= 6 && raw.all { it.isDigit() }) {
                                    valueText = raw
                                    validationError = null
                                }
                            },
                            placeholder = {
                                Text(
                                    text = "0 ${logType.unitPlural}",
                                    color = MonoGrayMedium,
                                    textAlign = TextAlign.Center
                                )
                            },
                            suffix = {
                                Text(
                                    text = logType.unitPlural,
                                    fontSize = 12.sp,
                                    color = MonoGrayMedium
                                )
                            },
                            singleLine = true,
                            isError = validationError != null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = logStyle.accent,
                                unfocusedBorderColor = MonoBorder,
                                focusedTextColor = MonoBlack,
                                unfocusedTextColor = MonoBlack,
                                cursorColor = logStyle.accent,
                                focusedContainerColor = MonoWhite,
                                unfocusedContainerColor = MonoWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("log_value_input")
                        )

                        IconButton(
                            onClick = {
                                val step = logType.quickAddIncrements.firstOrNull() ?: 1
                                val next = (safePreviewValue + step).coerceAtMost(HabitLogType.MAX_LOG_VALUE)
                                valueText = next.toString()
                                validationError = null
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(logStyle.containerBg)
                                .border(BorderStroke(1.dp, logStyle.border), CircleShape)
                                .testTag("log_value_increment")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Increase ${logType.label}",
                                tint = logStyle.accent
                            )
                        }
                    }

                    // Quick-add increment chips + 1-tap Target shortcut
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        logType.quickAddIncrements.forEach { inc ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MonoSurfaceVariant)
                                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = (safePreviewValue + inc).coerceAtMost(HabitLogType.MAX_LOG_VALUE)
                                        valueText = next.toString()
                                        validationError = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("log_quick_add_$inc")
                            ) {
                                Text(
                                    text = "+$inc ${logType.unitPlural}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MonoBlack
                                )
                            }
                        }

                        if (safePreviewValue < target) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(logStyle.containerBg)
                                    .border(BorderStroke(1.dp, logStyle.border), RoundedCornerShape(10.dp))
                                    .clickable {
                                        valueText = target.toString()
                                        validationError = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("log_hit_target_button")
                            ) {
                                Text(
                                    text = "Goal ($target)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = logStyle.accent
                                )
                            }
                        }
                    }
                }

                // Optional Note field (especially useful for Ideas, Problems, Chapters, Done/Missed)
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= HabitLogType.MAX_LOG_NOTE_LENGTH) noteText = it },
                    label = { Text("Note (optional)", fontSize = 12.sp) },
                    placeholder = { Text(logType.noteHint, fontSize = 12.sp, color = MonoGrayMedium) },
                    singleLine = false,
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = logStyle.accent,
                        unfocusedBorderColor = MonoBorder,
                        focusedTextColor = MonoBlack,
                        unfocusedTextColor = MonoBlack,
                        cursorColor = logStyle.accent,
                        focusedContainerColor = MonoWhite,
                        unfocusedContainerColor = MonoWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_note_input")
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AccentError
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (logType == HabitLogType.DONE_MISSED) {
                        val isDone = selectedDoneMissed == HabitLogType.STATUS_DONE
                        onSaveLog(
                            if (isDone) 1 else 0,
                            isDone,
                            noteText.trim(),
                            selectedDoneMissed
                        )
                    } else {
                        val parsed = valueText.trim().toIntOrNull()
                        if (parsed == null) {
                            validationError = "Please enter a valid number of ${logType.unitPlural}."
                            return@Button
                        }
                        val validation = HabitLogType.validateLogValue(logType, parsed)
                        if (validation.isFailure) {
                            validationError = validation.exceptionOrNull()?.message ?: "Invalid value."
                            return@Button
                        }
                        val validVal = validation.getOrThrow()
                        val isDone = validVal >= target
                        onSaveLog(
                            validVal,
                            isDone,
                            noteText.trim(),
                            if (isDone) HabitLogType.STATUS_DONE else ""
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = logStyle.accent,
                    contentColor = logStyle.onAccent
                ),
                modifier = Modifier.testTag("save_log_entry_button")
            ) {
                Text(
                    text = if (logType == HabitLogType.DONE_MISSED) "Save Status" else "Save Log",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MonoBlack)
            }
        }
    )
}

@Composable
private fun DoneMissedChoiceCard(
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    containerColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) accentColor else containerColor.copy(alpha = 0.55f),
        label = "choice_bg"
    )
    val content by animateColorAsState(
        targetValue = if (isSelected) Color.White else accentColor,
        label = "choice_fg"
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "choice_scale"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(BorderStroke(if (isSelected) 2.dp else 1.dp, accentColor.copy(alpha = 0.65f)), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = content,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}
