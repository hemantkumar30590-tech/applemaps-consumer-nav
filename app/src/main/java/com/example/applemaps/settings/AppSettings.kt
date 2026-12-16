package com.example.applemaps.settings

/** Light/dark appearance preference; SYSTEM follows the platform. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Resolves the appearance preference against the current system theme. */
internal fun ThemeMode.resolve(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

internal const val PREFS_MAP_STYLE = "map_style"
internal const val PREFS_THEME = "theme"
internal const val PREFS_TRAFFIC = "traffic"
internal const val PREFS_BUILDINGS_3D = "buildings_3d"
internal const val PREFS_VOICE_GUIDANCE = "voice_guidance"

/**
 * User-customizable app preferences. Defaults mirror a stock Apple Maps first run:
 * Standard basemap, system appearance, traffic and 3D buildings off/on respectively,
 * and spoken navigation guidance enabled.
 */
data class AppSettings(
    val mapStyle: String = "Standard",
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val traffic: Boolean = false,
    val buildings3D: Boolean = true,
    val voiceGuidance: Boolean = true,
) {
    internal fun toPrefsMap(): Map<String, Any?> = mapOf(
        PREFS_MAP_STYLE to mapStyle,
        PREFS_THEME to theme.name,
        PREFS_TRAFFIC to traffic,
        PREFS_BUILDINGS_3D to buildings3D,
        PREFS_VOICE_GUIDANCE to voiceGuidance,
    )

    companion object {
        /** Rebuilds settings from a SharedPreferences snapshot, falling back to defaults per key. */
        internal fun fromPrefs(map: Map<String, Any?>): AppSettings = AppSettings(
            mapStyle = map[PREFS_MAP_STYLE] as? String ?: "Standard",
            theme = ThemeMode.entries.firstOrNull { it.name == map[PREFS_THEME] } ?: ThemeMode.SYSTEM,
            traffic = map[PREFS_TRAFFIC] as? Boolean ?: false,
            buildings3D = map[PREFS_BUILDINGS_3D] as? Boolean ?: true,
            voiceGuidance = map[PREFS_VOICE_GUIDANCE] as? Boolean ?: true,
        )
    }
}
