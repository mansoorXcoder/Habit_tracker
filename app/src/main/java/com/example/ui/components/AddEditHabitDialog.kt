package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogType
import java.util.Date
import com.example.ui.theme.AccentError
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitBottomSheet(
    habitToEdit: HabitEntity?,
    availableCategories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        title: String,
        subtitle: String,
        category: String,
        iconName: String,
        goalDuration: String,
        frequency: String,
        reminderTime: String,
        reminderEnabled: Boolean,
        logType: String,
        targetValue: Int,
        effectiveStartDate: String
    ) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    var title by remember { mutableStateOf(habitToEdit?.title ?: "") }
    var subtitle by remember { mutableStateOf(habitToEdit?.subtitle ?: "") }
    var category by remember { mutableStateOf(habitToEdit?.category ?: "Productivity") }
    var iconName by remember { mutableStateOf(habitToEdit?.iconName ?: "code") }
    var selectedLogType by remember {
        mutableStateOf(habitToEdit?.resolvedLogType() ?: HabitLogType.CHECK)
    }
    var targetValueText by remember {
        mutableStateOf(
            if (habitToEdit != null && habitToEdit.resolvedLogType().isQuantitative) {
                habitToEdit.resolvedTargetValue().toString()
            } else {
                selectedLogType.defaultTarget.toString()
            }
        )
    }
    var targetValidationError by remember { mutableStateOf<String?>(null) }
    var goalDuration by remember { mutableStateOf(habitToEdit?.goalDuration ?: "30 min") }
    var frequency by remember { mutableStateOf(habitToEdit?.frequency ?: "Daily") }
    var isCustomFrequency by remember {
        mutableStateOf(habitToEdit?.frequency?.startsWith("Custom:", ignoreCase = true) == true)
    }
    var customSelectedDays by remember {
        mutableStateOf(
            if (habitToEdit?.frequency?.startsWith("Custom:", ignoreCase = true) == true) {
                HabitLifecycle.parseCustomFrequencyDays(habitToEdit.frequency)
            } else {
                setOf("Mon", "Wed", "Fri")
            }
        )
    }
    val todayDateStr = remember { HabitLifecycle.formatDate(Date()) }
    var effectiveStartDate by remember {
        mutableStateOf(
            habitToEdit?.let { HabitLifecycle.resolveEffectiveStartDate(it) } ?: todayDateStr
        )
    }
    var reminderTime by remember { mutableStateOf(habitToEdit?.reminderTime ?: "9:00 AM") }
    var reminderEnabled by remember { mutableStateOf(habitToEdit?.reminderEnabled ?: true) }

    // Dialog state for Time Picker
    var showTimePickerDialog by remember { mutableStateOf(false) }

    // Initialize icon group to match the habit's existing icon or category
    var selectedIconGroupIndex by remember {
        val initialIdx = if (habitToEdit != null) {
            HabitIcons.getGroupIndexForIcon(habitToEdit.iconName)
        } else {
            HabitIcons.getGroupIndexForCategory(category)
        }
        mutableIntStateOf(initialIdx)
    }

    val categoryNames = if (availableCategories.isNotEmpty()) {
        availableCategories.map { it.name }.distinct()
    } else {
        listOf(
            "Productivity",
            "Health",
            "Learning",
            "Lifestyle",
            "Fitness",
            "Mindfulness",
            "Entertainment",
            "Spiritual"
        )
    }

    if (category !in categoryNames && categoryNames.isNotEmpty()) {
        category = categoryNames.first()
    }

    val activeCategoryStyle = HabitIcons.getCategoryColorStyle(category, IsDarkTheme)
    val activeLogTypeStyle = HabitIcons.getLogTypeColorStyle(selectedLogType, IsDarkTheme)

    val frequencies = listOf("Daily", "Weekdays", "Weekends", "Custom")
    val durationPresets = listOf("5 min", "10 min", "15 min", "20 min", "30 min", "45 min", "60 min")

    // Contextual duration suggestions based on habit title
    val contextualSuggestions = remember(title) {
        val lower = title.lowercase()
        when {
            "run" in lower || "jog" in lower -> listOf("20 min", "30 min", "45 min")
            "read" in lower || "book" in lower -> listOf("15 min", "30 min", "1 hour")
            "code" in lower || "study" in lower -> listOf("45 min", "1 hour", "2 hours")
            "water" in lower || "drink" in lower -> listOf("8 glasses", "2 liters", "1 gallon")
            "meditat" in lower || "breath" in lower -> listOf("5 min", "10 min", "15 min")
            "workout" in lower || "gym" in lower -> listOf("30 min", "45 min", "1 hour")
            else -> emptyList()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MonoWhite,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (habitToEdit == null) "New Habit" else "Edit Habit",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoBlack
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_sheet_button")) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = MonoBlack)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Habit Name
            Text(text = "Habit Name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("e.g. Morning Run, Read Books, Code", color = MonoGrayMedium) },
                modifier = Modifier.fillMaxWidth().testTag("habit_title_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeCategoryStyle.accent,
                    unfocusedBorderColor = MonoBorder,
                    focusedTextColor = MonoBlack,
                    unfocusedTextColor = MonoBlack,
                    cursorColor = activeCategoryStyle.accent,
                    focusedContainerColor = MonoWhite,
                    unfocusedContainerColor = MonoWhite
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Motivation Note / Subtitle
            Text(text = "Motivation Note / Subtitle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                placeholder = { Text("e.g. Build something every day", color = MonoGrayMedium) },
                modifier = Modifier.fillMaxWidth().testTag("habit_subtitle_input"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeCategoryStyle.accent,
                    unfocusedBorderColor = MonoBorder,
                    focusedTextColor = MonoBlack,
                    unfocusedTextColor = MonoBlack,
                    cursorColor = activeCategoryStyle.accent,
                    focusedContainerColor = MonoWhite,
                    unfocusedContainerColor = MonoWhite
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selection (Colorful category icons, including Entertainment & Spiritual)
            Text(text = "Category", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categoryNames) { cat ->
                    val isSelected = cat.equals(category, ignoreCase = true)
                    val catStyle = HabitIcons.getCategoryColorStyle(cat, IsDarkTheme)
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) catStyle.accent else catStyle.containerBg,
                        animationSpec = tween(200),
                        label = "cat_chip_bg"
                    )
                    val chipText by animateColorAsState(
                        targetValue = if (isSelected) catStyle.onAccent else catStyle.accent,
                        animationSpec = tween(200),
                        label = "cat_chip_text"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) catStyle.accent else catStyle.border,
                        animationSpec = tween(200),
                        label = "cat_chip_border"
                    )
                    val chipScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "cat_chip_scale"
                    )

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = chipScale
                                scaleY = chipScale
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(chipBg)
                            .border(BorderStroke(if (isSelected) 1.5.dp else 1.dp, chipBorder), RoundedCornerShape(16.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                category = cat
                                selectedIconGroupIndex = HabitIcons.getGroupIndexForCategory(cat)
                                if (habitToEdit == null) {
                                    iconName = HabitIcons.getDefaultIconForCategory(cat)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("category_chip_${cat.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = HabitIcons.getCategoryIcon(cat),
                            contentDescription = null,
                            tint = chipText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = chipText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Interactive Colorful Icon Picker
            Text(text = "Icon", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
            Spacer(modifier = Modifier.height(8.dp))

            // Live Selected Icon Preview Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(activeCategoryStyle.containerBg.copy(alpha = 0.65f))
                    .border(BorderStroke(1.dp, activeCategoryStyle.border), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HabitIconBadge(
                    iconName = iconName,
                    category = category,
                    size = 48.dp,
                    iconSize = 24.dp,
                    isRoundedRect = true,
                    isSelected = true
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = HabitIcons.getIconDisplayLabel(iconName),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Text(
                        text = "Selected icon · $category theme",
                        fontSize = 11.sp,
                        color = MonoGrayMedium
                    )
                }
                CategoryTagPill(category = category)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Colorful Icon Group selector tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HabitIcons.iconGroups.indices.toList()) { index ->
                    val group = HabitIcons.iconGroups[index]
                    val isSelected = index == selectedIconGroupIndex
                    val grpStyle = HabitIcons.getCategoryColorStyle(group.categoryName, IsDarkTheme)
                    val tabBg by animateColorAsState(
                        targetValue = if (isSelected) grpStyle.accent else MonoSurfaceVariant,
                        animationSpec = tween(180),
                        label = "icon_tab_bg"
                    )
                    val tabFg by animateColorAsState(
                        targetValue = if (isSelected) grpStyle.onAccent else grpStyle.accent,
                        animationSpec = tween(180),
                        label = "icon_tab_fg"
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(tabBg)
                            .border(
                                BorderStroke(1.dp, if (isSelected) grpStyle.accent else MonoBorder),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIconGroupIndex = index
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("icon_group_tab_${group.categoryName.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = HabitIcons.getCategoryIcon(group.categoryName),
                            contentDescription = null,
                            tint = tabFg,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = group.categoryName,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) grpStyle.onAccent else MonoBlack
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive 4x2 Colorful Icon Grid for the active category group
            val activeGroup = HabitIcons.iconGroups[selectedIconGroupIndex]
            val activeGroupStyle = HabitIcons.getCategoryColorStyle(activeGroup.categoryName, IsDarkTheme)
            val iconRows = activeGroup.iconKeys.chunked(4)

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                iconRows.forEach { rowIcons ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowIcons.forEach { iconKey ->
                            val isSelected = iconKey == iconName
                            val tileScale by animateFloatAsState(
                                targetValue = if (isSelected) 1.06f else 1.0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "icon_tile_scale"
                            )
                            val tileBg by animateColorAsState(
                                targetValue = if (isSelected) activeGroupStyle.accent else activeGroupStyle.containerBg,
                                animationSpec = tween(200),
                                label = "icon_tile_bg"
                            )
                            val tileTint by animateColorAsState(
                                targetValue = if (isSelected) activeGroupStyle.onAccent else activeGroupStyle.accent,
                                animationSpec = tween(200),
                                label = "icon_tile_tint"
                            )
                            val tileBorder by animateColorAsState(
                                targetValue = if (isSelected) activeGroupStyle.accent else activeGroupStyle.border,
                                animationSpec = tween(200),
                                label = "icon_tile_border"
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        scaleX = tileScale
                                        scaleY = tileScale
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) {
                                            Brush.linearGradient(
                                                listOf(tileBg, activeGroupStyle.accentSecondary)
                                            )
                                        } else {
                                            Brush.linearGradient(listOf(tileBg, tileBg))
                                        }
                                    )
                                    .border(
                                        BorderStroke(if (isSelected) 2.dp else 1.dp, tileBorder),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        iconName = iconKey
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                                    .testTag("icon_option_$iconKey"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Box(
                                        modifier = Modifier.size(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = HabitIcons.getIconVector(iconKey),
                                            contentDescription = HabitIcons.getIconDisplayLabel(iconKey),
                                            modifier = Modifier.size(23.dp),
                                            tint = tileTint
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(MonoWhite)
                                                .border(BorderStroke(1.dp, activeGroupStyle.accent), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = activeGroupStyle.accent,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = HabitIcons.getIconDisplayLabel(iconKey),
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) activeGroupStyle.onAccent else MonoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Log Type Collection (Check-off + Minutes, Points, Chapters, Done / Missed, Ideas, Problems)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Log Type", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
                Text(
                    text = selectedLogType.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeLogTypeStyle.accent
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(HabitLogType.entries) { type ->
                    val isSelected = type == selectedLogType
                    val style = HabitIcons.getLogTypeColorStyle(type, IsDarkTheme)
                    val bg by animateColorAsState(
                        targetValue = if (isSelected) style.accent else style.containerBg,
                        animationSpec = tween(180),
                        label = "log_type_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (isSelected) style.onAccent else style.accent,
                        animationSpec = tween(180),
                        label = "log_type_fg"
                    )
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "log_type_scale"
                    )

                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(bg)
                            .border(
                                BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) style.accent else style.border),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLogType = type
                                targetValidationError = null
                                if (type.isQuantitative) {
                                    val defaultVal = type.defaultTarget
                                    targetValueText = defaultVal.toString()
                                    goalDuration = type.formatTargetGoal(defaultVal)
                                } else if (type == HabitLogType.DONE_MISSED) {
                                    goalDuration = "Done / Missed"
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("log_type_chip_${type.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = HabitIcons.getLogTypeIcon(type),
                            contentDescription = type.label,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = type.label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fg
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Goal Target / Goal Duration (tailored to selected Log Type)
            if (selectedLogType.isQuantitative) {
                Text(
                    text = "Daily Target (${selectedLogType.label})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoBlack
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    selectedLogType.targetPresets.forEach { preset ->
                        val isPresetSelected = targetValueText.toIntOrNull() == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isPresetSelected) activeLogTypeStyle.accent else activeLogTypeStyle.containerBg)
                                .border(
                                    BorderStroke(1.dp, if (isPresetSelected) activeLogTypeStyle.accent else activeLogTypeStyle.border),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    targetValueText = preset.toString()
                                    goalDuration = selectedLogType.formatTargetGoal(preset)
                                    targetValidationError = null
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("target_preset_$preset")
                        ) {
                            Text(
                                text = selectedLogType.formatValue(preset),
                                fontSize = 11.sp,
                                fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isPresetSelected) activeLogTypeStyle.onAccent else activeLogTypeStyle.accent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = targetValueText,
                    onValueChange = { raw ->
                        if (raw.length <= 5 && raw.all { it.isDigit() }) {
                            targetValueText = raw
                            targetValidationError = null
                            raw.toIntOrNull()?.takeIf { it > 0 }?.let { valid ->
                                goalDuration = selectedLogType.formatTargetGoal(valid)
                            }
                        }
                    },
                    placeholder = { Text("e.g. ${selectedLogType.defaultTarget}", color = MonoGrayMedium) },
                    suffix = { Text(selectedLogType.unitPlural, color = MonoGrayMedium, fontSize = 12.sp) },
                    isError = targetValidationError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_target_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeLogTypeStyle.accent,
                        unfocusedBorderColor = MonoBorder,
                        focusedTextColor = MonoBlack,
                        unfocusedTextColor = MonoBlack,
                        cursorColor = activeLogTypeStyle.accent,
                        focusedContainerColor = MonoWhite,
                        unfocusedContainerColor = MonoWhite
                    )
                )

                if (targetValidationError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = targetValidationError!!,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AccentError
                    )
                }
            } else {
                // Goal Duration & Smart Suggestions for Check-off / Done-Missed
                Text(text = "Goal Note / Duration", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
                Spacer(modifier = Modifier.height(6.dp))

                if (contextualSuggestions.isNotEmpty() && selectedLogType == HabitLogType.CHECK) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        contextualSuggestions.forEach { suggestion ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(activeCategoryStyle.containerBg)
                                    .border(BorderStroke(1.dp, activeCategoryStyle.border), RoundedCornerShape(10.dp))
                                    .clickable { goalDuration = suggestion }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "★ $suggestion",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = activeCategoryStyle.accent
                                )
                            }
                        }
                    }
                }

                if (selectedLogType == HabitLogType.CHECK) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(durationPresets) { preset ->
                            val isSelected = preset == goalDuration
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) MonoBlack else MonoWhite)
                                    .border(BorderStroke(1.dp, if (isSelected) MonoBlack else MonoBorder), RoundedCornerShape(10.dp))
                                    .clickable { goalDuration = preset }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MonoWhite else MonoBlack
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                OutlinedTextField(
                    value = goalDuration,
                    onValueChange = { goalDuration = it },
                    placeholder = {
                        Text(
                            if (selectedLogType == HabitLogType.DONE_MISSED) "e.g. Done / Missed daily check"
                            else "e.g. 30 minutes, 1 hour, 8 glasses",
                            color = MonoGrayMedium
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeCategoryStyle.accent,
                        unfocusedBorderColor = MonoBorder,
                        focusedTextColor = MonoBlack,
                        unfocusedTextColor = MonoBlack,
                        cursorColor = activeCategoryStyle.accent,
                        focusedContainerColor = MonoWhite,
                        unfocusedContainerColor = MonoWhite
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Frequency
            Text(text = "Frequency", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MonoSurfaceVariant)
                    .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                frequencies.forEach { freq ->
                    val isSelected = if (freq == "Custom") isCustomFrequency else (!isCustomFrequency && freq == frequency)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) MonoBlack else Color.Transparent)
                            .clickable {
                                if (freq == "Custom") {
                                    isCustomFrequency = true
                                    frequency = HabitLifecycle.buildCustomFrequency(customSelectedDays)
                                } else {
                                    isCustomFrequency = false
                                    frequency = freq
                                }
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = freq,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MonoWhite else MonoBlack
                        )
                    }
                }
            }

            if (isCustomFrequency) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HabitLifecycle.WEEKDAY_CODES.forEach { dayCode ->
                        val active = dayCode in customSelectedDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) MonoBlack else MonoSurfaceVariant)
                                .border(
                                    BorderStroke(1.dp, if (active) MonoBlack else MonoBorder),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    val updated = if (active && customSelectedDays.size > 1) {
                                        customSelectedDays - dayCode
                                    } else {
                                        customSelectedDays + dayCode
                                    }
                                    customSelectedDays = updated
                                    frequency = HabitLifecycle.buildCustomFrequency(updated)
                                }
                                .padding(vertical = 8.dp)
                                .testTag("custom_day_${dayCode.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayCode.take(2),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MonoWhite else MonoBlack
                            )
                        }
                    }
                }
            }

            // Effective Start Date (for new habits so future start dates never pollute past or today stats)
            if (habitToEdit == null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(text = "Start Date", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MonoBlack)
                Spacer(modifier = Modifier.height(6.dp))
                val tomorrowDateStr = remember(todayDateStr) { HabitLifecycle.addDays(todayDateStr, 1) }
                val nextWeekDateStr = remember(todayDateStr) { HabitLifecycle.addDays(todayDateStr, 7) }
                val startOptions = listOf(
                    "Today" to todayDateStr,
                    "Tomorrow" to tomorrowDateStr,
                    "In 7 Days" to nextWeekDateStr
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MonoSurfaceVariant)
                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    startOptions.forEach { (label, dateVal) ->
                        val isSelected = effectiveStartDate == dateVal
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MonoBlack else Color.Transparent)
                                .clickable { effectiveStartDate = dateVal }
                                .padding(vertical = 6.dp)
                                .testTag("start_date_${label.lowercase().replace(" ", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MonoWhite else MonoBlack
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Daily Reminder Settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MonoSurfaceVariant),
                border = BorderStroke(1.dp, MonoBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { showTimePickerDialog = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = activeCategoryStyle.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Daily Reminder",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = reminderTime,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MonoBlack
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(imageVector = Icons.Default.Edit, contentDescription = "Change time", tint = MonoGrayMedium, modifier = Modifier.size(12.dp))
                            }
                        }
                    }

                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MonoWhite,
                            checkedTrackColor = MonoBlack,
                            uncheckedThumbColor = MonoGrayLight,
                            uncheckedTrackColor = MonoBorder
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    val parsedTarget = if (selectedLogType.isQuantitative) {
                        val candidate = targetValueText.trim().toIntOrNull()
                        if (candidate == null) {
                            targetValidationError = "Please enter a valid target (${HabitLogType.MIN_TARGET_VALUE}–${HabitLogType.MAX_TARGET_VALUE})."
                            return@Button
                        }
                        val validRes = HabitLogType.validateTarget(selectedLogType, candidate)
                        if (validRes.isFailure) {
                            targetValidationError = validRes.exceptionOrNull()?.message ?: "Invalid target."
                            return@Button
                        }
                        validRes.getOrThrow()
                    } else {
                        1
                    }
                    val finalGoal = if (selectedLogType.isQuantitative) {
                        selectedLogType.formatTargetGoal(parsedTarget)
                    } else {
                        goalDuration.trim().ifEmpty { selectedLogType.formatTargetGoal(1) }
                    }
                    val resolvedFrequency = if (isCustomFrequency) {
                        HabitLifecycle.buildCustomFrequency(customSelectedDays)
                    } else {
                        frequency
                    }
                    onSave(
                        habitToEdit?.id ?: 0L,
                        title.trim(),
                        subtitle.trim(),
                        category,
                        iconName,
                        finalGoal,
                        resolvedFrequency,
                        reminderTime,
                        reminderEnabled,
                        selectedLogType.id,
                        parsedTarget,
                        effectiveStartDate
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_habit_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MonoBlack,
                    contentColor = MonoWhite,
                    disabledContainerColor = MonoBorder,
                    disabledContentColor = MonoGrayLight
                )
            ) {
                Text(
                    text = if (habitToEdit == null) "Create Habit" else "Save Changes",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (habitToEdit != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onDelete(habitToEdit.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_habit_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626)),
                    border = BorderStroke(1.dp, Color(0xFFDC2626))
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Delete Habit", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    // Interactive Time Picker Dialog
    if (showTimePickerDialog) {
        CustomTimePickerDialog(
            initialTime = reminderTime,
            onDismiss = { showTimePickerDialog = false },
            onTimeSelected = { newTime ->
                reminderTime = newTime
                showTimePickerDialog = false
            }
        )
    }
}

@Composable
fun CustomTimePickerDialog(
    initialTime: String,
    onDismiss: () -> Unit,
    onTimeSelected: (String) -> Unit
) {
    // Parse initial time e.g. "9:00 AM" or "10:30 PM"
    var selectedHour by remember {
        val parts = initialTime.split(" ")
        val timeParts = parts.getOrNull(0)?.split(":")
        val h = timeParts?.getOrNull(0)?.toIntOrNull() ?: 9
        mutableIntStateOf(if (h in 1..12) h else 9)
    }

    var selectedMinute by remember {
        val parts = initialTime.split(" ")
        val timeParts = parts.getOrNull(0)?.split(":")
        val m = timeParts?.getOrNull(1)?.toIntOrNull() ?: 0
        mutableIntStateOf(m)
    }

    var isAm by remember {
        val isPm = initialTime.contains("PM", ignoreCase = true)
        mutableStateOf(!isPm)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MonoWhite,
        title = { Text("Set Reminder Time", fontWeight = FontWeight.Bold, color = MonoBlack) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Large Time Display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "$selectedHour:${if (selectedMinute < 10) "0$selectedMinute" else selectedMinute}",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoBlack
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    // AM / PM Switcher
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MonoSurfaceVariant)
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isAm) MonoBlack else Color.Transparent)
                                .clickable { isAm = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("AM", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isAm) MonoWhite else MonoBlack)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (!isAm) MonoBlack else Color.Transparent)
                                .clickable { isAm = false }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("PM", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (!isAm) MonoWhite else MonoBlack)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Hour selectors (1 to 12)
                Text("Hour", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MonoGrayMedium)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items((1..12).toList()) { hour ->
                        val isSelected = hour == selectedHour
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) MonoBlack else MonoSurfaceVariant)
                                .clickable { selectedHour = hour },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$hour",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MonoWhite else MonoBlack
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Minute selectors (00, 15, 30, 45)
                Text("Minute", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MonoGrayMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(0, 15, 30, 45).forEach { min ->
                        val isSelected = min == selectedMinute
                        val label = if (min == 0) "00" else "$min"
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) MonoBlack else MonoSurfaceVariant)
                                .clickable { selectedMinute = min }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MonoWhite else MonoBlack
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amPm = if (isAm) "AM" else "PM"
                    val minStr = if (selectedMinute < 10) "0$selectedMinute" else "$selectedMinute"
                    onTimeSelected("$selectedHour:$minStr $amPm")
                },
                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
            ) {
                Text("Set Time", color = MonoWhite)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MonoBlack)
            }
        }
    )
}
