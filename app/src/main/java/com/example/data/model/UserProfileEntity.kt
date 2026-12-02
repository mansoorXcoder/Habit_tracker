package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val userName: String = "Mansoor",
    val userEmail: String = "",
    val syncKey: String = "",
    val livesCount: Int = INITIAL_LIVES_COUNT,
    val maxLivesCount: Int = MAX_LIVES_COUNT,
    val rewardedMilestonesCsv: String = "", // Tracks milestones (e.g. "7,14,21") or period end dates already rewarded
    val consumedLifeDatesCsv: String = "",  // Tracks missed dates where a recovery life was consumed
    val morningReminderEnabled: Boolean = true,
    val morningReminderTime: String = "8:00 AM",
    val customMorningMessage: String = "Small daily habits build unstoppable momentum.",
    val morningBannerDismissedDate: String = "",
    val hasSeededInitialData: Boolean = false,
    val lastSyncedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val INITIAL_LIVES_COUNT = 10
        const val MAX_LIVES_COUNT = 15
        const val MIN_HABITS_COUNT = 3
        const val MAX_HABITS_LIMIT = 10
        const val NEW_USER_MAX_HABITS = 10
        const val STREAK_DAYS_FOR_LIFE_REWARD = 7
        const val DEFAULT_STREAK_THRESHOLD_PERCENT = 70
        const val MIN_STREAK_THRESHOLD_PERCENT = 0
        const val MAX_STREAK_THRESHOLD_PERCENT = 100
        const val STREAK_THRESHOLD_RATIO = 0.70f
    }

    fun getRewardedMilestones(): Set<String> =
        rewardedMilestonesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    fun getConsumedLifeDates(): Set<String> =
        consumedLifeDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

enum class AppThemeMode(val id: String, val label: String) {
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    SYSTEM("SYSTEM", "System");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.find { it.id.equals(id?.trim(), ignoreCase = true) } ?: LIGHT
    }
}

enum class AppearanceMode(val id: String, val label: String) {
    BLACK_AND_WHITE("BLACK_AND_WHITE", "Black & White"),
    SYSTEM_WALLPAPER("SYSTEM_WALLPAPER", "System Wallpaper");

    companion object {
        fun fromId(id: String?): AppearanceMode =
            entries.find { it.id.equals(id?.trim(), ignoreCase = true) } ?: BLACK_AND_WHITE
    }
}

enum class BuiltInBackground(val id: String, val label: String) {
    MISTY_PEAKS("MISTY_PEAKS", "Misty Peaks"),
    ZEN_OCEAN("ZEN_OCEAN", "Zen Ocean"),
    ARCHITECTURAL_LIGHT("ARCHITECTURAL_LIGHT", "Warm Stone"),
    BOTANICAL_MIST("BOTANICAL_MIST", "Botanical"),
    NONE("NONE", "None");

    companion object {
        fun fromId(id: String?): BuiltInBackground =
            entries.find { it.id.equals(id?.trim(), ignoreCase = true) } ?: MISTY_PEAKS
    }
}

data class HomeBackgroundConfig(
    val selectedPreset: BuiltInBackground = BuiltInBackground.MISTY_PEAKS,
    val customImagePath: String? = null,
    val imageOpacity: Float = DEFAULT_IMAGE_OPACITY,
    val gradientIntensity: Float = DEFAULT_GRADIENT_INTENSITY
) {
    val isCustomImage: Boolean get() = !customImagePath.isNullOrBlank()
    val hasImage: Boolean get() = isCustomImage || selectedPreset != BuiltInBackground.NONE

    fun coerced(): HomeBackgroundConfig = copy(
        imageOpacity = imageOpacity.coerceIn(MIN_OPACITY, MAX_OPACITY),
        gradientIntensity = gradientIntensity.coerceIn(MIN_GRADIENT, MAX_GRADIENT)
    )

    companion object {
        const val DEFAULT_IMAGE_OPACITY = 0.85f
        const val DEFAULT_GRADIENT_INTENSITY = 0.65f
        const val MIN_OPACITY = 0.0f
        const val MAX_OPACITY = 1.0f
        const val MIN_GRADIENT = 0.0f
        const val MAX_GRADIENT = 1.0f

        val Default = HomeBackgroundConfig()
        val Removed = HomeBackgroundConfig(
            selectedPreset = BuiltInBackground.NONE,
            customImagePath = null,
            imageOpacity = DEFAULT_IMAGE_OPACITY,
            gradientIntensity = DEFAULT_GRADIENT_INTENSITY
        )
    }
}

enum class BuiltInLogo(val id: String, val label: String, val iconKey: String) {
    HEARTBEAT("HEARTBEAT", "Pulse", "heartbeat_line"),
    WINGS("WINGS", "Wings", "wings_of_freedom"),
    LEAF("LEAF", "Leaf", "leaf_village"),
    HOPE("HOPE", "Hope", "kanji_kibou_hope"),
    CREST("CREST", "Crest", "triforce_crest"),
    KATANAS("KATANAS", "Blades", "crossed_katanas");

    companion object {
        fun fromId(id: String?): BuiltInLogo {
            val clean = id?.trim() ?: return HEARTBEAT
            return entries.find {
                it.id.equals(clean, ignoreCase = true) || it.iconKey.equals(clean, ignoreCase = true)
            } ?: HEARTBEAT
        }
    }
}

data class AppLogoConfig(
    val selectedPreset: BuiltInLogo = BuiltInLogo.HEARTBEAT,
    val selectedIconId: String = DEFAULT_ICON_ID,
    val customImagePath: String? = null
) {
    val isCustomLogo: Boolean get() = !customImagePath.isNullOrBlank()

    fun resolvedIconId(): String = selectedIconId.trim().lowercase().ifEmpty { selectedPreset.iconKey }

    companion object {
        const val DEFAULT_ICON_ID = "default"
        val Default = AppLogoConfig(
            selectedPreset = BuiltInLogo.HEARTBEAT,
            selectedIconId = DEFAULT_ICON_ID,
            customImagePath = null
        )

        fun normalizeIconId(rawId: String?): String {
            val clean = rawId?.trim()?.lowercase()?.removeSuffix(".png")?.removeSuffix(".webp")?.removeSuffix(".jpg")?.removeSuffix(".jpeg")
            if (clean.isNullOrBlank()) return DEFAULT_ICON_ID
            return when (clean) {
                "default", "habitflow" -> DEFAULT_ICON_ID
                "heartbeat" -> "heartbeat_line"
                "wings" -> "wings_of_freedom"
                "leaf" -> "leaf_village"
                "hope" -> "kanji_kibou_hope"
                "crest" -> "triforce_crest"
                "katanas" -> "crossed_katanas"
                else -> clean
            }
        }
    }
}



