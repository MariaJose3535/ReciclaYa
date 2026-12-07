package com.example.reciclaya.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object AppPrefs {
    private const val PREF_NAME = "reciclaya_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_THEME = "selected_theme"
    private const val KEY_LANGUAGE = "selected_language"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"
    private const val KEY_WEIGHT_UNIT = "weight_unit"

    fun isDarkMode(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_DARK_MODE, false)
    }

    fun getTheme(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, "Claro") ?: "Claro"
    }

    fun getLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, "Español") ?: "Español"
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).putString(KEY_THEME, if (enabled) "Oscuro" else "Claro").apply()
        if (enabled) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    fun setTheme(context: Context, theme: String) {
        val isDark = (theme == "Oscuro")
        setDarkMode(context, isDark)
    }

    fun setLanguage(context: Context, language: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
        val localeTag = if (language == "English") "en" else "es"
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
    }
}
