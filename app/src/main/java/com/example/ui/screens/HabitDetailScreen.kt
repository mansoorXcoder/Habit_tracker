package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitLogType
import com.example.ui.components.CategoryTagPill
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIcons
import com.example.ui.components.HabitLogEntryDialog
import com.example.ui.components.LogTypeTagPill
import com.example.ui.components.MonthlyCalendarView
import com.example.ui.theme.AccentError
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HabitDetailScreen(
    habit: HabitEntity?,
    logs: List<HabitLogEntity>,
    onBackClick: () -> Unit,
    onEditHabitClick: (HabitEntity) -> Unit,
    onToggleDate: (String) -> Unit,
    onLogHabitForDate: (dateString: String, logValue: Int, completed: Boolean, logNote: String, logStatus: String) -> Unit = { _, _, _, _, _ -> },
    onDeleteHabit: (Long) -> Unit,
    onArchiveHabit: (Long) -> Unit = {},
    onPauseHabit: (Long) -> Unit = {},
    onResumeHabit: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (habit == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "Habit not found", color = MonoGrayMedium)
        }
        return
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showLogEntryDialog by remember { mutableStateOf(false) }

    val logType = habit.resolvedLogType()
    val targetValue = habit.resolvedTargetValue()
    val categoryStyle = HabitIcons.getCategoryColorStyle(habit.category, IsDarkTheme)
    val logStyle = HabitIcons.getLogTypeColorStyle(logType, IsDarkTheme)
    val totalLoggedQuantity = logs.sumOf { it.logValue }

    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val displayDateFormat = SimpleDateFormat("MMM d, yyyy", Locale.US)
    val todayFormatted = dateFormat.format(Date())
    var selectedCalendarDate by remember { mutableStateOf(todayFormatted) }

    // Centralized DST-safe Streak & Completion Calculations honoring schedule history & inactive ranges
    val completedDates = logs.filter { it.completed && it.dateString <= todayFormatted }.map { it.dateString }.toSet()
    val totalCompletions = completedDates.size
    val (currentStreak, bestStreak) = remember(habit, logs, todayFormatted) {
        HabitLifecycle.calculateSingleHabitStreaks(habit, logs, todayFormatted)
    }
    val isPausedToday = habit.isPausedOnDate(todayFormatted)

    val selectedDateLog = logs.find { it.dateString == selectedCalendarDate }
    val isSelectedDateCompleted = completedDates.contains(selectedCalendarDate)
    val isSelectedDateMissed = selectedDateLog?.isExplicitlyMissed == true
    val selectedDateFormatted = try {
        displayDateFormat.format(dateFormat.parse(selectedCalendarDate) ?: Date())
    } catch (_: Exception) {
        selectedCalendarDate
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
                .padding(horizontal = if (isWideScreen) 28.dp else 20.dp)
        ) {
        // App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.testTag("habit_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MonoBlack
                )
            }

            Text(
                text = "Habit Detail",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("habit_detail_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "Options",
                        tint = MonoBlack
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Habit") },
                        onClick = {
                            menuExpanded = false
                            onEditHabitClick(habit)
                        }
                    )
                    if (isPausedToday) {
                        DropdownMenuItem(
                            text = { Text("Resume Habit") },
                            onClick = {
                                menuExpanded = false
                                onResumeHabit(habit.id)
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Pause for 3 Days") },
                            onClick = {
                                menuExpanded = false
                                onPauseHabit(habit.id)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Archive Habit") },
                        onClick = {
                            menuExpanded = false
                            onArchiveHabit(habit.id)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Habit", color = Color(0xFFDC2626)) },
                        onClick = {
                            menuExpanded = false
                            showDeleteConfirmDialog = true
                        }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Habit Header Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_detail_header_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitIconBadge(
                            iconName = habit.iconName,
                            category = habit.category,
                            size = 56.dp,
                            iconSize = 28.dp,
                            isRoundedRect = true
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = habit.title,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CategoryTagPill(category = habit.category)
                            }

                            if (habit.subtitle.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = habit.subtitle,
                                    fontSize = 12.sp,
                                    color = MonoGrayMedium
                                )
                            }
                        }
                    }
                }
            }

            // Specs Card (Goal, Frequency, Reminder, Edit Habit)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)) {
                        SpecRow(
                            icon = HabitIcons.getLogTypeIcon(logType),
                            iconTint = logStyle.accent,
                            label = "Log Type",
                            value = if (logType.isQuantitative) {
                                "${logType.label} (${logType.formatTargetGoal(targetValue)})"
                            } else {
                                logType.label
                            }
                        )
                        SpecRow(icon = Icons.Default.Flag, iconTint = categoryStyle.accent, label = "Goal", value = habit.goalDuration)
                        SpecRow(icon = Icons.Default.Repeat, label = "Frequency", value = HabitLifecycle.formatFrequencyLabel(habit.frequency))
                        SpecRow(icon = Icons.Default.Notifications, label = "Reminder", value = habit.reminderTime)
                        SpecClickableRow(
                            icon = Icons.Default.Edit,
                            label = "Edit Habit",
                            onClick = { onEditHabitClick(habit) }
                        )
                    }
                }
            }

            // Completion History Calendar
            item {
                MonthlyCalendarView(
                    habitLogs = logs,
                    selectedDate = selectedCalendarDate,
                    onDateClick = { clickedDate -> selectedCalendarDate = clickedDate },
                    modifier = Modifier.testTag("completion_history_calendar")
                )
            }

            // Date-Specific Completion Card (Shows status for selected date + toggle/log button)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoSurfaceVariant),
                    border = BorderStroke(1.dp, MonoBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = selectedDateFormatted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val statusText = when {
                                logType == HabitLogType.CHECK -> if (isSelectedDateCompleted) "Completed" else "Not completed"
                                logType == HabitLogType.DONE_MISSED -> when {
                                    isSelectedDateCompleted -> "Marked Done"
                                    isSelectedDateMissed -> "Marked Missed"
                                    else -> "Not logged yet"
                                }
                                else -> {
                                    val loggedVal = selectedDateLog?.logValue ?: 0
                                    val suffix = if (isSelectedDateCompleted) " · Completed" else ""
                                    logType.formatProgress(loggedVal, targetValue) + suffix
                                }
                            }
                            Text(
                                text = statusText,
                                fontSize = 11.sp,
                                color = when {
                                    isSelectedDateMissed -> AccentError
                                    isSelectedDateCompleted -> categoryStyle.accent
                                    else -> MonoGrayMedium
                                },
                                fontWeight = if (isSelectedDateCompleted || isSelectedDateMissed) FontWeight.SemiBold else FontWeight.Normal
                            )
                            val savedNote = selectedDateLog?.logNote.orEmpty()
                            if (savedNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "“$savedNote”",
                                    fontSize = 11.sp,
                                    color = MonoGrayMedium
                                )
                            }
                        }

                        if (logType == HabitLogType.CHECK) {
                            Button(
                                onClick = { onToggleDate(selectedCalendarDate) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSelectedDateCompleted) MonoWhite else categoryStyle.accent,
                                    contentColor = if (isSelectedDateCompleted) MonoBlack else categoryStyle.onAccent
                                ),
                                border = BorderStroke(1.dp, if (isSelectedDateCompleted) MonoBorder else categoryStyle.accent)
                            ) {
                                Icon(
                                    imageVector = if (isSelectedDateCompleted) Icons.Default.Close else Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSelectedDateCompleted) "Mark Incomplete" else "Mark Done",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Button(
                                onClick = { showLogEntryDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = logStyle.accent,
                                    contentColor = logStyle.onAccent
                                ),
                                modifier = Modifier.testTag("detail_log_entry_button")
                            ) {
                                Icon(
                                    imageVector = HabitIcons.getLogTypeIcon(logType),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedDateLog != null) "Update Log" else "Log ${logType.label}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Streak History Card (100% Dynamic!)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("streak_history_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Streak History",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 3 stat circles: Current, Best, Total
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                StreakStatCircle(value = "$currentStreak", label = "Current")
                                StreakStatCircle(value = "$bestStreak", label = "Best")
                                StreakStatCircle(value = "$totalCompletions", label = "Total")
                            }

                            // Longest streak
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = categoryStyle.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(text = "Longest streak", fontSize = 10.sp, color = MonoGrayMedium)
                                    Text(
                                        text = "$bestStreak days",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MonoBlack
                                    )
                                }
                            }
                        }

                        if (logType.isQuantitative && totalLoggedQuantity > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Logged (${logType.label})",
                                    fontSize = 11.sp,
                                    color = MonoGrayMedium
                                )
                                LogTypeTagPill(
                                    logType = logType,
                                    textOverride = logType.formatValue(totalLoggedQuantity)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Bottom Sticky Action Button: "Edit Habit" (Monochrome Black)
        Button(
            onClick = { onEditHabitClick(habit) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp)
                .height(52.dp)
                .testTag("bottom_edit_habit_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
        ) {
            Text(
                text = "Edit Habit",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoWhite
            )
        }
        }
    }

    if (showLogEntryDialog) {
        HabitLogEntryDialog(
            habit = habit,
            dateLabel = selectedDateFormatted,
            initialValue = selectedDateLog?.logValue ?: 0,
            initialCompleted = isSelectedDateCompleted,
            initialStatus = selectedDateLog?.logStatus ?: "",
            initialNote = selectedDateLog?.logNote ?: "",
            onDismiss = { showLogEntryDialog = false },
            onSaveLog = { value, completed, note, status ->
                onLogHabitForDate(selectedCalendarDate, value, completed, note, status)
                showLogEntryDialog = false
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = MonoWhite,
            title = { Text("Delete Habit?", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = { Text("Delete '${habit.title}' from your active list? Past completion history and progress stats will be preserved, and you can restore it anytime.", color = MonoBlack) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteHabit(habit.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }
}

@Composable
private fun SpecRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    iconTint: Color = MonoGrayMedium
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = label, fontSize = 13.sp, color = MonoBlack)
        }
        Text(text = value, fontSize = 13.sp, color = MonoGrayMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SpecClickableRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = MonoGrayMedium, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = label, fontSize = 13.sp, color = MonoBlack)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MonoGrayMedium,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun StreakStatCircle(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MonoSurfaceVariant)
                .border(BorderStroke(1.dp, MonoBorder), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, fontSize = 10.sp, color = MonoGrayMedium)
    }
}
