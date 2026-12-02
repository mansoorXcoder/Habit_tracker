package com.example.ui.screens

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HabitLogType
import com.example.data.model.HabitWithLog
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.ProgressStats
import com.example.data.model.UserProfileEntity
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIcons
import com.example.ui.components.HabitLogEntryDialog
import com.example.ui.components.HomeBackgroundBackdrop
import com.example.ui.components.LogTypeTagPill
import com.example.ui.components.readableHeroTextShadow
import com.example.ui.theme.AccentError
import com.example.ui.theme.AccentErrorBg
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentHeartBg
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBackgroundLight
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
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    userName: String,
    userProfile: UserProfileEntity = UserProfileEntity(),
    todayHabits: List<HabitWithLog>,
    progressStats: ProgressStats = ProgressStats(),
    homeBackgroundConfig: HomeBackgroundConfig = HomeBackgroundConfig.Default,
    isWallpaperActive: Boolean = false,
    heartsEnabled: Boolean = true,
    isLoading: Boolean = false,
    onToggleHabit: (Long) -> Unit,
    onLogHabitEntry: (habitId: Long, logValue: Int, completed: Boolean, logNote: String, logStatus: String) -> Unit = { _, _, _, _, _ -> },
    onHabitClick: (Long) -> Unit,
    onAddHabitClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var habitForLogEntry by remember { mutableStateOf<HabitWithLog?>(null) }
    val scheduledTodayHabits = remember(todayHabits) { todayHabits.filter { it.isScheduledToday } }
    val totalCount = scheduledTodayHabits.size
    val completedCount = scheduledTodayHabits.count { it.isCompletedToday }
    val progressFloat = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val todayPercent = (progressFloat * 100f).roundToInt().coerceIn(0, 100)
    val animatedLinearProgress by animateFloatAsState(
        targetValue = progressFloat,
        label = "linear_progress"
    )

    val dateDisplay = remember(progressStats.currentMonthTitle, todayHabits.size) {
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
    }
    val greeting = remember(progressStats.currentMonthTitle, todayHabits.size) {
        val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hourOfDay < 12 -> "Good Morning,"
            hourOfDay < 17 -> "Good Afternoon,"
            else -> "Good Evening,"
        }
    }
    val heroSubtitle = userProfile.customMorningMessage.ifBlank {
        "Small daily habits build unstoppable momentum."
    }

    val backdropBlendColor = if (isWallpaperActive) {
        MonoBackgroundLight.copy(alpha = 0.72f)
    } else {
        MonoBackgroundLight
    }

    if (isLoading) {
        TodayLoadingSkeleton(
            greeting = greeting,
            userName = userName,
            subtitle = heroSubtitle,
            homeBackgroundConfig = homeBackgroundConfig,
            blendColor = backdropBlendColor,
            onSettingsClick = onSettingsClick,
            modifier = modifier
        )
        return
    }

    val listState = rememberLazyListState()
    val backdropScrollAlphaState = remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                0f
            } else {
                (1f - (listState.firstVisibleItemScrollOffset / 520f)).coerceIn(0f, 1f)
            }
        }
    }
    val heroTextShadow = readableHeroTextShadow()

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp
        val heroBackdropHeight = if (isWideScreen) 390.dp else 350.dp

        // Full-bleed immersive Home background image seamlessly dissolving into the app background
        if (homeBackgroundConfig.hasImage) {
            HomeBackgroundBackdrop(
                config = homeBackgroundConfig,
                blendColor = backdropBlendColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroBackdropHeight)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { alpha = backdropScrollAlphaState.value }
                    .testTag("home_immersive_background")
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
                .padding(horizontal = if (isWideScreen) 28.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Immersive Hero Header: App Logo, Status Pills, Greeting & Subtitle directly over background
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 12.dp, bottom = 6.dp)
                ) {
                    // Top utility bar: Empty left area + Lives/Streak Pills & Settings on the right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Recovery Lives Badge (only displayed when Hearts system is enabled)
                            if (heartsEnabled) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(AccentHeartBg.copy(alpha = 0.92f))
                                        .border(
                                            BorderStroke(1.dp, AccentHeart.copy(alpha = 0.35f)),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("home_lives_badge"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Favorite,
                                        contentDescription = "Recovery Lives",
                                        tint = AccentHeart,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${progressStats.livesCount}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MonoBlack
                                    )
                                }
                            }

                            // Streak Pill
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MonoWhite.copy(alpha = 0.88f))
                                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("home_streak_badge"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = Color(0xFFF97316),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${progressStats.currentStreakDays}d",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                            }

                            // Settings Icon Button (48dp accessibility touch target with frosted pill)
                            IconButton(
                                onClick = onSettingsClick,
                                modifier = Modifier.testTag("settings_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MonoWhite.copy(alpha = 0.88f))
                                        .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = MonoBlack,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Greeting & Subtitle directly over background (no border, no banner card)
                    Text(
                        text = greeting,
                        style = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoBlack.copy(alpha = 0.74f),
                            shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = userName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            color = MonoBlack,
                            shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                        )
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = heroSubtitle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Medium,
                            color = MonoBlack.copy(alpha = 0.78f),
                            shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                        ),
                        modifier = Modifier.testTag("home_hero_subtitle")
                    )
                }
            }

            // Today's Progress Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_progress_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite.copy(alpha = 0.95f)),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressGauge(
                            completed = completedCount,
                            total = totalCount,
                            size = 90.dp,
                            strokeWidth = 9.dp
                        )

                        Spacer(modifier = Modifier.width(18.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Progress",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = if (totalCount > 0) {
                                    "$completedCount of $totalCount habits completed ($todayPercent%)"
                                } else {
                                    "No Activity · No habits scheduled today"
                                },
                                fontSize = 12.sp,
                                color = MonoGrayMedium
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { animatedLinearProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MonoBlack,
                                trackColor = MonoSurfaceVariant,
                                strokeCap = StrokeCap.Round
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Streak Eligibility Status (customizable threshold vs 100%)
                            val threshold = progressStats.streakThresholdPercent.coerceIn(0, 100)
                            val streakStatusText = when {
                                totalCount == 0 -> "Rest day · Unscheduled days won't break your streak"
                                todayPercent >= 100 -> "★ 100% Perfect Day & Daily Streak unlocked!"
                                todayPercent >= threshold -> "✓ ${threshold}% Daily Streak qualified! Complete all for a Perfect Day"
                                else -> "Reach ${threshold}% today to qualify for your daily streak"
                            }
                            Text(
                                text = streakStatusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MonoSurfaceVariant)
                                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarToday,
                                        contentDescription = null,
                                        tint = MonoGrayMedium,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = dateDisplay,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MonoBlack
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Today's Habits Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Today's Habits",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Text(
                            text = "${todayHabits.size}/${progressStats.maxHabitsAllowed} habits (${UserProfileEntity.MIN_HABITS_COUNT}–${UserProfileEntity.MAX_HABITS_LIMIT} entries)",
                            fontSize = 11.sp,
                            color = MonoGrayMedium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MonoBlack)
                            .clickable { onAddHabitClick() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("add_habit_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Habit",
                            tint = MonoWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoWhite
                        )
                    }
                }
            }

            // Empty state when no habits exist (never rendered while isLoading is true)
            if (!isLoading && todayHabits.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MonoWhite),
                        border = BorderStroke(1.dp, MonoBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = MonoGrayLight
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No habits scheduled for today",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap 'Add' to set up your first daily routine.",
                                fontSize = 12.sp,
                                color = MonoGrayMedium
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onAddHabitClick,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                            ) {
                                Text("Add Habit", color = MonoWhite)
                            }
                        }
                    }
                }
            }

            // Habit Items List (Fixed layout: displays BOTH description AND time pills cleanly without overlap)
            items(todayHabits, key = { it.habit.id }) { item ->
                val habit = item.habit
                val isDone = item.isCompletedToday
                val logType = habit.resolvedLogType()
                val target = habit.resolvedTargetValue()
                val isMissed = item.isExplicitlyMissedToday
                val categoryStyle = HabitIcons.getCategoryColorStyle(habit.category, IsDarkTheme)
                val logStyle = HabitIcons.getLogTypeColorStyle(logType, IsDarkTheme)

                val checkBgColor by animateColorAsState(
                    targetValue = when {
                        isDone -> categoryStyle.accent
                        isMissed -> AccentErrorBg
                        logType.isQuantitative && item.todayLogValue > 0 -> logStyle.containerBg
                        else -> MonoWhite
                    },
                    label = "check_bg"
                )
                val checkBorderColor by animateColorAsState(
                    targetValue = when {
                        isDone -> categoryStyle.accent
                        isMissed -> AccentError
                        logType.isQuantitative && item.todayLogValue > 0 -> logStyle.accent
                        else -> MonoBorder
                    },
                    label = "check_border"
                )
                val checkScale by animateFloatAsState(
                    targetValue = if (isDone) 1.07f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "check_scale"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onHabitClick(habit.id) }
                        .testTag("habit_item_${habit.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(
                        width = if (isDone) 1.2.dp else 1.dp,
                        color = if (isDone) categoryStyle.border else MonoBorder
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitIconBadge(
                            iconName = habit.iconName,
                            category = habit.category,
                            size = 46.dp,
                            iconSize = 22.dp,
                            isSelected = isDone
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        // Structured Column displaying Title, Description, AND Log Progress / Duration / Reminder Time together without overlap
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = habit.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (habit.subtitle.isNotBlank()) {
                                Text(
                                    text = habit.subtitle,
                                    fontSize = 12.sp,
                                    color = MonoGrayMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Tailored Log Type Progress / Status badge for non-Check-off log types
                                if (logType != HabitLogType.CHECK) {
                                    if (isMissed) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(AccentErrorBg)
                                                .border(BorderStroke(1.dp, AccentError.copy(alpha = 0.5f)), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = null,
                                                tint = AccentError,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "Missed",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AccentError
                                            )
                                        }
                                    } else {
                                        val pillText = if (logType == HabitLogType.DONE_MISSED) {
                                            if (isDone) "Done" else "Done / Missed"
                                        } else {
                                            logType.formatProgress(item.todayLogValue, target)
                                        }
                                        LogTypeTagPill(
                                            logType = logType,
                                            textOverride = pillText
                                        )
                                    }
                                }

                                // Goal duration badge
                                if (habit.goalDuration.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MonoSurfaceVariant)
                                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MonoGrayMedium,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = habit.goalDuration,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MonoBlack
                                        )
                                    }
                                }

                                // Reminder time badge
                                if (habit.reminderEnabled && habit.reminderTime.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MonoSurfaceVariant)
                                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = MonoGrayMedium,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = habit.reminderTime,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MonoBlack
                                        )
                                    }
                                }
                            }

                            if (item.todayLogNote.isNotBlank()) {
                                Text(
                                    text = "“${item.todayLogNote}”",
                                    fontSize = 11.sp,
                                    color = MonoGrayMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Accessible 48dp minimum touch target wrapper around completion/log action button
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (logType == HabitLogType.CHECK) {
                                        onToggleHabit(habit.id)
                                    } else {
                                        habitForLogEntry = item
                                    }
                                }
                                .testTag("toggle_habit_${habit.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        scaleX = checkScale
                                        scaleY = checkScale
                                    }
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(checkBgColor)
                                    .border(BorderStroke(1.5.dp, checkBorderColor), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isDone -> Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Completed",
                                        tint = categoryStyle.onAccent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    isMissed -> Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Missed",
                                        tint = AccentError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    logType != HabitLogType.CHECK -> Icon(
                                        imageVector = HabitIcons.getLogTypeIcon(logType),
                                        contentDescription = "Log ${logType.label}",
                                        tint = logStyle.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    habitForLogEntry?.let { activeItem ->
        HabitLogEntryDialog(
            habit = activeItem.habit,
            dateLabel = dateDisplay,
            initialValue = activeItem.todayLogValue,
            initialCompleted = activeItem.isCompletedToday,
            initialStatus = activeItem.todayLogStatus,
            initialNote = activeItem.todayLogNote,
            onDismiss = { habitForLogEntry = null },
            onSaveLog = { value, completed, note, status ->
                onLogHabitEntry(activeItem.habit.id, value, completed, note, status)
                habitForLogEntry = null
            }
        )
    }
}

@Composable
private fun TodayLoadingSkeleton(
    greeting: String,
    userName: String,
    subtitle: String,
    homeBackgroundConfig: HomeBackgroundConfig,
    blendColor: androidx.compose.ui.graphics.Color,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val heroTextShadow = readableHeroTextShadow()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("today_loading_skeleton"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp
        val heroBackdropHeight = if (isWideScreen) 390.dp else 350.dp

        if (homeBackgroundConfig.hasImage) {
            HomeBackgroundBackdrop(
                config = homeBackgroundConfig,
                blendColor = blendColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroBackdropHeight)
                    .align(Alignment.TopCenter)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
                .padding(horizontal = if (isWideScreen) 28.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 12.dp, bottom = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MonoWhite.copy(alpha = 0.88f))
                                .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MonoBlack,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = greeting,
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MonoBlack.copy(alpha = 0.74f),
                        shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = userName,
                    style = TextStyle(
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MonoBlack,
                        shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                    )
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = subtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = MonoBlack.copy(alpha = 0.78f),
                        shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                    )
                )
            }

            // Progress Card Skeleton
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MonoWhite.copy(alpha = 0.95f)),
                border = BorderStroke(1.dp, MonoBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(RoundedCornerShape(45.dp))
                            .background(MonoSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(18.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MonoSurfaceVariant)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MonoSurfaceVariant)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MonoSurfaceVariant)
                        )
                    }
                }
            }

            // Habit Cards Skeleton (3 placeholder rows)
            repeat(3) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.dp, MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MonoSurfaceVariant)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MonoSurfaceVariant)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.35f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(MonoSurfaceVariant)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MonoSurfaceVariant)
                        )
                    }
                }
            }
        }
    }
}
