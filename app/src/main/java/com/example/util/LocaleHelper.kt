package com.example.util

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.data.model.AppLanguage
import com.example.data.model.TextScaleMode
import java.util.Locale

fun Context.withLocale(language: AppLanguage): Context {
    val locale = Locale(language.code)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return createConfigurationContext(config)
}

@Composable
fun ProvideAppLocaleAndScale(
    language: AppLanguage,
    textScaleMode: TextScaleMode,
    content: @Composable () -> Unit,
) {
    val baseContext = LocalContext.current
    val baseDensity = LocalDensity.current

    val localizedContext = remember(baseContext, language) {
        baseContext.withLocale(language)
    }
    val localizedConfig = remember(localizedContext) {
        localizedContext.resources.configuration
    }
    val scaledDensity = remember(baseDensity, textScaleMode) {
        Density(
            density = baseDensity.density,
            fontScale = baseDensity.fontScale * textScaleMode.multiplier,
        )
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedConfig,
        LocalDensity provides scaledDensity,
        content = content,
    )
}
