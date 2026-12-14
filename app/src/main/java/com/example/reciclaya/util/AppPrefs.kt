package com.example.reciclaya.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppPrefs {
    private const val PREF_NAME = "reciclaya_prefs"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_THEME = "selected_theme"
    private const val KEY_LANGUAGE = "selected_language"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"
    private const val KEY_WEIGHT_UNIT = "weight_unit"

    private val _darkModeFlow = MutableStateFlow(false)
    val darkModeFlow: StateFlow<Boolean> = _darkModeFlow.asStateFlow()

    private val _languageFlow = MutableStateFlow("Español")
    val languageFlow: StateFlow<String> = _languageFlow.asStateFlow()

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        _darkModeFlow.value = prefs.getBoolean(KEY_DARK_MODE, false)
        _languageFlow.value = prefs.getString(KEY_LANGUAGE, "Español") ?: "Español"
    }

    fun isDarkMode(context: Context): Boolean {
        init(context)
        return _darkModeFlow.value
    }

    fun getTheme(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_THEME, "Claro") ?: "Claro"
    }

    fun getLanguage(context: Context): String {
        init(context)
        return _languageFlow.value
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).putString(KEY_THEME, if (enabled) "Oscuro" else "Claro").apply()
        _darkModeFlow.value = enabled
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
        _languageFlow.value = language
        val localeTag = if (language == "English") "en" else "es"
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(localeTag))
    }
}
