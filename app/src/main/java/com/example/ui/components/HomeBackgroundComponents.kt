package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HideImage
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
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
import com.example.ui.theme.AccentError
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

private object CustomBackgroundBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(4)

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

/**
 * Decodes a custom uploaded background image from internal app storage off the main thread
 * and caches it in memory keyed by path + lastModified so tab switches never re-read from disk.
 */
@Composable
fun rememberCustomBackgroundBitmap(customImagePath: String?): ImageBitmap? {
    val fileStamp = remember(customImagePath) {
        if (customImagePath.isNullOrBlank()) null
        else runCatching { File(customImagePath).lastModified() }.getOrDefault(0L)
    }
    val cacheKey = if (customImagePath.isNullOrBlank()) null else "$customImagePath:$fileStamp"
    val cachedInitial = remember(cacheKey) { cacheKey?.let { CustomBackgroundBitmapCache.get(it) } }

    val bitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = cacheKey) {
        if (cacheKey == null || customImagePath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        CustomBackgroundBitmapCache.get(cacheKey)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(customImagePath)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also { decoded ->
                        CustomBackgroundBitmapCache.put(cacheKey, decoded)
                    }
                } else {
                    null
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * Full-bleed immersive Home screen background image with real-time opacity and seamless
 * gradient blending into [blendColor]. Foreground UI sits in sibling layers and never inherits
 * this backdrop's opacity.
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

    val opacity = safeConfig.imageOpacity
    val g = safeConfig.gradientIntensity

    // Real-time responsive vertical gradient scrim:
    // At 0% intensity -> vivid top/mid with a gentle bottom dissolve so there is never a hard edge.
    // At 100% intensity -> strong atmospheric veil matching blendColor.
    val topVeilAlpha = (0.04f + 0.70f * g).coerceIn(0f, 0.84f)
    val midUpperAlpha = (0.06f + 0.72f * g).coerceIn(0f, 0.86f)
    val midLowerAlpha = (0.28f + 0.66f * g).coerceIn(0.28f, 0.95f)
    val nearBottomAlpha = (0.72f + 0.28f * g).coerceIn(0.72f, 1.0f)

    Box(modifier = modifier.background(blendColor)) {
        if (opacity > 0.005f) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = opacity,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (builtInRes != null) {
                Image(
                    painter = painterResource(id = builtInRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = opacity,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if ((customBitmap != null || builtInRes != null) && opacity > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to blendColor.copy(alpha = topVeilAlpha),
                            0.30f to blendColor.copy(alpha = midUpperAlpha),
                            0.62f to blendColor.copy(alpha = midLowerAlpha),
                            0.84f to blendColor.copy(alpha = nearBottomAlpha),
                            1.00f to blendColor
                        )
                    )
            )
        }
    }
}

/**
 * Theme-aware text halo shadow ensuring crisp legibility in both Light and Dark Mode
 * over any custom or built-in Home background image.
 */
@Composable
fun readableHeroTextShadow(): Shadow = Shadow(
    color = MonoBackgroundLight.copy(alpha = 0.90f),
    offset = Offset(0f, 1f),
    blurRadius = 12f
)

/**
 * Dedicated Background Customization panel with real-time live preview, built-in backgrounds,
 * custom JPG/PNG/WebP image upload/replace, remove/reset actions, and smooth Opacity & Gradient sliders.
 */
@Composable
fun HomeBackgroundCustomizationSection(
    config: HomeBackgroundConfig,
    userName: String,
    onSelectBuiltIn: (BuiltInBackground) -> Unit,
    onUploadCustomImageClick: () -> Unit,
    onOpacityChange: (Float) -> Unit,
    onGradientIntensityChange: (Float) -> Unit,
    onSliderFinished: () -> Unit = {},
    onRemoveBackground: () -> Unit = {},
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeConfig = config.coerced()
    val customBitmap = rememberCustomBackgroundBitmap(safeConfig.customImagePath)
    val previewShadow = readableHeroTextShadow()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("background_customization_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Seamless Preview Card (demonstrates that foreground cards/text remain 100% opaque)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("background_live_preview"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoBackgroundLight),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                if (safeConfig.hasImage) {
                    HomeBackgroundBackdrop(
                        config = safeConfig,
                        blendColor = MonoBackgroundLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .align(Alignment.TopCenter)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Matches updated Home top bar (empty left, streak + settings on right)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MonoWhite.copy(alpha = 0.88f))
                                .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = when {
                                    safeConfig.isCustomImage -> "Custom Photo"
                                    safeConfig.selectedPreset == BuiltInBackground.NONE -> "No Background"
                                    else -> safeConfig.selectedPreset.label
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MonoWhite.copy(alpha = 0.90f))
                                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 7.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MonoBlack,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "7d",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MonoWhite.copy(alpha = 0.90f))
                                    .border(BorderStroke(1.dp, MonoBorder), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = MonoBlack,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = "Good Morning,",
                            style = TextStyle(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack.copy(alpha = 0.78f),
                                shadow = if (safeConfig.hasImage) previewShadow else null
                            )
                        )
                        Text(
                            text = userName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MonoBlack,
                                shadow = if (safeConfig.hasImage) previewShadow else null
                            )
                        )
                    }

                    // Mini opaque foreground card showing text & cards are never dimmed by background opacity
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MonoWhite)
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today's Progress",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Text(
                            text = "Foreground stays crisp",
                            fontSize = 10.sp,
                            color = MonoGrayMedium
                        )
                    }
                }
            }
        }

        // Custom Upload & Action Buttons Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Custom Background Image",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Upload a photo from your device (JPG, PNG, WebP, or HEIC · max 10 MB)",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )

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
                                .size(38.dp)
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
                                text = "Optimized & saved locally on device",
                                fontSize = 10.sp,
                                color = MonoGrayMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onUploadCustomImageClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_custom_background_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        tint = MonoWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (safeConfig.isCustomImage) "Replace Custom Image" else "Upload Custom Image",
                        color = MonoWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRemoveBackground,
                        enabled = safeConfig.hasImage,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remove_background_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = if (safeConfig.hasImage) AccentError else MonoGrayLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Remove",
                            color = if (safeConfig.hasImage) AccentError else MonoGrayLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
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
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset Default",
                            color = MonoBlack,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Built-in Backdrops Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Built-in Backgrounds",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(10.dp))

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
                                .width(84.dp)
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
                                        imageVector = Icons.Default.HideImage,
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
            }
        }

        // Opacity & Gradient Intensity Sliders Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Blend & Opacity",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Adjusts only the background layer — cards, text, and icons stay 100% opaque.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )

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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                }
                Slider(
                    value = safeConfig.imageOpacity,
                    onValueChange = onOpacityChange,
                    onValueChangeFinished = onSliderFinished,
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

                Spacer(modifier = Modifier.height(8.dp))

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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                }
                Slider(
                    value = safeConfig.gradientIntensity,
                    onValueChange = onGradientIntensityChange,
                    onValueChangeFinished = onSliderFinished,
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
    }
}
