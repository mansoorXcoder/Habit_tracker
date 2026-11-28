package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Represents a contiguous inclusive date interval [startDate, endDate] during which a habit is
 * archived or paused and therefore excluded from eligible scheduled activity.
 * An empty [endDate] indicates an open-ended archive/pause still active from [startDate] onward.
 */
data class HabitInactiveRange(
    val startDate: String,
    val endDate: String = ""
) {
    fun contains(dateString: String): Boolean {
        if (startDate.isBlank()) return false
        if (dateString < startDate) return false
        return endDate.isBlank() || dateString <= endDate
    }

    fun serialize(): String = "$startDate..$endDate"

    companion object {
        fun parse(raw: String): HabitInactiveRange? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val parts = trimmed.split("..", limit = 2)
            val start = parts.getOrNull(0)?.trim().orEmpty()
            val end = parts.getOrNull(1)?.trim().orEmpty()
            if (!isValidIsoDate(start)) return null
            if (end.isNotEmpty() && !isValidIsoDate(end)) return null
            return HabitInactiveRange(startDate = start, endDate = end)
        }
    }
}

/**
 * Immutable snapshot of a habit's schedule & target effective from [effectiveFromDate] prospectively.
 * Editing a habit's frequency, logType, or targetValue appends a new version effective from the edit
 * date so historical dates continue to be evaluated against the rules that applied on that date.
 */
data class HabitScheduleVersion(
    val effectiveFromDate: String,
    val frequency: String,
    val targetValue: Int,
    val logType: String
) {
    fun resolvedLogType(): HabitLogType = HabitLogType.fromId(logType)
    fun resolvedTargetValue(): Int = targetValue.coerceAtLeast(1)

    fun serialize(): String {
        val safeFreq = frequency.replace("|", " ").replace(";", " ").trim().ifEmpty { "Daily" }
        val safeLog = HabitLogType.fromId(logType).id
        val safeTarget = targetValue.coerceAtLeast(1)
        return "$effectiveFromDate|$safeFreq|$safeTarget|$safeLog"
    }

    companion object {
        fun parse(raw: String): HabitScheduleVersion? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            val parts = trimmed.split("|")
            if (parts.size < 4) return null
            val from = parts[0].trim()
            if (!isValidIsoDate(from)) return null
            val freq = parts[1].trim().ifEmpty { "Daily" }
            val target = parts[2].trim().toIntOrNull()?.coerceAtLeast(1) ?: 1
            val logType = HabitLogType.fromId(parts[3].trim()).id
            return HabitScheduleVersion(
                effectiveFromDate = from,
                frequency = freq,
                targetValue = target,
                logType = logType
            )
        }
    }
}

private val ISO_DATE_REGEX = Regex("\\d{4}-\\d{2}-\\d{2}")

fun isValidIsoDate(dateString: String): Boolean = ISO_DATE_REGEX.matches(dateString.trim())

/**
 * Centralized habit lifecycle, scheduling, date-math, and streak utilities shared across
 * Repository, ViewModel, and UI so all screens report 100% consistent metrics.
 */
object HabitLifecycle {

    val WEEKDAY_CODES = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun formatDate(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun parseDateToCalendar(dateString: String): Calendar? {
        if (!isValidIsoDate(dateString)) return null
        return try {
            val df = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val parsed = df.parse(dateString.trim()) ?: return null
            Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun addDays(dateString: String, days: Int): String {
        val cal = parseDateToCalendar(dateString) ?: return dateString
        cal.add(Calendar.DAY_OF_YEAR, days)
        return formatDate(cal.time)
    }

    fun buildCustomFrequency(selectedDays: Set<String>): String {
        val ordered = WEEKDAY_CODES.filter { code ->
            selectedDays.any { it.equals(code, ignoreCase = true) }
        }
        if (ordered.isEmpty() || ordered.size == 7) return "Daily"
        if (ordered == listOf("Mon", "Tue", "Wed", "Thu", "Fri")) return "Weekdays"
        if (ordered == listOf("Sat", "Sun")) return "Weekends"
        return "Custom:${ordered.joinToString(",")}"
    }

    fun parseCustomFrequencyDays(frequency: String): Set<String> {
        val trimmed = frequency.trim()
        return when {
            trimmed.equals("Daily", ignoreCase = true) -> WEEKDAY_CODES.toSet()
            trimmed.equals("Weekdays", ignoreCase = true) -> setOf("Mon", "Tue", "Wed", "Thu", "Fri")
            trimmed.equals("Weekends", ignoreCase = true) -> setOf("Sat", "Sun")
            trimmed.startsWith("Custom:", ignoreCase = true) -> {
                trimmed.substringAfter(":")
                    .split(",")
                    .mapNotNull { token ->
                        WEEKDAY_CODES.firstOrNull { it.equals(token.trim(), ignoreCase = true) }
                    }
                    .toSet()
            }
            else -> WEEKDAY_CODES.toSet()
        }
    }

    fun formatFrequencyLabel(frequency: String): String {
        val trimmed = frequency.trim()
        return if (trimmed.startsWith("Custom:", ignoreCase = true)) {
            val days = trimmed.substringAfter(":").split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (days.isEmpty()) "Daily" else days.joinToString(", ")
        } else {
            trimmed.ifEmpty { "Daily" }
        }
    }

    fun isFrequencyScheduledOnDayOfWeek(frequency: String, calendarDayOfWeek: Int): Boolean {
        val trimmed = frequency.trim()
        if (trimmed.equals("Weekdays", ignoreCase = true)) {
            return calendarDayOfWeek in Calendar.MONDAY..Calendar.FRIDAY
        }
        if (trimmed.equals("Weekends", ignoreCase = true)) {
            return calendarDayOfWeek == Calendar.SATURDAY || calendarDayOfWeek == Calendar.SUNDAY
        }
        if (trimmed.startsWith("Custom:", ignoreCase = true)) {
            val dayCode = when (calendarDayOfWeek) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                Calendar.SUNDAY -> "Sun"
                else -> ""
            }
            val allowed = parseCustomFrequencyDays(trimmed)
            return dayCode in allowed
        }
        return true // Daily
    }

    fun serializeInactiveRanges(ranges: List<HabitInactiveRange>): String =
        ranges.joinToString(";") { it.serialize() }

    fun parseInactiveRanges(raw: String): List<HabitInactiveRange> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";").mapNotNull { HabitInactiveRange.parse(it) }
    }

    fun serializeScheduleHistory(versions: List<HabitScheduleVersion>): String =
        versions.sortedBy { it.effectiveFromDate }.joinToString(";") { it.serialize() }

    fun parseScheduleHistory(raw: String): List<HabitScheduleVersion> {
        if (raw.isBlank()) return emptyList()
        return raw.split(";")
            .mapNotNull { HabitScheduleVersion.parse(it) }
            .sortedBy { it.effectiveFromDate }
    }

    /**
     * Resolves the effective start date for a habit:
     * - If explicit [HabitEntity.effectiveStartDate] is set (e.g., today, tomorrow, or custom future date), uses it.
     * - Otherwise derives from [HabitEntity.createdAt] (and respects earlier pre-existing historical logs only when
     *   [effectiveStartDate] was not explicitly set to a future date).
     */
    fun resolveEffectiveStartDate(habit: HabitEntity, earliestLogDate: String? = null): String {
        val explicit = habit.effectiveStartDate.trim()
        if (isValidIsoDate(explicit)) {
            return explicit
        }
        val createdDateStr = formatDate(Date(habit.createdAt))
        return if (earliestLogDate != null && isValidIsoDate(earliestLogDate) && earliestLogDate < createdDateStr) {
            earliestLogDate
        } else {
            createdDateStr
        }
    }

    fun resolveScheduleForDate(habit: HabitEntity, dateString: String): HabitScheduleVersion {
        val history = parseScheduleHistory(habit.scheduleHistory)
        if (history.isEmpty()) {
            return HabitScheduleVersion(
                effectiveFromDate = resolveEffectiveStartDate(habit),
                frequency = habit.frequency,
                targetValue = habit.resolvedTargetValue(),
                logType = habit.resolvedLogType().id
            )
        }
        val matching = history.lastOrNull { it.effectiveFromDate <= dateString }
        return matching ?: history.first()
    }

    /**
     * Returns true if [dateString] falls inside any archive, pause, or soft-delete period for [habit].
     */
    fun isHabitInactiveOnDate(habit: HabitEntity, dateString: String): Boolean {
        if (habit.isDeleted && isValidIsoDate(habit.deletedAtDate) && dateString >= habit.deletedAtDate) {
            return true
        }
        if (habit.isArchived && isValidIsoDate(habit.archivedAtDate) && dateString >= habit.archivedAtDate) {
            return true
        }
        val ranges = parseInactiveRanges(habit.inactiveRanges)
        return ranges.any { it.contains(dateString) }
    }

    /**
     * Single source of truth for whether [habit] is eligible & scheduled on [dateString].
     * - Excludes dates before [effectiveStartDate] (prevents retroactive pollution of historical rates).
     * - Excludes archived, paused, and soft-deleted dates.
     * - Applies the historical schedule (frequency) that was active on [dateString].
     */
    fun isHabitEligibleOnDate(
        habit: HabitEntity,
        dateString: String,
        earliestLogDate: String? = null
    ): Boolean {
        val cal = parseDateToCalendar(dateString) ?: return false
        val startDateStr = resolveEffectiveStartDate(habit, earliestLogDate)
        if (dateString < startDateStr) return false
        if (isHabitInactiveOnDate(habit, dateString)) return false

        val schedule = resolveScheduleForDate(habit, dateString)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        return isFrequencyScheduledOnDayOfWeek(schedule.frequency, dayOfWeek)
    }

    /**
     * Appends or updates a prospective schedule/target version effective from [effectiveFromDate]
     * without altering any earlier version.
     */
    fun appendScheduleVersion(
        existing: HabitEntity,
        updated: HabitEntity,
        effectiveFromDate: String
    ): String {
        val scheduleChanged = !existing.frequency.equals(updated.frequency, ignoreCase = true) ||
            existing.resolvedTargetValue() != updated.resolvedTargetValue() ||
            existing.resolvedLogType() != updated.resolvedLogType()

        val existingVersions = parseScheduleHistory(existing.scheduleHistory).toMutableList()
        if (!scheduleChanged) {
            return existing.scheduleHistory
        }

        val startDate = resolveEffectiveStartDate(existing)
        if (existingVersions.isEmpty()) {
            existingVersions.add(
                HabitScheduleVersion(
                    effectiveFromDate = startDate,
                    frequency = existing.frequency,
                    targetValue = existing.resolvedTargetValue(),
                    logType = existing.resolvedLogType().id
                )
            )
        }

        // Replace any version already anchored on effectiveFromDate, otherwise append prospectively
        existingVersions.removeAll { it.effectiveFromDate == effectiveFromDate }
        existingVersions.add(
            HabitScheduleVersion(
                effectiveFromDate = effectiveFromDate,
                frequency = updated.frequency,
                targetValue = updated.resolvedTargetValue(),
                logType = updated.resolvedLogType().id
            )
        )
        return serializeScheduleHistory(existingVersions)
    }

    /**
     * Closes any open-ended inactive range at [closeDate] (or drops it if it starts after [closeDate]).
     */
    fun closeOpenInactiveRanges(rawRanges: String, closeDate: String): String {
        val ranges = parseInactiveRanges(rawRanges)
        val updated = ranges.mapNotNull { range ->
            if (range.endDate.isBlank()) {
                if (closeDate < range.startDate) {
                    null // Archived/paused and restored on the same day -> no full inactive day
                } else {
                    range.copy(endDate = closeDate)
                }
            } else {
                range
            }
        }
        return serializeInactiveRanges(updated)
    }

    /**
     * DST-safe calculation of a single habit's (currentStreak, bestStreak) respecting
     * schedule versions, unscheduled days, and paused/archived ranges.
     */
    fun calculateSingleHabitStreaks(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        referenceDateStr: String
    ): Pair<Int, Int> {
        val completedDates = logs
            .filter { it.completed && it.dateString <= referenceDateStr }
            .map { it.dateString }
            .toSet()
        if (completedDates.isEmpty()) return 0 to 0

        val earliestCompleted = completedDates.minOrNull()
        val effectiveStart = resolveEffectiveStartDate(habit, earliestCompleted)
        val scanStart = if (earliestCompleted != null && earliestCompleted < effectiveStart) {
            earliestCompleted
        } else {
            effectiveStart
        }

        val startCal = parseDateToCalendar(scanStart) ?: return 0 to 0
        val endCal = parseDateToCalendar(referenceDateStr) ?: return 0 to 0
        if (startCal.after(endCal)) return 0 to 0

        var running = 0
        var best = 0
        val cursor = startCal.clone() as Calendar
        var guard = 0
        while (!cursor.after(endCal) && guard < 3660) {
            guard++
            val dStr = formatDate(cursor.time)
            val eligible = isHabitEligibleOnDate(habit, dStr, earliestCompleted)
            if (eligible) {
                if (dStr in completedDates) {
                    running++
                    if (running > best) best = running
                } else if (dStr < referenceDateStr) {
                    running = 0
                }
            }
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }
        return running to maxOf(best, running)
    }
}
