package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.CategoryEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLifecycle
import com.example.data.model.HabitLogType
import com.example.ui.components.CategoryTagPill
import com.example.ui.components.HabitIconBadge
import com.example.ui.components.HabitIcons
import com.example.ui.components.HabitOutlinedTextField
import com.example.ui.components.LogTypeTagPill
import com.example.ui.theme.IsDarkTheme
import com.example.ui.theme.MonoBlack
import com.example.ui.theme.MonoBorder
import com.example.ui.theme.MonoGrayLight
import com.example.ui.theme.MonoGrayMedium
import com.example.ui.theme.MonoSurfaceVariant
import com.example.ui.theme.MonoWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsListScreen(
    habits: List<HabitEntity>,
    categories: List<CategoryEntity>,
    isHabitLimitUnlocked: Boolean = true,
    maxHabitsAllowed: Int = 10,
    isLoading: Boolean = false,
    archivedAndDeletedHabits: List<HabitEntity> = emptyList(),
    onHabitClick: (Long) -> Unit,
    onAddHabitClick: () -> Unit,
    onEditHabitClick: (HabitEntity) -> Unit,
    onDeleteHabitClick: (Long) -> Unit,
    onAddCategoryClick: (String) -> Unit,
    onReorderHabits: (List<Long>) -> Unit = {},
    onRestoreHabitClick: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var habitToDelete by remember { mutableStateOf<HabitEntity?>(null) }

    val categoryNames = listOf("All") + categories.map { it.name }.distinct()

    val filteredHabits = remember(habits, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") {
            habits
        } else {
            habits.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
        }
    }

    // Drag-and-drop state for long-press reordering
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    val displayedHabits = remember { mutableStateListOf<HabitEntity>() }
    var draggingHabitId by remember { mutableStateOf<Long?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(filteredHabits, draggingHabitId) {
        if (draggingHabitId == null) {
            displayedHabits.clear()
            displayedHabits.addAll(filteredHabits)
        }
    }

    fun persistCurrentOrder() {
        if (displayedHabits.isEmpty()) return
        val fullOrderedIds = if (selectedCategoryFilter == "All") {
            displayedHabits.map { it.id }
        } else {
            val filteredIdSet = displayedHabits.map { it.id }.toSet()
            var replacementCursor = 0
            habits.map { original ->
                if (original.id in filteredIdSet && replacementCursor < displayedHabits.size) {
                    displayedHabits[replacementCursor++].id
                } else {
                    original.id
                }
            }
        }
        onReorderHabits(fullOrderedIds)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWideScreen = maxWidth >= 680.dp

        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWideScreen) 840.dp else 600.dp)
                .padding(horizontal = if (isWideScreen) 28.dp else 20.dp)
                .pointerInput(selectedCategoryFilter, habits.size) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { startOffset ->
                            if (displayedHabits.size <= 1) return@detectDragGesturesAfterLongPress
                            val hitItem = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                val itemTop = info.offset
                                val itemBottom = info.offset + info.size
                                startOffset.y.toInt() in itemTop..itemBottom && info.key is Long
                            }
                            val targetId = hitItem?.key as? Long
                            if (targetId != null && displayedHabits.any { it.id == targetId }) {
                                draggingHabitId = targetId
                                dragOffsetY = 0f
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val activeId = draggingHabitId ?: return@detectDragGesturesAfterLongPress
                            change.consume()
                            dragOffsetY += dragAmount.y

                            val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
                            val draggedInfo = visibleItems.firstOrNull { it.key == activeId } ?: return@detectDragGesturesAfterLongPress
                            val currentIdx = displayedHabits.indexOfFirst { it.id == activeId }
                            if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                            val draggedCenterY = draggedInfo.offset + dragOffsetY + (draggedInfo.size / 2f)

                            // Check swap downwards
                            if (currentIdx < displayedHabits.lastIndex) {
                                val nextHabit = displayedHabits[currentIdx + 1]
                                val nextInfo = visibleItems.firstOrNull { it.key == nextHabit.id }
                                if (nextInfo != null && draggedCenterY > nextInfo.offset + (nextInfo.size / 2f)) {
                                    displayedHabits.add(currentIdx + 1, displayedHabits.removeAt(currentIdx))
                                    dragOffsetY -= (nextInfo.offset - draggedInfo.offset)
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            // Check swap upwards
                            if (currentIdx > 0) {
                                val prevHabit = displayedHabits[currentIdx - 1]
                                val prevInfo = visibleItems.firstOrNull { it.key == prevHabit.id }
                                if (prevInfo != null && draggedCenterY < prevInfo.offset + (prevInfo.size / 2f)) {
                                    displayedHabits.add(currentIdx - 1, displayedHabits.removeAt(currentIdx))
                                    dragOffsetY -= (prevInfo.offset - draggedInfo.offset)
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            // Gentle edge auto-scroll when dragging near viewport top/bottom
                            val viewportStart = lazyListState.layoutInfo.viewportStartOffset
                            val viewportEnd = lazyListState.layoutInfo.viewportEndOffset
                            val draggedTop = draggedInfo.offset + dragOffsetY
                            val draggedBottom = draggedTop + draggedInfo.size
                            val edgeThreshold = 100f
                            if (draggedBottom > viewportEnd - edgeThreshold) {
                                coroutineScope.launch { lazyListState.scrollBy(18f) }
                            } else if (draggedTop < viewportStart + edgeThreshold) {
                                coroutineScope.launch { lazyListState.scrollBy(-18f) }
                            }
                        },
                        onDragEnd = {
                            if (draggingHabitId != null) {
                                persistCurrentOrder()
                            }
                            draggingHabitId = null
                            dragOffsetY = 0f
                        },
                        onDragCancel = {
                            draggingHabitId = null
                            dragOffsetY = 0f
                            displayedHabits.clear()
                            displayedHabits.addAll(filteredHabits)
                        }
                    )
                },
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "habits_header") {
                Spacer(modifier = Modifier.height(10.dp))

                // Header: Title & "+ New Habit" Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "All Habits",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MonoBlack
                        )
                        Text(
                            text = if (displayedHabits.size > 1) {
                                "${habits.size}/$maxHabitsAllowed routines · Long-press & drag to reorder"
                            } else {
                                "${habits.size}/$maxHabitsAllowed active routines (3–10 habits)"
                            },
                            fontSize = 12.sp,
                            color = MonoGrayMedium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MonoBlack)
                            .clickable { onAddHabitClick() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("habits_tab_add_button"),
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
                            text = "New Habit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Category Management Row (+ Add Category button & Category chips)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(MonoSurfaceVariant)
                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(16.dp))
                            .clickable {
                                newCategoryName = ""
                                showAddCategoryDialog = true
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("add_category_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = MonoBlack,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Category",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(categoryNames) { cat ->
                            val isSelected = cat == selectedCategoryFilter
                            val isAll = cat == "All"
                            val catStyle = if (!isAll) HabitIcons.getCategoryColorStyle(cat, IsDarkTheme) else null
                            val chipBg = when {
                                isAll && isSelected -> MonoBlack
                                isAll -> MonoWhite
                                isSelected -> catStyle!!.accent
                                else -> catStyle!!.containerBg.copy(alpha = 0.7f)
                            }
                            val chipBorder = when {
                                isAll && isSelected -> MonoBlack
                                isAll -> MonoBorder
                                isSelected -> catStyle!!.accent
                                else -> catStyle!!.border
                            }
                            val chipTextColor = when {
                                isAll && isSelected -> MonoWhite
                                isAll -> MonoBlack
                                isSelected -> catStyle!!.onAccent
                                else -> MonoBlack
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(chipBg)
                                    .border(
                                        BorderStroke(1.dp, chipBorder),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable { selectedCategoryFilter = cat }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                                    .testTag("category_filter_${cat.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isAll && catStyle != null) {
                                    Icon(
                                        imageVector = HabitIcons.getCategoryIcon(cat),
                                        contentDescription = null,
                                        tint = if (isSelected) catStyle.onAccent else catStyle.accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                }
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = chipTextColor
                                )
                            }
                        }
                    }
                }
            }

            // Empty State
            if (!isLoading && displayedHabits.isEmpty()) {
                item(key = "habits_empty_state") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MonoWhite),
                        border = BorderStroke(1.dp, MonoBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MonoGrayLight
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (habits.isEmpty()) "No habits yet" else "No habits in this category",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MonoBlack
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Build a consistent routine by creating your first habit.",
                                fontSize = 12.sp,
                                color = MonoGrayMedium
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onAddHabitClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Habit", color = MonoWhite)
                            }
                        }
                    }
                }
            }

            // Habit Cards with long-press drag-and-drop reordering
            items(displayedHabits, key = { it.id }) { habit ->
                val isDragging = draggingHabitId == habit.id

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = if (isDragging) 1.02f else 1f
                            scaleY = if (isDragging) 1.02f else 1f
                        }
                        .clickable(enabled = draggingHabitId == null) { onHabitClick(habit.id) }
                        .testTag("habit_list_card_${habit.id}"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDragging) MonoSurfaceVariant else MonoWhite
                    ),
                    border = BorderStroke(if (isDragging) 2.dp else 1.dp, if (isDragging) MonoBlack else MonoBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDragging) 6.dp else 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (displayedHabits.size > 1) {
                            Icon(
                                imageVector = Icons.Default.DragIndicator,
                                contentDescription = "Long-press and drag to reorder ${habit.title}",
                                tint = if (isDragging) MonoBlack else MonoGrayLight,
                                modifier = Modifier
                                    .size(20.dp)
                                    .testTag("drag_handle_${habit.id}")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }

                        HabitIconBadge(
                            iconName = habit.iconName,
                            category = habit.category,
                            size = 46.dp,
                            iconSize = 22.dp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Top row: Habit Title + Colorful Category Pill
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = habit.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                                CategoryTagPill(category = habit.category)
                            }

                            // Description / Subtitle
                            if (habit.subtitle.isNotBlank()) {
                                Text(
                                    text = habit.subtitle,
                                    fontSize = 12.sp,
                                    color = MonoGrayMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("habit_description_${habit.id}")
                                )
                            }

                            // Non-overlapping FlowRow for Log Type, Goal Duration, Frequency, and Reminder Time
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val resolvedLogType = habit.resolvedLogType()
                                if (resolvedLogType != HabitLogType.CHECK) {
                                    LogTypeTagPill(
                                        logType = resolvedLogType,
                                        textOverride = if (resolvedLogType.isQuantitative) {
                                            resolvedLogType.formatTargetGoal(habit.resolvedTargetValue())
                                        } else {
                                            resolvedLogType.label
                                        }
                                    )
                                }
                                if (habit.goalDuration.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MonoSurfaceVariant)
                                            .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MonoGrayMedium,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = habit.goalDuration,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MonoBlack
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MonoSurfaceVariant)
                                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = MonoGrayMedium,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = HabitLifecycle.formatFrequencyLabel(habit.frequency),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MonoBlack
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MonoSurfaceVariant)
                                        .border(BorderStroke(1.dp, MonoBorder), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                        .testTag("habit_time_${habit.id}"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (habit.reminderEnabled) Icons.Default.Notifications else Icons.Default.NotificationsOff,
                                        contentDescription = null,
                                        tint = if (habit.reminderEnabled) MonoBlack else MonoGrayLight,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = habit.reminderTime,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (habit.reminderEnabled) MonoBlack else MonoGrayMedium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Edit & Delete buttons
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onEditHabitClick(habit) },
                                modifier = Modifier.size(36.dp).testTag("edit_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit",
                                    tint = MonoBlack,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            IconButton(
                                onClick = { habitToDelete = habit },
                                modifier = Modifier.size(36.dp).testTag("delete_habit_${habit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Archived & Deleted Habits Recovery Section (preserves historical analytics & supports restore)
            if (archivedAndDeletedHabits.isNotEmpty()) {
                item(key = "archived_habits_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Archived & Deleted (${archivedAndDeletedHabits.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MonoGrayMedium
                    )
                }

                items(archivedAndDeletedHabits, key = { "inactive_${it.id}" }) { inactiveHabit ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inactive_habit_card_${inactiveHabit.id}"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MonoSurfaceVariant),
                        border = BorderStroke(1.dp, MonoBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = inactiveHabit.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MonoBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusTag = if (inactiveHabit.isDeleted) {
                                    "Deleted · History preserved"
                                } else {
                                    "Archived · History preserved"
                                }
                                Text(
                                    text = statusTag,
                                    fontSize = 11.sp,
                                    color = MonoGrayMedium
                                )
                            }

                            TextButton(
                                onClick = { onRestoreHabitClick(inactiveHabit.id) },
                                modifier = Modifier.testTag("restore_habit_${inactiveHabit.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restore,
                                    contentDescription = "Restore ${inactiveHabit.title}",
                                    tint = MonoBlack,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Restore",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MonoBlack
                                )
                            }
                        }
                    }
                }
            }

            item(key = "habits_bottom_spacer") {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    // Add Category Dialog
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = MonoWhite,
            title = { Text("New Habit Category", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Create a custom category to organize your routines:",
                        fontSize = 12.sp,
                        color = MonoGrayMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HabitOutlinedTextField(
                        value = newCategoryName,
                        onValueChange = { newCategoryName = it },
                        label = "Category Name",
                        placeholder = "e.g. Finances, Creativity, Reading",
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCategoryName.isNotBlank()) {
                            onAddCategoryClick(newCategoryName.trim())
                            showAddCategoryDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MonoBlack)
                ) {
                    Text("Add", color = MonoWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }

    // Delete Habit Confirmation Dialog
    if (habitToDelete != null) {
        val habit = habitToDelete!!
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            containerColor = MonoWhite,
            title = { Text("Delete '${habit.title}'?", fontWeight = FontWeight.Bold, color = MonoBlack) },
            text = { Text("Delete this habit from your active list? Past completion history and progress stats will be preserved, and you can restore it anytime.", color = MonoBlack) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteHabitClick(habit.id)
                        habitToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToDelete = null }) {
                    Text("Cancel", color = MonoBlack)
                }
            }
        )
    }
}

