package com.example.disastermesh.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val CyberCommandDarkScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF031522),
    primaryContainer = MeshSkyContainer,
    onPrimaryContainer = MeshSkyInk,
    secondary = SafeEmerald,
    onSecondary = Color(0xFF022117),
    secondaryContainer = SafeBadgeBg,
    onSecondaryContainer = SafeBadgeText,
    tertiary = MedicalOrange,
    onTertiary = Color.White,
    error = SosCrimson,
    onError = Color.White,
    errorContainer = SosBadgeBg,
    onErrorContainer = SosBadgeText,
    background = CyberNavyBg,
    onBackground = SunlightInk,
    surface = CyberNavySurface,
    onSurface = SunlightInk,
    surfaceVariant = CyberNavyElevated,
    onSurfaceVariant = SunlightMuted,
    outline = SunlightOutlineStrong,
    outlineVariant = CyberGlassBorder
)

private val AccessibilityHighContrastScheme = lightColorScheme(
    primary = Color(0xFF0369A1),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF047857),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFC2410C),
    onTertiary = Color.White,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF090D14),
    surface = Color.White,
    onSurface = Color(0xFF090D14),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF334155),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF94A3B8)
)

/**
 * Disaster Mesh Material 3 theme: Futuristic Dark Navy Command UI with optional High-Contrast Sunlight mode.
 */
@Composable
fun DisasterMeshTheme(
    highContrastMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val barColor = if (highContrastMode) Color.White else CyberNavySurface
            window.statusBarColor = barColor.toArgb()
            window.navigationBarColor = barColor.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = highContrastMode
            controller.isAppearanceLightNavigationBars = highContrastMode
        }
    }

    MaterialTheme(
        colorScheme = if (highContrastMode) AccessibilityHighContrastScheme else CyberCommandDarkScheme,
        typography = DisasterMeshTypography,
        content = content
    )
}
