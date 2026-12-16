package com.example.applemaps.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf

/**
 * Process-wide settings owner. [init] loads persisted values once; every [update]/[reset]
 * writes through to SharedPreferences and republishes a new [AppSettings] snapshot so
 * Compose readers recompose.
 */
object SettingsStore {
    private const val PREFS_NAME = "applemaps_settings"

    private var prefs: SharedPreferences? = null
    private val state = mutableStateOf(AppSettings())

    val settings: State<AppSettings> get() = state

    fun init(context: Context) {
        if (prefs != null) return
        val loaded = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = loaded
        state.value = AppSettings.fromPrefs(loaded.all)
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(state.value)
        state.value = next
        val editor = prefs?.edit() ?: return
        next.toPrefsMap().forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is String -> editor.putString(key, value)
                else -> editor.remove(key)
            }
        }
        editor.apply()
    }

    fun reset() {
        state.value = AppSettings()
        prefs?.edit()?.clear()?.apply()
    }
}
