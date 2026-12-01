package com.pomo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.pomo.R

public val Inter: FontFamily =
    FontFamily(
        Font(R.font.inter_regular, FontWeight.Normal),
        Font(R.font.inter_medium, FontWeight.Medium),
        Font(R.font.inter_semibold, FontWeight.SemiBold),
        Font(R.font.inter_bold, FontWeight.Bold),
    )

public val JetBrainsMono: FontFamily =
    FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    )

/** Midnight's single voice: a wide geometric sans for display, digits, labels and body. */
public val Sora: FontFamily =
    FontFamily(
        Font(R.font.sora_regular, FontWeight.Normal),
        Font(R.font.sora_medium, FontWeight.Medium),
        Font(R.font.sora_semibold, FontWeight.SemiBold),
        Font(R.font.sora_bold, FontWeight.Bold),
        Font(R.font.sora_extrabold, FontWeight.ExtraBold),
    )

private const val FEATURE_TNUM: String = "tnum"

/** Tabular numbers; consume on any timer or stats numeric display. */
public val TimerTextStyle: TextStyle =
    TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 72.sp,
        letterSpacing = (-0.02f).em,
        fontFeatureSettings = FEATURE_TNUM,
    )

public val TimerTextStyleCompact: TextStyle = TimerTextStyle.copy(fontSize = 56.sp)

/** Hero digits on the Timer screen — full instrument readout. */
public val TimerHeroStyle: TextStyle =
    TimerTextStyle.copy(
        fontSize = 96.sp,
        letterSpacing = (-0.04f).em,
    )

/** The fractional-second field beside the hero digits. */
public val TimerMsStyle: TextStyle =
    TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        letterSpacing = (-0.02f).em,
        fontFeatureSettings = FEATURE_TNUM,
    )

public val PomoTypography: Typography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                letterSpacing = (-0.01f).em,
            ),
        displayMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                letterSpacing = (-0.01f).em,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                letterSpacing = (-0.005f).em,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Normal,
                fontSize = 13.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = Inter,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.12f.em,
            ),
    )

/**
 * Per-theme type voice. [typography] feeds MaterialTheme; the rest covers what Material has no
 * slot for: timer readouts and numeric figures. Code and identifiers (URLs, keys, commands)
 * stay on [JetBrainsMono] in every theme; [numeric] is for numbers people read as values.
 */
@Immutable
public data class PomoType(
    val typography: Typography,
    val numeric: FontFamily,
    val timer: TextStyle,
    val hero: TextStyle,
    val ms: TextStyle,
    /** Face for compact figures in tables and stat tiles (ranks, minutes, counts). */
    val figures: FontFamily = FontFamily.Monospace,
)

public val SlateType: PomoType =
    PomoType(
        typography = PomoTypography,
        numeric = JetBrainsMono,
        timer = TimerTextStyle,
        hero = TimerHeroStyle,
        ms = TimerMsStyle,
    )

private val MidnightTimerStyle: TextStyle =
    TextStyle(
        fontFamily = Sora,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 72.sp,
        letterSpacing = (-0.01f).em,
        fontFeatureSettings = FEATURE_TNUM,
    )

private fun TextStyle.sora(
    weight: FontWeight? = null,
    tracking: Float? = null,
): TextStyle =
    copy(
        fontFamily = Sora,
        fontWeight = weight ?: fontWeight,
        letterSpacing = tracking?.em ?: letterSpacing,
    )

/** Sora sets wider than Inter, so body and label sizes come down half a step. */
private fun TextStyle.soraBody(): TextStyle = sora().copy(fontSize = (fontSize.value - 0.5f).sp)

public val MidnightTypography: Typography =
    Typography(
        displayLarge = PomoTypography.displayLarge.sora(FontWeight.ExtraBold, -0.02f),
        displayMedium = PomoTypography.displayMedium.sora(FontWeight.ExtraBold, -0.02f),
        headlineLarge = PomoTypography.headlineLarge.sora(FontWeight.Bold, -0.01f),
        displaySmall = PomoTypography.displaySmall.sora(FontWeight.ExtraBold, -0.02f),
        headlineMedium = PomoTypography.headlineMedium.sora(FontWeight.Bold, -0.01f),
        headlineSmall = PomoTypography.headlineSmall.sora(FontWeight.Bold, -0.01f),
        titleLarge = PomoTypography.titleLarge.sora(FontWeight.Bold, -0.005f),
        titleMedium = PomoTypography.titleMedium.sora(FontWeight.SemiBold),
        titleSmall = PomoTypography.titleSmall.sora(FontWeight.SemiBold),
        bodyLarge = PomoTypography.bodyLarge.soraBody(),
        bodyMedium = PomoTypography.bodyMedium.soraBody(),
        bodySmall = PomoTypography.bodySmall.soraBody(),
        labelLarge = PomoTypography.labelLarge.soraBody().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = PomoTypography.labelMedium.soraBody().copy(fontWeight = FontWeight.SemiBold),
        labelSmall = PomoTypography.labelSmall.soraBody().copy(letterSpacing = 0.16f.em),
    )

public val MidnightType: PomoType =
    PomoType(
        typography = MidnightTypography,
        numeric = Sora,
        figures = Sora,
        timer = MidnightTimerStyle,
        hero =
            MidnightTimerStyle.copy(
                fontSize = 92.sp,
                letterSpacing = (-0.005f).em,
                // The readout emits light: a cyan bloom around the digits.
                shadow = Shadow(color = MidnightGlow.copy(alpha = 0.75f), offset = Offset.Zero, blurRadius = 36f),
            ),
        ms =
            TextStyle(
                fontFamily = Sora,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                fontFeatureSettings = FEATURE_TNUM,
            ),
    )

public val LocalPomoType: androidx.compose.runtime.ProvidableCompositionLocal<PomoType> =
    staticCompositionLocalOf { SlateType }

/** Font for numbers read as values (durations, counts, versions) in the active theme. */
public val PomoNumeric: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalPomoType.current.numeric

/** Face for compact figures in tables and stat tiles; system monospace outside Midnight. */
public val PomoFigures: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalPomoType.current.figures
