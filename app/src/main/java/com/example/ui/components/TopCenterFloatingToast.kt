package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Minimal, non-blocking top-center floating capsule toast used for all in-app notifications.
 *
 * Design specification:
 * - Positioned at top center just below the top bar without causing layout shifts
 * - Wide, thin, fully rounded capsule shape
 * - Translucent dark grey background with subtle blur (API 31+)
 * - Small, crisp white centered text only — no icons, borders, close buttons, or action buttons
 */
@Composable
fun TopCenterFloatingToast(
    message: String?,
    applyStatusBarPadding: Boolean = true,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(animationSpec = tween(durationMillis = 200)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 220),
                initialOffsetY = { -it / 2 }
            ),
        exit = fadeOut(animationSpec = tween(durationMillis = 180)) +
            slideOutVertically(
                animationSpec = tween(durationMillis = 180),
                targetOffsetY = { -it / 2 }
            ),
        modifier = modifier
            .then(if (applyStatusBarPadding) Modifier.windowInsetsPadding(WindowInsets.statusBars) else Modifier)
            .padding(top = 56.dp, start = 24.dp, end = 24.dp)
    ) {
        val text = message.orEmpty()
        Box(
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .height(IntrinsicSize.Min)
                .widthIn(min = 188.dp, max = 336.dp)
                .clip(CircleShape)
                .testTag("feedback_banner"),
            contentAlignment = Alignment.Center
        ) {
            // Translucent dark grey backdrop with subtle blur on Android 12+ (text remains sharp above)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD4222327))
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(10.dp)
                        } else {
                            Modifier
                        }
                    )
            )
            Text(
                text = text,
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp)
            )
        }
    }
}
