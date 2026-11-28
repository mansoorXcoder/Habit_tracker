package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompletionCelebrationEvent
import com.example.ui.theme.AccentSuccess
import com.example.ui.theme.AccentSuccessBg
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Restored Habit Completion Celebration Popup with radial particle burst animation.
 * Triggers exclusively when a habit is successfully marked as completed.
 */
@Composable
fun HabitCompletionCelebrationOverlay(
    event: CompletionCelebrationEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(event?.id) {
        if (event != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
            )
            delay(1600L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.78f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        ),
        exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.9f, animationSpec = tween(220)),
        modifier = modifier.fillMaxSize()
    ) {
        val activeEvent = event ?: return@AnimatedVisibility
        val categoryStyle = HabitIcons.getCategoryColorStyle(activeEvent.habitCategory, IsDarkTheme)
        val particleColors = remember(categoryStyle, activeEvent.isPerfectDay) {
            listOf(
                categoryStyle.accent,
                categoryStyle.accentSecondary,
                Color(0xFF10B981),
                Color(0xFFF59E0B),
                Color(0xFFEC4899),
                Color(0xFF38BDF8)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (IsDarkTheme) 0.42f else 0.20f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .testTag("habit_completion_celebration_popup"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 28.dp)
            ) {
                // Radial confetti & sparkle particle burst around the popup
                Canvas(
                    modifier = Modifier.size(300.dp)
                ) {
                    val progress = burstProgress.value
                    if (progress in 0.01f..0.99f) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension * 0.48f
                        val alpha = (1f - (progress * progress)).coerceIn(0f, 1f)
                        val count = 18

                        for (i in 0 until count) {
                            val angleRad = (2.0 * PI * i / count) + (if (i % 2 == 0) 0.08 else -0.06)
                            val speedFactor = if (i % 3 == 0) 1.0f else if (i % 3 == 1) 0.82f else 0.65f
                            val radius = maxRadius * progress * speedFactor + 32.dp.toPx()
                            val px = center.x + (cos(angleRad) * radius).toFloat()
                            val py = center.y + (sin(angleRad) * radius).toFloat()
                            val dotSize = (if (i % 2 == 0) 5.5.dp else 3.8.dp).toPx() * (1f - 0.35f * progress)
                            drawCircle(
                                color = particleColors[i % particleColors.size].copy(alpha = alpha),
                                radius = dotSize,
                                center = Offset(px, py)
                            )
                        }
                    }
                }

                // Celebration Popup Card
                Card(
                    modifier = Modifier
                        .widthIn(min = 240.dp, max = 310.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MonoWhite),
                    border = BorderStroke(1.5.dp, categoryStyle.accent.copy(alpha = 0.65f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            HabitIconBadge(
                                iconName = activeEvent.habitIconName,
                                category = activeEvent.habitCategory,
                                size = 62.dp,
                                iconSize = 30.dp,
                                isSelected = true
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(AccentSuccess)
                                    .border(BorderStroke(2.dp, MonoWhite), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completed",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (activeEvent.isPerfectDay) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = if (activeEvent.isPerfectDay) "Perfect Day! 100%" else "Habit Completed!",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MonoBlack,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = activeEvent.habitTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = categoryStyle.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )

                        if (activeEvent.loggedSummary.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AccentSuccessBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = activeEvent.loggedSummary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentSuccess
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MonoSurfaceVariant)
                                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${activeEvent.completedTodayCount}/${activeEvent.totalTodayCount} today",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MonoBlack
                                )
                            }

                            if (activeEvent.currentStreakDays > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MonoSurfaceVariant)
                                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFF97316),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${activeEvent.currentStreakDays}d streak",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MonoBlack
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Tap anywhere to continue",
                            fontSize = 10.sp,
                            color = MonoGrayMedium
                        )
                    }
                }
            }
        }
    }
}
