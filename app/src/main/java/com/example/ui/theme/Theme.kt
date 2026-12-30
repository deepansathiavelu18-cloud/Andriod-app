package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StatusColors(
    val expiredBg: Color,
    val expiredFg: Color,
    val soonBg: Color,
    val soonFg: Color,
    val safeBg: Color,
    val safeFg: Color,
    val infoBg: Color,
    val infoFg: Color,
    val moneyRiskBg: Color,
    val moneyRiskFg: Color,
)

private val LightStatusColors = StatusColors(
    expiredBg = ExpiryRedContainer,
    expiredFg = ExpiryRed,
    soonBg = ExpiryAmberContainer,
    soonFg = ExpiryAmber,
    safeBg = SafeGreenContainer,
    safeFg = SafeGreen,
    infoBg = InfoBlueContainer,
    infoFg = InfoBlue,
    moneyRiskBg = BrandMarigoldSoft,
    moneyRiskFg = BrandMarigold,
)

private val DarkStatusColors = StatusColors(
    expiredBg = DarkRedContainer,
    expiredFg = DarkRed,
    soonBg = DarkAmberContainer,
    soonFg = DarkAmber,
    safeBg = DarkSafeGreenContainer,
    safeFg = DarkSafeGreen,
    infoBg = DarkInfoBlueContainer,
    infoFg = DarkInfoBlue,
    moneyRiskBg = DarkMarigoldContainer,
    moneyRiskFg = DarkMarigold,
)

val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

private val ShelfKeepDarkColorScheme = darkColorScheme(
    primary = DarkBrand,
    onPrimary = DarkOnBrand,
    primaryContainer = DarkBrandContainer,
    onPrimaryContainer = DarkOnBrandContainer,
    secondary = DarkMarigold,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkMarigoldContainer,
    onSecondaryContainer = DarkMarigold,
    tertiary = DarkSafeGreen,
    onTertiary = DarkCanvas,
    tertiaryContainer = DarkSafeGreenContainer,
    onTertiaryContainer = DarkSafeGreen,
    error = DarkRed,
    onError = DarkCanvas,
    errorContainer = DarkRedContainer,
    onErrorContainer = DarkRed,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = Color(0xFF0A1016),
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkBorder,
    outlineVariant = DarkBorderSubtle,
)

private val ShelfKeepLightColorScheme = lightColorScheme(
    primary = BrandCobalt,
    onPrimary = SurfaceCard,
    primaryContainer = BrandCobaltSoft,
    onPrimaryContainer = BrandCobaltDark,
    secondary = BrandMarigold,
    onSecondary = SurfaceCard,
    secondaryContainer = BrandMarigoldSoft,
    onSecondaryContainer = BrandMarigold,
    tertiary = SafeGreen,
    onTertiary = SurfaceCard,
    tertiaryContainer = SafeGreenContainer,
    onTertiaryContainer = SafeGreen,
    error = ExpiryRed,
    onError = SurfaceCard,
    errorContainer = ExpiryRedContainer,
    onErrorContainer = ExpiryRed,
    background = SurfaceCanvas,
    onBackground = InkPrimary,
    surface = SurfaceCard,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceSubtle,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = BorderHairline,
    outlineVariant = BorderSubtle,
)

val ShelfKeepShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FreshShelfTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isTamil: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ShelfKeepDarkColorScheme else ShelfKeepLightColorScheme
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val typography = buildAppTypography(isTamil = isTamil)
    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = ShelfKeepShapes,
            content = content,
        )
    }
}
