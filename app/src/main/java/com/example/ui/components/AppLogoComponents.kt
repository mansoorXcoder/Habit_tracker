package com.example.ui.components

import android.content.Context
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

private object AppIconBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }

    fun put(key: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(key, bitmap) }
    }
}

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
    val fileStamp = remember(customImagePath) {
        if (customImagePath.isNullOrBlank()) null
        else runCatching { File(customImagePath).lastModified() }.getOrDefault(0L)
    }
    val cacheKey = if (customImagePath.isNullOrBlank()) null else "file:$customImagePath:$fileStamp"
    val cachedInitial = remember(cacheKey) { cacheKey?.let { AppIconBitmapCache.get(it) } }

    val bitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = cacheKey) {
        if (cacheKey == null || customImagePath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        AppIconBitmapCache.get(cacheKey)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(customImagePath)
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also { decoded ->
                        AppIconBitmapCache.put(cacheKey, decoded)
                    }
                } else {
                    null
                }
            }.getOrNull()
        }
    }
    return bitmap
}

@Composable
fun rememberAssetAppIconBitmap(assetPath: String?): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = if (assetPath.isNullOrBlank()) null else "asset:$assetPath"
    val cachedInitial = remember(cacheKey) { cacheKey?.let { AppIconBitmapCache.get(it) } }

    val bitmap by produceState<ImageBitmap?>(initialValue = cachedInitial, key1 = cacheKey) {
        if (cacheKey == null || assetPath.isNullOrBlank()) {
            value = null
            return@produceState
        }
        AppIconBitmapCache.get(cacheKey)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodeAssetIconBitmap(context, assetPath)?.also { decoded ->
                AppIconBitmapCache.put(cacheKey, decoded)
            }
        }
    }
    return bitmap
}

private fun decodeAssetIconBitmap(context: Context, assetPath: String): ImageBitmap? {
    return runCatching {
        context.assets.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    }.getOrNull()
}

/**
 * Renders the active HabitFlow logo/icon:
 * - Custom uploaded image, OR
 * - Default HabitFlow launcher emblem, OR
 * - Any icon discovered from `assets/app_icons/` (all 35+ bundled emblems).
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
    val context = LocalContext.current
    val customBitmap = rememberCustomLogoBitmap(config.customImagePath)
    val resolvedId = config.resolvedIconId()
    val assetPath = remember(resolvedId) {
        if (config.isCustomLogo || resolvedId == AppLogoConfig.DEFAULT_ICON_ID) null
        else AppIconCatalog.resolveAssetPath(context, resolvedId)
    }
    val assetBitmap = rememberAssetAppIconBitmap(assetPath)

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(cornerRadius))
            .padding(if (customBitmap != null || resolvedId == AppLogoConfig.DEFAULT_ICON_ID) 4.dp else 6.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            customBitmap != null -> {
                Image(
                    bitmap = customBitmap,
                    contentDescription = "Custom HabitFlow Logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(4.dp)))
                )
            }
            resolvedId == AppLogoConfig.DEFAULT_ICON_ID -> {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "Default HabitFlow Icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape((cornerRadius - 3.dp).coerceAtLeast(4.dp)))
                )
            }
            assetBitmap != null -> {
                Image(
                    bitmap = assetBitmap,
                    contentDescription = AppIconCatalog.formatDisplayLabel(resolvedId),
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(emblemTint),
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = resolveBuiltInLogoRes(config.selectedPreset)),
                    contentDescription = "HabitFlow Logo",
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(emblemTint),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Dedicated App Icon & Logo Customization view inside Settings -> Preferences.
 * Displays ALL available icons dynamically discovered from `assets/app_icons/` (Default + all 35+
 * icons) and updates BOTH the in-app emblem AND the actual Android Home Screen launcher icon.
 */
@Composable
fun AppLogoCustomizationSection(
    config: AppLogoConfig,
    onSelectAppIcon: (String) -> Unit = {},
    onSelectBuiltIn: (BuiltInLogo) -> Unit = {},
    onUploadCustomLogoClick: () -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allIcons = remember(context) { AppIconCatalog.discoverIcons(context) }
    val activeIconId = config.resolvedIconId()
    val activeLabel = remember(config.isCustomLogo, activeIconId) {
        if (config.isCustomLogo) "Custom Uploaded Logo"
        else AppIconCatalog.formatDisplayLabel(activeIconId)
    }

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
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HabitFlowLogoBadge(
                    config = config,
                    size = 84.dp,
                    cornerRadius = 22.dp,
                    containerColor = MonoSurfaceVariant,
                    emblemTint = MonoBlack
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "HabitFlow",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (config.isCustomLogo) {
                        "Custom In-App Logo Active"
                    } else {
                        "Active Home & App Icon: $activeLabel"
                    },
                    fontSize = 12.sp,
                    color = MonoGrayMedium
                )
            }
        }

        // All Available App Icons Grid (Default + all 35+ bundled & newly added icons)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MonoWhite),
            border = BorderStroke(1.dp, MonoBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "App Icons (${allIcons.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Updates both your Android home screen icon and in-app emblem",
                            fontSize = 11.sp,
                            color = MonoGrayMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                val iconRows = remember(allIcons) { allIcons.chunked(4) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_icons_grid")
                ) {
                    iconRows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { option ->
                                val isSelected = !config.isCustomLogo && activeIconId == option.id
                                AppIconOptionTile(
                                    option = option,
                                    isSelected = isSelected,
                                    onClick = { onSelectAppIcon(option.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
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
                    text = "Custom In-App Logo",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Upload your own image (JPG, PNG, WebP, or HEIC · max 10 MB) for your in-app profile badge.",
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

        // Home Screen Launcher Icon Note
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
                    text = "Selecting any bundled icon updates your Android Home Screen launcher icon automatically (your launcher may take a few seconds to refresh). Custom uploaded photos apply inside the app.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = MonoGrayMedium
                )
            }
        }
    }
}

@Composable
private fun AppIconOptionTile(
    option: AppIconOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val assetBitmap = rememberAssetAppIconBitmap(option.assetPath)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable { onClick() }
            .testTag("logo_preset_${option.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) MonoSurfaceVariant else MonoWhite)
                .border(
                    BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MonoBlack else MonoBorder
                    ),
                    RoundedCornerShape(14.dp)
                )
                .padding(if (option.assetPath == null) 4.dp else 9.dp),
            contentAlignment = Alignment.Center
        ) {
            if (option.assetPath == null) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = option.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                )
            } else if (assetBitmap != null) {
                Image(
                    bitmap = assetBitmap,
                    contentDescription = option.label,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(MonoBlack),
                    modifier = Modifier.fillMaxSize()
                )
            }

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
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = option.label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) MonoBlack else MonoGrayMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
