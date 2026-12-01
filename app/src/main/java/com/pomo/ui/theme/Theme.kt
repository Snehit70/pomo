package com.pomo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

public enum class ThemeMode { System, Light, Dark, Midnight }

public data class PomoColors(
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val outlineStrong: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val onSurfaceFaint: Color,
    val focus: Color,
    val breakColor: Color,
    val accent: Color,
    val success: Color,
    val warn: Color,
    val danger: Color,
    val isDark: Boolean,
    // Content drawn on a focus/accent fill (FAB icon, switch thumb, filled buttons).
    val onAccent: Color = Color.White,
)

public val DarkPomoColors: PomoColors =
    PomoColors(
        bg = DarkBg,
        surface = DarkSurface,
        surfaceElevated = DarkSurfaceElevated,
        outline = DarkOutline,
        outlineStrong = DarkOutlineStrong,
        onSurface = DarkOnSurface,
        onSurfaceMuted = DarkOnSurfaceMuted,
        onSurfaceFaint = DarkOnSurfaceFaint,
        focus = FocusDark,
        breakColor = BreakDark,
        accent = AccentDark,
        success = SuccessDark,
        warn = WarnDark,
        danger = DangerDark,
        isDark = true,
    )

public val LightPomoColors: PomoColors =
    PomoColors(
        bg = LightBg,
        surface = LightSurface,
        surfaceElevated = LightSurfaceElevated,
        outline = LightOutline,
        outlineStrong = LightOutlineStrong,
        onSurface = LightOnSurface,
        onSurfaceMuted = LightOnSurfaceMuted,
        onSurfaceFaint = LightOnSurfaceFaint,
        focus = FocusLight,
        breakColor = BreakLight,
        accent = AccentLight,
        success = SuccessLight,
        warn = WarnLight,
        danger = DangerLight,
        isDark = false,
    )

public val MidnightPomoColors: PomoColors =
    PomoColors(
        bg = MidnightBg,
        surface = MidnightSurface,
        surfaceElevated = MidnightSurfaceElevated,
        outline = MidnightOutline,
        outlineStrong = MidnightOutlineStrong,
        onSurface = MidnightOnSurface,
        onSurfaceMuted = MidnightOnSurfaceMuted,
        onSurfaceFaint = MidnightOnSurfaceFaint,
        focus = MidnightGlow,
        breakColor = MidnightGlow,
        accent = MidnightGlow,
        success = MidnightSuccess,
        warn = MidnightWarn,
        danger = MidnightDanger,
        isDark = true,
        onAccent = MidnightOnGlow,
    )

/** Resolves the palette for a theme preference; System follows the device's dark setting. */
public fun ThemeMode.pomoColors(systemIsDark: Boolean): PomoColors =
    when (this) {
        ThemeMode.Dark -> DarkPomoColors
        ThemeMode.Light -> LightPomoColors
        ThemeMode.Midnight -> MidnightPomoColors
        ThemeMode.System -> if (systemIsDark) DarkPomoColors else LightPomoColors
    }

public val LocalPomoColors: androidx.compose.runtime.ProvidableCompositionLocal<PomoColors> =
    staticCompositionLocalOf { DarkPomoColors }

public fun PomoColors.toMaterialScheme(): androidx.compose.material3.ColorScheme =
    if (isDark) {
        darkColorScheme(
            primary = focus,
            onPrimary = onAccent,
            primaryContainer = focus.copy(alpha = 0.18f),
            onPrimaryContainer = focus,
            secondary = breakColor,
            onSecondary = Color(0xFF002A26),
            secondaryContainer = breakColor.copy(alpha = 0.18f),
            onSecondaryContainer = breakColor,
            tertiary = accent,
            onTertiary = Color.Black,
            tertiaryContainer = accent.copy(alpha = 0.18f),
            onTertiaryContainer = accent,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = onSurfaceMuted,
            // No warm tint at elevation. M3 defaults surfaceTint to primary (signal red),
            // which bleeds maroon into dialogs/menus/sheets. Neutralize it app-wide.
            surfaceTint = Color.Transparent,
            outline = outline,
            outlineVariant = outline,
            error = danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = focus,
            onPrimary = onAccent,
            primaryContainer = focus.copy(alpha = 0.14f),
            onPrimaryContainer = focus,
            secondary = breakColor,
            onSecondary = Color.White,
            secondaryContainer = breakColor.copy(alpha = 0.14f),
            onSecondaryContainer = breakColor,
            tertiary = accent,
            onTertiary = onAccent,
            tertiaryContainer = accent.copy(alpha = 0.14f),
            onTertiaryContainer = accent,
            background = bg,
            onBackground = onSurface,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = onSurfaceMuted,
            // No warm tint at elevation. M3 defaults surfaceTint to primary (signal red),
            // which bleeds maroon into dialogs/menus/sheets. Neutralize it app-wide.
            surfaceTint = Color.Transparent,
            outline = outline,
            outlineVariant = outline,
            error = danger,
            onError = Color.White,
        )
    }

@Composable
public fun PomoTheme(
    mode: ThemeMode = ThemeMode.System,
    systemIsDark: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val pomoColors = mode.pomoColors(systemIsDark)
    androidx.compose.runtime.CompositionLocalProvider(LocalPomoColors provides pomoColors) {
        MaterialTheme(
            colorScheme = pomoColors.toMaterialScheme(),
            typography = PomoTypography,
            shapes = PomoShapes,
            content = content,
        )
    }
}

public object PomoTokens {
    public val colors: PomoColors
        @Composable get() = LocalPomoColors.current
}
