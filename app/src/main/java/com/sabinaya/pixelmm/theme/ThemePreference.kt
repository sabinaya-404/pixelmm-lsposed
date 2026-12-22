package com.sabinaya.pixelmm.theme

import android.content.Context

/** Local UI-only theme choice. It is deliberately separate from LSPosed remote preferences. */
enum class PixelThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        @JvmStatic
        fun fromStored(value: String?): PixelThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

class ThemePreference(context: Context) {
    private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun load(): PixelThemeMode = PixelThemeMode.fromStored(
        preferences.getString(KEY_MODE, PixelThemeMode.SYSTEM.name)
    )

    fun save(mode: PixelThemeMode) {
        preferences.edit().putString(KEY_MODE, mode.name).apply()
    }

    private companion object {
        const val FILE_NAME = "ui_preferences"
        const val KEY_MODE = "theme_mode"
    }
}
