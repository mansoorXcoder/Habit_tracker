package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfileEntity
import com.example.data.repository.AppLogEntry
import com.example.data.repository.AppLogLevel
import com.example.ui.theme.AccentError
import com.example.ui.theme.AccentErrorBg
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentHeartBg
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import kotlin.math.roundToInt

/**
 * Streaks & Hearts Settings Card.
 * Includes customizable Streak Threshold (0–100%, default 70%) and Hearts toggle
 * (asks for user confirmation before enabling the Hearts system).
 */
@Composable
fun StreaksHeartsSettingsCard(
    heartsEnabled: Boolean,
    livesCount: Int,
    onSetHeartsEnabled: (Boolean) -> Unit,
    streakThresholdPercent: Int = UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT,
    onUpdateStreakThreshold: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showEnableConfirmDialog by remember { mutableStateOf(false) }
    var draftThreshold by remember(streakThresholdPercent) {
        mutableIntStateOf(
            streakThresholdPercent.coerceIn(
                UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
                UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
            )
        )
    }
    val thresholdPresets = remember { listOf(50, 70, 80, 100) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Streak Threshold Card (0–100%, default 70%)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("streak_threshold_settings_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MonoSurfaceVariant)
                                .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Streak Threshold",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Daily completion needed to keep your streak alive",
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MonoGrayMedium
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MonoBlack)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("streak_threshold_value_badge")
                    ) {
                        Text(
                            text = "$draftThreshold%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Slider(
                    value = draftThreshold.toFloat(),
                    onValueChange = { raw ->
                        draftThreshold = raw.roundToInt().coerceIn(
                            UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT,
                            UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT
                        )
                    },
                    onValueChangeFinished = {
                        if (draftThreshold != streakThresholdPercent) {
                            onUpdateStreakThreshold(draftThreshold)
                        }
                    },
                    valueRange = UserProfileEntity.MIN_STREAK_THRESHOLD_PERCENT.toFloat()..
                        UserProfileEntity.MAX_STREAK_THRESHOLD_PERCENT.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = MonoBlack,
                        activeTrackColor = MonoBlack,
                        inactiveTrackColor = MonoBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("streak_threshold_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "0%", fontSize = 10.sp, color = MonoGrayMedium)
                    Text(
                        text = if (draftThreshold == UserProfileEntity.DEFAULT_STREAK_THRESHOLD_PERCENT) {
                            "Default (70%)"
                        } else {
                            "Custom threshold"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MonoGrayMedium
                    )
                    Text(text = "100%", fontSize = 10.sp, color = MonoGrayMedium)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    thresholdPresets.forEach { preset ->
                        val isSelected = draftThreshold == preset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) MonoBlack else MonoSurfaceVariant)
                                .border(
                                    BorderStroke(1.dp, if (isSelected) MonoBlack else MonoBorder),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    draftThreshold = preset
                                    onUpdateStreakThreshold(preset)
                                }
                                .padding(vertical = 8.dp)
                                .testTag("streak_threshold_preset_$preset"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$preset%",
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MonoWhite else MonoBlack
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Streaks recalculate cleanly from your existing history without removing past logs.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )
            }
        }

        // Hearts (Recovery Lives) Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hearts_settings_card"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (heartsEnabled) AccentHeartBg else MonoSurfaceVariant)
                                .border(
                                    BorderStroke(1.dp, if (heartsEnabled) AccentHeart.copy(alpha = 0.35f) else MonoBorder),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = if (heartsEnabled) AccentHeart else MonoGrayMedium,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hearts System",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (heartsEnabled) {
                                    "Hearts enabled ($livesCount recovery lives) · +1 heart every 7 streak days"
                                } else {
                                    "Streaks-only mode · Enable Hearts to protect streaks with recovery lives"
                                },
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MonoGrayMedium
                            )
                        }
                    }

                    Switch(
                        checked = heartsEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled) {
                                showEnableConfirmDialog = true
                            } else {
                                onSetHeartsEnabled(false)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MonoWhite,
                            checkedTrackColor = MonoBlack,
                            uncheckedThumbColor = MonoGrayLight,
                            uncheckedTrackColor = MonoBorder
                        ),
                        modifier = Modifier.testTag("hearts_enabled_switch")
                    )
                }
            }
        }
    }

    if (showEnableConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showEnableConfirmDialog = false },
            containerColor = MonoWhite,
            title = {
                Text(
                    text = "Enable Hearts System?",
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
            },
            text = {
                Text(
                    text = "Would you like to enable the Hearts (Recovery Lives) system? Hearts start at 10 lives, automatically protect your daily streak when you miss a day, and award +1 heart for every 7 consecutive streak days. Your existing streak history is preserved.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MonoBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEnableConfirmDialog = false
                        onSetHeartsEnabled(true)
                    },
                    modifier = Modifier.testTag("confirm_enable_hearts_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Enable Hearts", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEnableConfirmDialog = false }) {
                    Text("Not Now", color = MonoBlack)
                }
            }
        )
    }
}

/**
 * Logs Management Settings Card backed by the `logs` folder.
 * Allows enabling/disabling logging, choosing log levels, viewing, exporting, and clearing logs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogsManagementSettingsCard(
    logsEnabled: Boolean,
    logLevel: AppLogLevel,
    logEntries: List<AppLogEntry>,
    onToggleLogsEnabled: (Boolean) -> Unit,
    onSelectLogLevel: (AppLogLevel) -> Unit,
    onExportLogsFile: () -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogsViewer by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("logs_management_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MonoWhite),
        border = BorderStroke(1.dp, MonoBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BugReport,
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Logs Management",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${logEntries.size} log entries stored in logs/habitflow.log",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MonoGrayMedium
                        )
                    }
                }

                Switch(
                    checked = logsEnabled,
                    onCheckedChange = onToggleLogsEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MonoWhite,
                        checkedTrackColor = MonoBlack,
                        uncheckedThumbColor = MonoGrayLight,
                        uncheckedTrackColor = MonoBorder
                    ),
                    modifier = Modifier.testTag("logs_enabled_switch")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Log Level",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoBlack
            )
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLogLevel.entries.forEach { level ->
                    val isSelected = level == logLevel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) MonoBlack else MonoSurfaceVariant)
                            .border(
                                BorderStroke(1.dp, if (isSelected) MonoBlack else MonoBorder),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectLogLevel(level) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("log_level_${level.name.lowercase()}")
                    ) {
                        Text(
                            text = level.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MonoWhite else MonoBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showLogsViewer = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("view_logs_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "View",
                        color = MonoBlack,
                        fontSize = 11.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = onExportLogsFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("export_logs_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SaveAlt,
                        contentDescription = null,
                        tint = MonoBlack,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Export",
                        color = MonoBlack,
                        fontSize = 11.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }

                OutlinedButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("clear_logs_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MonoBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        tint = AccentError,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Clear",
                        color = AccentError,
                        fontSize = 11.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showLogsViewer) {
        LogsViewerDialog(
            entries = logEntries,
            onDismiss = { showLogsViewer = false },
            onCopyLogs = onCopyLogs,
            onExportLogs = onExportLogsFile
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = MonoWhite,
            title = { Text("Clear Application Logs?", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                Text(
                    text = "This will clear all stored log entries in the logs folder. Your habits, streaks, and settings will not be affected.",
                    fontSize = 13.sp,
                    color = MonoBlack
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearLogs()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Clear Logs", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }
}

@Composable
private fun LogsViewerDialog(
    entries: List<AppLogEntry>,
    onDismiss: () -> Unit,
    onCopyLogs: () -> Unit,
    onExportLogs: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = {
            Text(
                text = "Application Logs (${entries.size})",
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MonoSurfaceVariant)
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No log entries recorded yet.",
                            fontSize = 12.sp,
                            color = MonoGrayMedium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MonoSurfaceVariant)
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries.reversed()) { entry ->
                            val badgeBg = when (entry.level) {
                                AppLogLevel.ERROR -> AccentErrorBg
                                AppLogLevel.WARN -> MonoBorder
                                AppLogLevel.INFO -> MonoBlack
                                AppLogLevel.DEBUG -> MonoWhite
                            }
                            val badgeText = when (entry.level) {
                                AppLogLevel.ERROR -> AccentError
                                AppLogLevel.WARN -> MonoBlack
                                AppLogLevel.INFO -> MonoWhite
                                AppLogLevel.DEBUG -> MonoGrayMedium
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MonoWhite)
                                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(badgeBg)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = entry.level.label,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeText
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = entry.tag,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MonoBlack
                                        )
                                    }
                                    Text(
                                        text = entry.timestamp,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MonoGrayMedium
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.message,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = MonoBlack
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportLogs,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.SaveAlt, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save File", color = MonoBlack, fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onCopyLogs,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = MonoBlack, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Logs", color = MonoBlack, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
            ) {
                Text("Close", color = MonoWhite)
            }
        }
    )
}
