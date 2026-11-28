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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLogoConfig
import com.example.data.model.BuiltInLogo
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@DrawableRes
fun resolveBuiltInLogoRes(preset: BuiltInLogo): Int = when (preset) {
    BuiltInLogo.HEARTBEAT -> R.drawable.img_logo_heartbeat
    BuiltInLogo.WINGS -> R.drawable.img_logo_wings
    BuiltInLogo.LEAF -> R.drawable.img_logo_leaf
    BuiltInLogo.HOPE -> R.drawable.img_logo_hope
    BuiltInLogo.CREST -> R.drawable.img_logo_crest
    BuiltInLogo.KATANAS -> R.drawable.img_logo_katanas
}

@Composable
fun rememberCustomLogoBitmap(customImagePath: String?): ImageBitmap? {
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
 * Renders the active HabitFlow logo (either a user-uploaded custom image or one of the
 * high-resolution bundled monochrome emblems from the `log` folder) with preserved aspect ratio
 * (`ContentScale.Fit`) and crisp contrast in both Light and Dark Mode.
 */
@Composable
fun HabitFlowLogoBadge(
    config: AppLogoConfig,
    size: Dp = 52.dp,
    cornerRadius: Dp = 14.dp,
    containerColor: Color = MonoSurfaceVariant,
    emblemTint: Color = MonoBlack,
    modifier: Modifier = Modifier
) {
    val customBitmap = rememberCustomLogoBitmap(config.customImagePath)
    val builtInRes = resolveBuiltInLogoRes(config.selectedPreset)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(cornerRadius))
            .padding(if (customBitmap != null) 4.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Custom HabitFlow Logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(4.dp)))
            )
        } else {
            Image(
                painter = painterResource(id = builtInRes),
                contentDescription = "HabitFlow Logo",
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(emblemTint),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Dedicated App Logo Customization view inside Settings -> Preferences.
 * Supports bundled `log` folder emblems, custom JPG/PNG/WebP uploads with instant preview,
 * replace, and reset to default.
 */
@Composable
fun AppLogoCustomizationSection(
    config: AppLogoConfig,
    onSelectBuiltIn: (BuiltInLogo) -> Unit,
    onUploadCustomLogoClick: () -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_logo_customization_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Preview Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_logo_live_preview"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HabitFlowLogoBadge(
                    config = config,
                    size = 88.dp,
                    cornerRadius = 22.dp,
                    containerColor = MonoSurfaceVariant,
                    emblemTint = MonoBlack
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "HabitFlow",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (config.isCustomLogo) {
                        "Custom Uploaded Logo Active"
                    } else {
                        "Active Emblem: ${config.selectedPreset.label}"
                    },
                    fontSize = 12.sp,
                    color = MonoGrayMedium
                )
            }
        }

        // Upload / Replace & Reset Actions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Custom Logo Image",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Upload your own emblem (JPG, PNG, or WebP · max 10 MB). Aspect ratio is preserved automatically.",
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = MonoGrayMedium
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onUploadCustomLogoClick,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("upload_custom_logo_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MonoBlack),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MonoWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (config.isCustomLogo) "Replace Logo" else "Upload Logo",
                            color = MonoWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = onResetDefault,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_logo_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 11.dp)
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
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Bundled Emblems from `log` folder
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Built-in Emblems",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "High-resolution monochrome emblems adapted for Light & Dark Mode",
                    fontSize = 11.sp,
                    color = MonoGrayMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(BuiltInLogo.entries) { preset ->
                        val isSelected = !config.isCustomLogo && config.selectedPreset == preset
                        val resId = resolveBuiltInLogoRes(preset)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clickable { onSelectBuiltIn(preset) }
                                .testTag("logo_preset_${preset.id.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) MonoSurfaceVariant else MonoWhite)
                                    .border(
                                        BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MonoBlack else MonoBorder
                                        ),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = resId),
                                    contentDescription = preset.label,
                                    contentScale = ContentScale.Fit,
                                    colorFilter = ColorFilter.tint(MonoBlack),
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MonoBlack),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = MonoWhite,
                                            modifier = Modifier.size(10.dp)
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

        // Honest Android Platform Limitation Note
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MonoSurfaceVariant),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MonoGrayMedium,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Your chosen logo updates the HabitFlow emblem displayed inside the app. Android does not permit apps to dynamically replace their installed home-screen launcher icon with arbitrary uploaded images.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MonoGrayMedium
                )
            }
        }
    }
}
