package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.AppPreferencesStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.TextScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.UseType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel(
    private val store: AppPreferencesStore,
) : ViewModel() {

    private val _preferences = MutableStateFlow(store.read())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        store.setLanguage(language)
        _preferences.update { it.copy(language = language) }
    }

    fun setUseType(useType: UseType) {
        store.setUseType(useType)
        _preferences.update { it.copy(useType = useType) }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        store.setThemeMode(themeMode)
        _preferences.update { it.copy(themeMode = themeMode) }
    }

    fun setTextScaleMode(textScaleMode: TextScaleMode) {
        store.setTextScaleMode(textScaleMode)
        _preferences.update { it.copy(textScaleMode = textScaleMode) }
    }

    fun completeOnboarding() {
        store.setOnboardingCompleted(true)
        _preferences.update { it.copy(hasCompletedOnboarding = true) }
    }

    fun completeTutorial() {
        store.setTutorialSeen(true)
        _preferences.update { it.copy(hasSeenTutorial = true) }
    }

    fun replayTutorial() {
        store.setTutorialSeen(false)
        _preferences.update { it.copy(hasSeenTutorial = false) }
    }

    class Factory(private val store: AppPreferencesStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                return SettingsViewModel(store) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
