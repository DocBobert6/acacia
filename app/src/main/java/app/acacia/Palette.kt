package app.acacia

import androidx.compose.ui.graphics.Color

/**
 * Actual Safari / iOS 27 semantic palette (decided 2026-12-31).
 * Material is Otto blur glass/frost, never Liquid Glass. Build 1 uses the
 * matched translucent Otto recipe; live blur over the WPE SurfaceView is
 * the Build 6 proof, with this recipe as the honest fallback.
 */
data class BrowserPalette(
    val background: Color,
    val groupedBackground: Color,
    val label: Color,
    val secondaryLabel: Color,
    val separator: Color,
    val systemBlue: Color,
    val frost: Color,
    val frostEdge: Color,
)

val LightPalette = BrowserPalette(
    background = Color(0xFFFFFFFF),
    groupedBackground = Color(0xFFF2F2F7),
    label = Color(0xFF000000),
    secondaryLabel = Color(0x993C3C43),
    separator = Color(0x4A3C3C43),
    systemBlue = Color(0xFF0088FF),
    frost = Color(0xD9FFFFFF),
    frostEdge = Color(0x1F000000),
)

val DarkPalette = BrowserPalette(
    background = Color(0xFF000000),
    groupedBackground = Color(0xFF1C1C1E),
    label = Color(0xFFFFFFFF),
    secondaryLabel = Color(0x99EBEBF5),
    separator = Color(0x99545458),
    systemBlue = Color(0xFF0091FF),
    frost = Color(0xCC1C1C1E),
    frostEdge = Color(0x33FFFFFF),
)
