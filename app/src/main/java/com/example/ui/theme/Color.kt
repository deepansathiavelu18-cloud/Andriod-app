package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ShelfKeep brand palette — deep cobalt slate + warm marigold terracotta + botanical emerald
val BrandCobalt = Color(0xFF1B4D7A)
val BrandCobaltDark = Color(0xFF103354)
val BrandCobaltSoft = Color(0xFFD6E7F7)
val BrandCobaltTint = Color(0xFFEDF4FB)
val BrandMarigold = Color(0xFFC8641C)
val BrandMarigoldSoft = Color(0xFFFEE8D6)

// Backward-compatible aliases so secondary screens inherit the new cobalt identity seamlessly
val BrandTeal = BrandCobalt
val BrandTealDark = BrandCobaltDark
val BrandTealSoft = BrandCobaltSoft
val BrandTealTint = BrandCobaltTint

// Light tonal surface hierarchy (Material Design 3)
val SurfaceCanvas = Color(0xFFF5F7FA)
val SurfaceCard = Color(0xFFFFFFFF)
val SurfaceLow = Color(0xFFF0F3F8)
val SurfaceSubtle = Color(0xFFE9EEF5)
val SurfaceHigh = Color(0xFFE1E8F1)
val SurfaceHighest = Color(0xFFD7E0EC)
val BorderHairline = Color(0xFFCBD5E1)
val BorderSubtle = Color(0xFFE2E8F0)

val InkPrimary = Color(0xFF111A24)
val InkSecondary = Color(0xFF445364)
val InkMuted = Color(0xFF64748B)

// Expiry semantic accents (always paired with icon + text — never colour alone)
val ExpiryRed = Color(0xFFB42318)
val ExpiryRedContainer = Color(0xFFFEE4E2)
val ExpiryAmber = Color(0xFFB54708)
val ExpiryAmberContainer = Color(0xFFFEF0C7)
val SafeGreen = Color(0xFF146C43)
val SafeGreenContainer = Color(0xFFDDF5E9)
val InfoBlue = Color(0xFF1B4D7A)
val InfoBlueContainer = Color(0xFFDDEBF8)

val ManagerBadgeBg = BrandCobalt
val ManagerBadgeFg = Color(0xFFFFFFFF)
val StaffBadgeBg = BrandCobaltSoft
val StaffBadgeFg = BrandCobaltDark

// Dark tonal surface hierarchy (high-contrast WCAG-friendly Material Design 3)
val DarkCanvas = Color(0xFF0E141B)
val DarkSurface = Color(0xFF141C25)
val DarkSurfaceLow = Color(0xFF18222D)
val DarkSurfaceContainer = Color(0xFF1E2936)
val DarkSurfaceHigh = Color(0xFF253342)
val DarkSurfaceHighest = Color(0xFF2D3D4F)
val DarkBorder = Color(0xFF35475C)
val DarkBorderSubtle = Color(0xFF243242)

val DarkBrand = Color(0xFF8FC2F0)
val DarkOnBrand = Color(0xFF062847)
val DarkBrandContainer = Color(0xFF123B5E)
val DarkOnBrandContainer = Color(0xFFD6E7F7)
val DarkMarigold = Color(0xFFF4A261)
val DarkMarigoldContainer = Color(0xFF47270F)

val DarkInkPrimary = Color(0xFFEAF0F6)
val DarkInkSecondary = Color(0xFFA5B5C7)

val DarkAmberContainer = Color(0xFF42290A)
val DarkAmber = Color(0xFFFDB022)
val DarkRedContainer = Color(0xFF471814)
val DarkRed = Color(0xFFFDA29B)
val DarkSafeGreenContainer = Color(0xFF0E3925)
val DarkSafeGreen = Color(0xFF75E0A7)
val DarkInfoBlueContainer = Color(0xFF133350)
val DarkInfoBlue = Color(0xFF9AC8F2)
