package com.example.data.model

/**
 * Supported habit logging types.
 * Preserves the original CHECK (Check-off) log type as the default for backward compatibility,
 * and adds Minutes, Points, Chapters, Done / Missed, Ideas, and Problems.
 */
enum class HabitLogType(
    val id: String,
    val label: String,
    val shortLabel: String,
    val unitSingular: String,
    val unitPlural: String,
    val isQuantitative: Boolean,
    val defaultTarget: Int,
    val quickAddIncrements: List<Int>,
    val targetPresets: List<Int>,
    val noteHint: String
) {
    CHECK(
        id = "check",
        label = "Check-off",
        shortLabel = "Check",
        unitSingular = "check",
        unitPlural = "checks",
        isQuantitative = false,
        defaultTarget = 1,
        quickAddIncrements = emptyList(),
        targetPresets = emptyList(),
        noteHint = "Optional reflection"
    ),
    MINUTES(
        id = "minutes",
        label = "Minutes",
        shortLabel = "Min",
        unitSingular = "min",
        unitPlural = "min",
        isQuantitative = true,
        defaultTarget = 30,
        quickAddIncrements = listOf(5, 10, 15, 30),
        targetPresets = listOf(10, 15, 20, 30, 45, 60),
        noteHint = "Optional session note (e.g. focused deep work)"
    ),
    POINTS(
        id = "points",
        label = "Points",
        shortLabel = "Pts",
        unitSingular = "pt",
        unitPlural = "pts",
        isQuantitative = true,
        defaultTarget = 10,
        quickAddIncrements = listOf(1, 5, 10, 25),
        targetPresets = listOf(5, 10, 20, 50, 100),
        noteHint = "Optional note on points earned"
    ),
    CHAPTERS(
        id = "chapters",
        label = "Chapters",
        shortLabel = "Ch",
        unitSingular = "chapter",
        unitPlural = "chapters",
        isQuantitative = true,
        defaultTarget = 1,
        quickAddIncrements = listOf(1, 2, 3, 5),
        targetPresets = listOf(1, 2, 3, 5, 10),
        noteHint = "Optional book or chapter note"
    ),
    DONE_MISSED(
        id = "done_missed",
        label = "Done / Missed",
        shortLabel = "Status",
        unitSingular = "entry",
        unitPlural = "entries",
        isQuantitative = false,
        defaultTarget = 1,
        quickAddIncrements = emptyList(),
        targetPresets = emptyList(),
        noteHint = "Optional reason or note"
    ),
    IDEAS(
        id = "ideas",
        label = "Ideas",
        shortLabel = "Ideas",
        unitSingular = "idea",
        unitPlural = "ideas",
        isQuantitative = true,
        defaultTarget = 3,
        quickAddIncrements = listOf(1, 2, 3, 5),
        targetPresets = listOf(1, 2, 3, 5, 10),
        noteHint = "Capture your best idea(s) today"
    ),
    PROBLEMS(
        id = "problems",
        label = "Problems",
        shortLabel = "Problems",
        unitSingular = "problem",
        unitPlural = "problems",
        isQuantitative = true,
        defaultTarget = 2,
        quickAddIncrements = listOf(1, 2, 3, 5),
        targetPresets = listOf(1, 2, 3, 5, 10),
        noteHint = "Note the problem(s) solved today"
    );

    fun formatValue(value: Int): String {
        val safe = value.coerceAtLeast(0)
        val unit = if (safe == 1) unitSingular else unitPlural
        return when (this) {
            CHECK -> if (safe > 0) "Done" else "Pending"
            DONE_MISSED -> if (safe > 0) "Done" else "Missed"
            else -> "$safe $unit"
        }
    }

    fun formatProgress(value: Int, target: Int): String {
        val safeVal = value.coerceAtLeast(0)
        val safeTarget = target.coerceAtLeast(1)
        val unit = if (safeTarget == 1) unitSingular else unitPlural
        return when (this) {
            CHECK -> if (safeVal > 0) "Completed" else "Not completed"
            DONE_MISSED -> if (safeVal > 0) "Done" else "Not logged"
            else -> "$safeVal / $safeTarget $unit"
        }
    }

    fun formatTargetGoal(target: Int): String {
        val safeTarget = target.coerceAtLeast(1)
        val unit = if (safeTarget == 1) unitSingular else unitPlural
        return when (this) {
            CHECK -> "Daily check-off"
            DONE_MISSED -> "Done / Missed"
            else -> "$safeTarget $unit"
        }
    }

    companion object {
        const val STATUS_DONE = "DONE"
        const val STATUS_MISSED = "MISSED"
        const val MIN_TARGET_VALUE = 1
        const val MAX_TARGET_VALUE = 10_000
        const val MIN_LOG_VALUE = 0
        const val MAX_LOG_VALUE = 100_000
        const val MAX_LOG_NOTE_LENGTH = 240

        fun fromId(id: String?): HabitLogType {
            val normalized = id?.trim()?.lowercase() ?: return CHECK
            return entries.find { it.id == normalized || it.name.equals(normalized, ignoreCase = true) } ?: CHECK
        }

        fun validateTarget(logType: HabitLogType, targetValue: Int): Result<Int> {
            if (!logType.isQuantitative) return Result.success(1)
            return if (targetValue in MIN_TARGET_VALUE..MAX_TARGET_VALUE) {
                Result.success(targetValue)
            } else {
                Result.failure(
                    IllegalArgumentException(
                        "${logType.label} target must be between $MIN_TARGET_VALUE and $MAX_TARGET_VALUE."
                    )
                )
            }
        }

        fun validateLogValue(logType: HabitLogType, value: Int): Result<Int> {
            if (!logType.isQuantitative) return Result.success(value.coerceIn(0, 1))
            return if (value in MIN_LOG_VALUE..MAX_LOG_VALUE) {
                Result.success(value)
            } else {
                Result.failure(
                    IllegalArgumentException(
                        "${logType.label} value must be between $MIN_LOG_VALUE and $MAX_LOG_VALUE."
                    )
                )
            }
        }
    }
}
