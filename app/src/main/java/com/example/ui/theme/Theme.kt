package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FreshShelfDarkColorScheme = darkColorScheme(
    primary = DarkBrand,
    onPrimary = DarkOnBrand,
    primaryContainer = BrandTealDark,
    onPrimaryContainer = BrandTealSoft,
    secondary = DarkAmber,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = DarkAmber,
    error = DarkRed,
    onError = DarkCanvas,
    errorContainer = DarkRedContainer,
    onErrorContainer = DarkRed,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder,
    outlineVariant = DarkSurfaceHigh,
)

private val FreshShelfLightColorScheme = lightColorScheme(
    primary = BrandTeal,
    onPrimary = SurfaceCard,
    primaryContainer = BrandTealSoft,
    onPrimaryContainer = BrandTealDark,
    secondary = ExpiryAmber,
    onSecondary = SurfaceCard,
    secondaryContainer = ExpiryAmberContainer,
    onSecondaryContainer = ExpiryAmber,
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
    outline = BorderHairline,
    outlineVariant = SurfaceSubtle,
)

val FreshShelfShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun FreshShelfTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) FreshShelfDarkColorScheme else FreshShelfLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = FreshShelfShapes,
        content = content,
    )
}
