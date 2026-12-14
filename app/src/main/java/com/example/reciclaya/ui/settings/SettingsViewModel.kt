package com.example.reciclaya.ui.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reciclaya.data.model.User
import com.example.reciclaya.data.repository.ProfileRepository
import com.example.reciclaya.util.AppPrefs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class SettingsState(
    val darkMode: Boolean = false,
    val selectedTheme: String = "Claro",
    val selectedLanguage: String = "Español",
    val notificationsEnabled: Boolean = true,
    val weightUnit: String = "kg"
)

class SettingsViewModel(
    application: Application,
    private val profileRepository: ProfileRepository = ProfileRepository()
) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefs = context.getSharedPreferences("reciclaya_prefs", Context.MODE_PRIVATE)

    private val _settingsState = MutableLiveData(
        SettingsState(
            darkMode = AppPrefs.isDarkMode(context),
            selectedTheme = AppPrefs.getTheme(context),
            selectedLanguage = AppPrefs.getLanguage(context),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            weightUnit = prefs.getString("weight_unit", "kg") ?: "kg"
        )
    )
    val settingsState: LiveData<SettingsState> get() = _settingsState

    private val _userState = MutableLiveData<User>()
    val userState: LiveData<User> get() = _userState

    init {
        loadUserData()
    }

    private fun loadUserData() {
        viewModelScope.launch {
            profileRepository.getUserData().collectLatest { result ->
                result.onSuccess { _userState.value = it }
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        AppPrefs.setDarkMode(context, enabled)
        val theme = if (enabled) "Oscuro" else "Claro"
        _settingsState.value = _settingsState.value?.copy(
            darkMode = enabled,
            selectedTheme = theme
        )
    }

    fun setTheme(theme: String) {
        AppPrefs.setTheme(context, theme)
        val isDark = (theme == "Oscuro")
        _settingsState.value = _settingsState.value?.copy(
            selectedTheme = theme,
            darkMode = isDark
        )
    }

    fun setLanguage(language: String) {
        AppPrefs.setLanguage(context, language)
        _settingsState.value = _settingsState.value?.copy(selectedLanguage = language)
    }

    fun setNotifications(enabled: Boolean) {
        prefs.edit().putBoolean("notifications_enabled", enabled).commit()
        _settingsState.value = _settingsState.value?.copy(notificationsEnabled = enabled)
    }

    fun setWeightUnit(unit: String) {
        prefs.edit().putString("weight_unit", unit).commit()
        _settingsState.value = _settingsState.value?.copy(weightUnit = unit)
    }
}

class SettingsViewModelFactory(private val application: Application) : ViewModelProvider.AndroidViewModelFactory(application) {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(application) as T
        }
        return super.create(modelClass)
    }
}
