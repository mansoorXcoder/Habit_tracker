package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val category: String = "Productivity", // Health, Productivity, Learning, Lifestyle, Fitness, Mindfulness, Entertainment, Spiritual
    val iconName: String = "code",        // book, fitness, code, water, moon, etc.
    val goalDuration: String = "1 hour per day",
    val frequency: String = "Daily",       // Daily, Weekdays, Weekends, or Custom:Mon,Wed,Fri
    val reminderTime: String = "9:00 AM",
    val reminderEnabled: Boolean = true,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val logType: String = HabitLogType.CHECK.id,
    val targetValue: Int = 1,
    val effectiveStartDate: String = "",   // YYYY-MM-DD; defaults to createdAt date when blank
    val isArchived: Boolean = false,
    val archivedAtDate: String = "",
    val isDeleted: Boolean = false,
    val deletedAtDate: String = "",
    val inactiveRanges: String = "",       // Semicolon-separated "start..end" archived/paused date ranges
    val scheduleHistory: String = ""       // Semicolon-separated "from|frequency|target|logType" prospective versions
) {
    fun resolvedLogType(): HabitLogType = HabitLogType.fromId(logType)
    fun resolvedTargetValue(): Int = targetValue.coerceAtLeast(1)
    fun isActiveNow(): Boolean = !isArchived && !isDeleted
    fun isPausedOnDate(dateString: String): Boolean =
        !isArchived && !isDeleted && HabitLifecycle.isHabitInactiveOnDate(this, dateString)
}
