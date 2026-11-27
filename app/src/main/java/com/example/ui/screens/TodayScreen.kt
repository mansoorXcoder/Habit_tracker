package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HabitWithLog
import com.example.data.model.HomeBackgroundConfig
import com.example.data.model.ProgressStats
import com.example.data.model.UserProfileEntity
import com.example.ui.components.CircularProgressGauge
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HomeBackgroundBackdrop
import com.example.ui.components.readableHeroTextShadow
import com.example.ui.theme.AccentHeart
import com.example.ui.theme.AccentHeartBg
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
    onHabitClick: (Long) -> Unit,
    onAddHabitClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCount = todayHabits.size
    val completedCount = todayHabits.count { it.isCompletedToday }
    val progressFloat = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val todayPercent = (progressFloat * 100f).roundToInt()
    val animatedLinearProgress by animateFloatAsState(
        targetValue = progressFloat,
        label = "linear_progress"
    )

    val now = Date()
    val dateDisplay = SimpleDateFormat("MMM d, yyyy", Locale.US).format(now)
    val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hourOfDay < 12 -> "Good Morning,"
        hourOfDay < 17 -> "Good Afternoon,"
        else -> "Good Evening,"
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
    val backdropScrollAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                0f
            } else {
                (1f - (listState.firstVisibleItemScrollOffset / 520f)).coerceIn(0f, 1f)
            }
        }
    }
    val heroTextShadow = remember { readableHeroTextShadow() }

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
                    .graphicsLayer { alpha = backdropScrollAlpha }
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
                    // Top utility bar: App Logo + Lives/Streak Pills + Settings
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("home_app_logo")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MonoBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                    contentDescription = "HabitFlow Logo",
                                    tint = MonoWhite,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "HabitFlow",
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    color = MonoBlack,
                                    shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                                )
                            )
                        }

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
                                    tint = MonoBlack,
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
                                text = "$completedCount of $totalCount habits completed ($todayPercent%)",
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

                            // Streak Eligibility Status (70% vs 100%)
                            val streakStatusText = when {
                                totalCount == 0 -> "Add a habit to start your streak"
                                todayPercent >= 100 -> "★ 100% Perfect Day & Daily Streak unlocked!"
                                todayPercent >= 70 -> "✓ 70% Daily Streak qualified! Complete all for a Perfect Day"
                                else -> "Reach 70% today to qualify for your daily streak"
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

                val checkBgColor by animateColorAsState(
                    targetValue = if (isDone) MonoBlack else MonoWhite,
                    label = "check_bg"
                )
                val checkBorderColor by animateColorAsState(
                    targetValue = if (isDone) MonoBlack else MonoBorder,
                    label = "check_border"
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onHabitClick(habit.id) }
                        .testTag("habit_item_${habit.id}"),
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
                        HabitIconBadge(
                            iconName = habit.iconName,
                            size = 46.dp,
                            iconSize = 22.dp,
                            isSelected = isDone
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        // Structured Column displaying Title, Description, AND Duration + Reminder Time together without overlap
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
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Accessible 48dp minimum touch target wrapper around checkbox
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleHabit(habit.id) }
                                .testTag("toggle_habit_${habit.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(checkBgColor)
                                    .border(BorderStroke(1.5.dp, checkBorderColor), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Completed",
                                        tint = MonoWhite,
                                        modifier = Modifier.size(17.dp)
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
    val heroTextShadow = remember { readableHeroTextShadow() }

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MonoBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = "HabitFlow Logo",
                                tint = MonoWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HabitFlow",
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack,
                                shadow = if (homeBackgroundConfig.hasImage) heroTextShadow else null
                            )
                        )
                    }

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
