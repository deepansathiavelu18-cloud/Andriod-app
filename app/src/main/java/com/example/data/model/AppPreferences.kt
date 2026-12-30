package com.example.data.model

enum class AppLanguage(val code: String, val nativeLabel: String) {
    ENGLISH("en", "English"),
    TAMIL("ta", "தமிழ்");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

enum class UseType(val wireValue: String) {
    SHOP("shop"),
    PHARMACY("pharmacy"),
    RESTAURANT("restaurant"),
    HOME("home");

    val skipsRoleSelection: Boolean
        get() = this == HOME

    companion object {
        fun fromWireValue(value: String?): UseType =
            entries.find { it.wireValue.equals(value, ignoreCase = true) } ?: SHOP
    }
}

enum class ThemeMode(val wireValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromWireValue(value: String?): ThemeMode =
            entries.find { it.wireValue.equals(value, ignoreCase = true) } ?: SYSTEM
    }
}

enum class TextScaleMode(val wireValue: String, val multiplier: Float) {
    NORMAL("normal", 1.0f),
    LARGE("large", 1.15f),
    EXTRA_LARGE("extra_large", 1.3f);

    companion object {
        fun fromWireValue(value: String?): TextScaleMode =
            entries.find { it.wireValue.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val useType: UseType = UseType.SHOP,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val textScaleMode: TextScaleMode = TextScaleMode.NORMAL,
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenTutorial: Boolean = false,
)
