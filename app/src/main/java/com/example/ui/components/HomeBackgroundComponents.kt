package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BuiltInBackground
import com.example.data.model.HomeBackgroundConfig
import com.example.ui.theme.MonoBackgroundLight
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@DrawableRes
fun resolveBuiltInBackgroundRes(preset: BuiltInBackground): Int? = when (preset) {
    BuiltInBackground.MISTY_PEAKS -> R.drawable.img_bg_misty_peaks
    BuiltInBackground.ZEN_OCEAN -> R.drawable.img_bg_zen_ocean
    BuiltInBackground.ARCHITECTURAL_LIGHT -> R.drawable.img_bg_architectural_light
    BuiltInBackground.BOTANICAL_MIST -> R.drawable.img_bg_botanical_mist
    BuiltInBackground.NONE -> null
}

/**
 * Decodes a custom uploaded background image from internal app storage off the main thread.
 */
@Composable
fun rememberCustomBackgroundBitmap(customImagePath: String?): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = customImagePath) {
        value = if (customImagePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(customImagePath)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    } else {
                        null
                    }
                }.getOrNull()
            }
        }
    }
    return bitmap
}

/**
 * Full-bleed immersive Home screen background image with a seamless vertical gradient
 * that melts imperceptibly into [blendColor] without any visible edge or image border.
 */
@Composable
fun HomeBackgroundBackdrop(
    config: HomeBackgroundConfig,
    blendColor: Color = MonoBackgroundLight,
    modifier: Modifier = Modifier
) {
    val safeConfig = config.coerced()
    val customBitmap = rememberCustomBackgroundBitmap(safeConfig.customImagePath)
    val builtInRes = resolveBuiltInBackgroundRes(safeConfig.selectedPreset)

    val g = safeConfig.gradientIntensity
    val topVeilAlpha = (0.28f + 0.44f * g).coerceIn(0.34f, 0.86f)
    val midUpperAlpha = (0.20f + 0.44f * g).coerceIn(0.28f, 0.82f)
    val midLowerAlpha = (0.56f + 0.36f * g).coerceIn(0.64f, 0.96f)
    val nearBottomAlpha = (0.90f + 0.10f * g).coerceIn(0.92f, 1.0f)

    Box(modifier = modifier.background(blendColor)) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = safeConfig.imageOpacity,
                modifier = Modifier.fillMaxSize()
            )
        } else if (builtInRes != null) {
            Image(
                painter = painterResource(id = builtInRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = safeConfig.imageOpacity,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (customBitmap != null || builtInRes != null) {
            // Seamless multi-stop gradient: ensures text readability at top and 100% seamless merge at bottom
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to blendColor.copy(alpha = topVeilAlpha),
                            0.26f to blendColor.copy(alpha = midUpperAlpha),
                            0.58f to blendColor.copy(alpha = midLowerAlpha),
                            0.84f to blendColor.copy(alpha = nearBottomAlpha),
                            1.00f to blendColor
                        )
                    )
            )
        }
    }
}

/**
 * Reusable text halo shadow ensuring crisp dark typography legibility over any light or dark background image.
 */
fun readableHeroTextShadow(): Shadow = Shadow(
    color = MonoWhite.copy(alpha = 0.88f),
    offset = Offset(0f, 1f),
    blurRadius = 10f
)

/**
 * Background Customization UI embedded inside Appearance Settings.
 * Allows selecting built-in backgrounds, uploading custom photos via Android Photo Picker,
 * adjusting image opacity and gradient intensity with live preview, and resetting to default.
 */
@Composable
fun HomeBackgroundCustomizationSection(
    config: HomeBackgroundConfig,
    userName: String,
    onSelectBuiltIn: (BuiltInBackground) -> Unit,
    onUploadCustomImageClick: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onGradientIntensityChange: (Float) -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeConfig = config.coerced()
    val customBitmap = rememberCustomBackgroundBitmap(safeConfig.customImagePath)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("background_customization_section")
    ) {
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            thickness = 1.dp,
            color = MonoBorder
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = "Background Customization",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Choose a Home backdrop, upload your own photo, or tune its blend",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Seamless Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(16.dp))
                .testTag("background_live_preview")
        ) {
            HomeBackgroundBackdrop(
                config = safeConfig,
                blendColor = MonoBackgroundLight,
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MonoBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_launcher_foreground),
                                contentDescription = null,
                                tint = MonoWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HabitFlow",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MonoBlack,
                                shadow = readableHeroTextShadow()
                            )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MonoWhite.copy(alpha = 0.86f))
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (safeConfig.isCustomImage) "Custom Photo" else safeConfig.selectedPreset.label,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoBlack
                        )
                    }
                }

                Column {
                    Text(
                        text = "Good Morning,",
                        style = TextStyle(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoBlack.copy(alpha = 0.72f),
                            shadow = readableHeroTextShadow()
                        )
                    )
                    Text(
                        text = userName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MonoBlack,
                            shadow = readableHeroTextShadow()
                        )
                    )
                    Text(
                        text = "Small daily habits build unstoppable momentum.",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 10.sp,
                            color = MonoBlack.copy(alpha = 0.75f),
                            shadow = readableHeroTextShadow()
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Built-in Backgrounds",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MonoBlack
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(BuiltInBackground.entries) { preset ->
                val isSelected = !safeConfig.isCustomImage && safeConfig.selectedPreset == preset
                val drawableRes = resolveBuiltInBackgroundRes(preset)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(86.dp)
                        .clickable { onSelectBuiltIn(preset) }
                        .testTag("bg_preset_${preset.id.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MonoSurfaceVariant)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MonoBlack else MonoBorder
                                ),
                                RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (drawableRes != null) {
                            Image(
                                painter = painterResource(id = drawableRes),
                                contentDescription = preset.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = preset.label,
                                tint = MonoGrayLight,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(5.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(MonoBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MonoWhite,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(5.dp))

                    Text(
                        text = preset.label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MonoBlack else MonoGrayMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        if (safeConfig.isCustomImage && customBitmap != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceVariant)
                    .border(BorderStroke(1.dp, MonoBlack), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = "Custom background thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Image Active",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Text(
                        text = "Saved locally and blended seamlessly on Home",
                        fontSize = 10.sp,
                        color = MonoGrayMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUploadCustomImageClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_custom_background_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MonoBlack),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AddPhotoAlternate,
                    contentDescription = null,
                    tint = MonoBlack,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Upload Image",
                    color = MonoBlack,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }

            OutlinedButton(
                onClick = onResetDefault,
                modifier = Modifier
                    .weight(1f)
                    .testTag("reset_background_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MonoBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MonoBlack,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Reset Default",
                    color = MonoBlack,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Image Opacity Control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Image Opacity",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoBlack
            )
            Text(
                text = "${(safeConfig.imageOpacity * 100f).roundToInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )
        }
        Slider(
            value = safeConfig.imageOpacity,
            onValueChange = onOpacityChange,
            valueRange = HomeBackgroundConfig.MIN_OPACITY..HomeBackgroundConfig.MAX_OPACITY,
            enabled = safeConfig.hasImage,
            colors = SliderDefaults.colors(
                thumbColor = MonoBlack,
                activeTrackColor = MonoBlack,
                inactiveTrackColor = MonoBorder,
                disabledThumbColor = MonoGrayLight,
                disabledActiveTrackColor = MonoBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("background_opacity_slider")
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Gradient Intensity Control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Gradient Intensity",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoBlack
            )
            Text(
                text = "${(safeConfig.gradientIntensity * 100f).roundToInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MonoBlack
            )
        }
        Slider(
            value = safeConfig.gradientIntensity,
            onValueChange = onGradientIntensityChange,
            valueRange = HomeBackgroundConfig.MIN_GRADIENT..HomeBackgroundConfig.MAX_GRADIENT,
            enabled = safeConfig.hasImage,
            colors = SliderDefaults.colors(
                thumbColor = MonoBlack,
                activeTrackColor = MonoBlack,
                inactiveTrackColor = MonoBorder,
                disabledThumbColor = MonoGrayLight,
                disabledActiveTrackColor = MonoBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("background_gradient_slider")
        )
    }
}
