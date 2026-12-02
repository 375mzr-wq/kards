package com.example.kards.data

import android.content.Context

class ThemePreferences(context: Context) {
    private val prefs = context.getSharedPreferences("kards_settings", Context.MODE_PRIVATE)

    fun isDarkTheme(defaultValue: Boolean = true): Boolean {
        return prefs.getBoolean(KEY_DARK_THEME, defaultValue)
    }

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, isDark).apply()
    }

    companion object {
        private const val KEY_DARK_THEME = "is_dark_theme"
    }
}
