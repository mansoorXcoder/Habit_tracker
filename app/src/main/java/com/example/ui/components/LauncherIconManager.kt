package com.example.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.data.model.AppLogoConfig

/**
 * Manages switching the real Android Home Screen launcher icon using `<activity-alias>` components
 * declared in AndroidManifest.xml. Persists seamlessly across app restarts via PackageManager.
 */
object LauncherIconManager {

    private const val ALIAS_PACKAGE_PREFIX = "com.example"
    const val DEFAULT_ALIAS_CLASS = "$ALIAS_PACKAGE_PREFIX.LauncherDefault"

    val BUNDLED_ICON_IDS: List<String> = listOf(
        "akatsuki_dango",
        "anbu_mask",
        "buster_sword",
        "colossal_titan",
        "crossed_katanas",
        "curse_mark",
        "death_note_l",
        "deku_profile",
        "fairy_tail",
        "four_star_dragonball",
        "goku_profile",
        "heartbeat_line",
        "hollow_mask",
        "kanji_ai",
        "kanji_go",
        "kanji_jiyuu_freedom",
        "kanji_kibou_hope",
        "kanji_kizuna_bond",
        "kanji_shi",
        "leaf_village",
        "moon_wand",
        "odm_blade",
        "pikachu",
        "pokeball",
        "sasuke_profile",
        "sharingan",
        "straw_hat",
        "straw_hat_pirates",
        "totoro",
        "triforce_crest",
        "uchiha_crest",
        "uzumaki_seal",
        "winged_dagger",
        "wings_of_freedom",
        "witch_hat"
    )

    private val supportedIdSet: Set<String> = BUNDLED_ICON_IDS.toSet() + AppLogoConfig.DEFAULT_ICON_ID

    fun supportsLauncherIcon(iconId: String): Boolean {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        return normalized in supportedIdSet
    }

    fun aliasClassNameForIcon(iconId: String): String {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        return if (normalized == AppLogoConfig.DEFAULT_ICON_ID || normalized !in supportedIdSet) {
            DEFAULT_ALIAS_CLASS
        } else {
            "$ALIAS_PACKAGE_PREFIX.Launcher_$normalized"
        }
    }

    fun allAliasClassNames(): List<String> {
        return buildList(BUNDLED_ICON_IDS.size + 1) {
            add(DEFAULT_ALIAS_CLASS)
            BUNDLED_ICON_IDS.forEach { id -> add("$ALIAS_PACKAGE_PREFIX.Launcher_$id") }
        }
    }

    /**
     * Switches the Android home-screen launcher icon to [iconId].
     * Always enables the target `<activity-alias>` FIRST before disabling others so the app
     * never loses its launcher entry.
     *
     * @return true if the target icon has a native launcher alias and was applied successfully.
     */
    fun applyLauncherIcon(context: Context, iconId: String): Boolean {
        val normalized = AppLogoConfig.normalizeIconId(iconId)
        val hasDirectAlias = supportsLauncherIcon(normalized)
        val targetAliasClass = aliasClassNameForIcon(normalized)

        return runCatching {
            val pm = context.packageManager
            val pkg = context.packageName

            // Step 1: Enable the target alias FIRST
            val targetComponent = ComponentName(pkg, targetAliasClass)
            if (pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // Step 2: Disable all other launcher aliases
            allAliasClassNames().forEach { aliasClass ->
                if (aliasClass != targetAliasClass) {
                    val component = ComponentName(pkg, aliasClass)
                    val currentState = pm.getComponentEnabledSetting(component)
                    if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP
                        )
                    }
                }
            }
            hasDirectAlias
        }.getOrDefault(false)
    }
}
