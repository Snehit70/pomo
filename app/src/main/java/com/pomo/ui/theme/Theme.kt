package com.pomo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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

/**
 * Everything a theme decides. Light and Dark share the slate look (Inter, JetBrains Mono, flat
 * ground); Midnight swaps type, corners, ground and glow as well as color.
 */
@Immutable
public data class PomoStyle(
    val colors: PomoColors,
    val type: PomoType,
    val radii: PomoRadii,
    val effects: PomoEffects,
) {
    val shapes: Shapes = radii.toShapes()
}

public val DarkPomoStyle: PomoStyle = PomoStyle(DarkPomoColors, SlateType, SlateRadii, DarkPomoColors.flatEffects())
public val LightPomoStyle: PomoStyle = PomoStyle(LightPomoColors, SlateType, SlateRadii, LightPomoColors.flatEffects())
public val MidnightPomoStyle: PomoStyle = PomoStyle(MidnightPomoColors, MidnightType, MidnightRadii, MidnightEffects)

/** Resolves the full style for a theme preference; System follows the device's dark setting. */
public fun ThemeMode.pomoStyle(systemIsDark: Boolean): PomoStyle =
    when (this) {
        ThemeMode.Dark -> DarkPomoStyle
        ThemeMode.Light -> LightPomoStyle
        ThemeMode.Midnight -> MidnightPomoStyle
        ThemeMode.System -> if (systemIsDark) DarkPomoStyle else LightPomoStyle
    }

public fun ThemeMode.pomoColors(systemIsDark: Boolean): PomoColors = pomoStyle(systemIsDark).colors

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
    val style = mode.pomoStyle(systemIsDark)
    androidx.compose.runtime.CompositionLocalProvider(
        LocalPomoColors provides style.colors,
        LocalPomoType provides style.type,
        LocalPomoRadii provides style.radii,
        LocalPomoEffects provides style.effects,
    ) {
        MaterialTheme(
            colorScheme = style.colors.toMaterialScheme(),
            typography = style.type.typography,
            shapes = style.shapes,
            content = content,
        )
    }
}

public object PomoTokens {
    public val colors: PomoColors
        @Composable get() = LocalPomoColors.current

    public val type: PomoType
        @Composable get() = LocalPomoType.current

    public val radii: PomoRadii
        @Composable get() = LocalPomoRadii.current

    public val effects: PomoEffects
        @Composable get() = LocalPomoEffects.current
}
