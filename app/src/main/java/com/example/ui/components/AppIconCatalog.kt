package com.example.ui.components

import android.content.Context
import com.example.data.model.AppLogoConfig
import java.util.Locale

data class AppIconOption(
    val id: String,
    val label: String,
    val assetPath: String?,
    val supportsHomeScreenIcon: Boolean
)

/**
 * Dynamically discovers all available app icons from `assets/app_icons/` so that all 35+ bundled
 * emblems AND any newly added supported image files (.png, .jpg, .jpeg, .webp) are automatically
 * available for selection without manual hardcoding.
 */
object AppIconCatalog {
    const val ASSETS_FOLDER = "app_icons"
    private val SUPPORTED_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")

    private val customLabels = mapOf(
        AppLogoConfig.DEFAULT_ICON_ID to "Default",
        "akatsuki_dango" to "Akatsuki Dango",
        "anbu_mask" to "Anbu Mask",
        "buster_sword" to "Buster Sword",
        "colossal_titan" to "Colossal Titan",
        "crossed_katanas" to "Crossed Katanas",
        "curse_mark" to "Curse Mark",
        "death_note_l" to "L Emblem",
        "deku_profile" to "Deku",
        "fairy_tail" to "Fairy Tail",
        "four_star_dragonball" to "Dragon Ball",
        "goku_profile" to "Goku",
        "heartbeat_line" to "Heartbeat",
        "hollow_mask" to "Hollow Mask",
        "kanji_ai" to "Kanji Ai",
        "kanji_go" to "Kanji Go",
        "kanji_jiyuu_freedom" to "Freedom",
        "kanji_kibou_hope" to "Hope",
        "kanji_kizuna_bond" to "Bond",
        "kanji_shi" to "Kanji Shi",
        "leaf_village" to "Leaf Village",
        "moon_wand" to "Moon Wand",
        "odm_blade" to "ODM Blade",
        "pikachu" to "Pikachu",
        "pokeball" to "Pokeball",
        "sasuke_profile" to "Sasuke",
        "sharingan" to "Sharingan",
        "straw_hat" to "Straw Hat",
        "straw_hat_pirates" to "Pirates Crest",
        "totoro" to "Totoro",
        "triforce_crest" to "Triforce Crest",
        "uchiha_crest" to "Uchiha Crest",
        "uzumaki_seal" to "Uzumaki Seal",
        "winged_dagger" to "Winged Dagger",
        "wings_of_freedom" to "Wings",
        "witch_hat" to "Witch Hat"
    )

    @Volatile
    private var cachedOptions: List<AppIconOption>? = null

    fun discoverIcons(context: Context): List<AppIconOption> {
        cachedOptions?.let { return it }

        val discovered = mutableListOf<AppIconOption>()
        discovered.add(
            AppIconOption(
                id = AppLogoConfig.DEFAULT_ICON_ID,
                label = "Default",
                assetPath = null,
                supportsHomeScreenIcon = true
            )
        )

        val assetFiles = runCatching {
            context.assets.list(ASSETS_FOLDER)?.toList().orEmpty()
        }.getOrDefault(emptyList())

        val seenIds = mutableSetOf(AppLogoConfig.DEFAULT_ICON_ID)
        assetFiles
            .filter { fileName ->
                val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
                ext in SUPPORTED_EXTENSIONS && !fileName.startsWith(".")
            }
            .sortedBy { it.lowercase(Locale.US) }
            .forEach { fileName ->
                val rawId = fileName.substringBeforeLast('.').trim().lowercase(Locale.US)
                if (rawId.isNotBlank() && seenIds.add(rawId)) {
                    discovered.add(
                        AppIconOption(
                            id = rawId,
                            label = formatDisplayLabel(rawId),
                            assetPath = "$ASSETS_FOLDER/$fileName",
                            supportsHomeScreenIcon = LauncherIconManager.supportsLauncherIcon(rawId)
                        )
                    )
                }
            }

        // Fallback if assets directory wasn't enumerated (e.g. unit test environment)
        if (discovered.size == 1) {
            LauncherIconManager.BUNDLED_ICON_IDS.forEach { id ->
                if (seenIds.add(id)) {
                    discovered.add(
                        AppIconOption(
                            id = id,
                            label = formatDisplayLabel(id),
                            assetPath = "$ASSETS_FOLDER/$id.png",
                            supportsHomeScreenIcon = true
                        )
                    )
                }
            }
        }

        cachedOptions = discovered
        return discovered
    }

    fun resolveAssetPath(context: Context, iconId: String): String? {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        if (normalized == AppLogoConfig.DEFAULT_ICON_ID) return null
        return discoverIcons(context).firstOrNull { it.id == normalized }?.assetPath
            ?: "$ASSETS_FOLDER/$normalized.png"
    }

    fun formatDisplayLabel(iconId: String): String {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        customLabels[normalized]?.let { return it }
        return normalized
            .split('_', '-', ' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
                }
            }
            .ifBlank { "Default" }
    }
}
