package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.AppPreferences
import com.example.data.model.TextScaleMode
import com.example.data.model.ThemeMode
import com.example.data.model.UseType

/**
 * Local store for non-sensitive UI preferences (language, use type, theme, text size, onboarding).
 * Kept separate from SecureSessionStorage so preferences persist across logout/login
 * and read synchronously on startup with zero splash flicker.
 */
class AppPreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): AppPreferences = AppPreferences(
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)),
        useType = UseType.fromWireValue(prefs.getString(KEY_USE_TYPE, null)),
        themeMode = ThemeMode.fromWireValue(prefs.getString(KEY_THEME_MODE, null)),
        textScaleMode = TextScaleMode.fromWireValue(prefs.getString(KEY_TEXT_SCALE, null)),
        hasCompletedOnboarding = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        hasSeenTutorial = prefs.getBoolean(KEY_TUTORIAL_DONE, false),
    )

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun setUseType(useType: UseType) {
        prefs.edit().putString(KEY_USE_TYPE, useType.wireValue).apply()
    }

    fun setThemeMode(themeMode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, themeMode.wireValue).apply()
    }

    fun setTextScaleMode(textScaleMode: TextScaleMode) {
        prefs.edit().putString(KEY_TEXT_SCALE, textScaleMode.wireValue).apply()
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
    }

    fun setTutorialSeen(seen: Boolean) {
        prefs.edit().putBoolean(KEY_TUTORIAL_DONE, seen).apply()
    }

    companion object {
        private const val PREFS_NAME = "freshshelf_preferences"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_USE_TYPE = "use_type"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_TUTORIAL_DONE = "tutorial_done"
    }
}
