package com.pomo.ui.theme

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What a theme does beyond color, type and shape.
 *
 * - [glow]: accents emit light (blurred halos, bloom on the timer).
 * - [backdrop]: the screen ground; a flat color or a gradient.
 * - [accentBrush]: fill for accent bars and the primary control.
 * - [panels]: grouped content sits on translucent outlined cards instead of the bare ground.
 */
@Immutable
public data class PomoEffects(
    val glow: Boolean,
    val backdrop: Brush,
    val accentBrush: Brush,
    val panels: Boolean,
)

public fun PomoColors.flatEffects(): PomoEffects =
    PomoEffects(glow = false, backdrop = SolidColor(bg), accentBrush = SolidColor(accent), panels = false)

public val MidnightEffects: PomoEffects =
    PomoEffects(
        glow = true,
        backdrop = Brush.verticalGradient(listOf(MidnightBackdropTop, MidnightBg, MidnightBackdropBottom)),
        accentBrush = Brush.horizontalGradient(listOf(MidnightTeal, MidnightGlow)),
        panels = true,
    )

public val LocalPomoEffects: androidx.compose.runtime.ProvidableCompositionLocal<PomoEffects> =
    staticCompositionLocalOf { DarkPomoColors.flatEffects() }

/** Paints the theme's screen ground. Use on every screen root instead of a flat background. */
@Composable
public fun Modifier.pomoBackdrop(): Modifier = background(LocalPomoEffects.current.backdrop)

/** Wraps grouped content in a translucent outlined card when the theme uses panels; else no-op. */
@Composable
public fun Modifier.pomoPanel(): Modifier {
    if (!LocalPomoEffects.current.panels) return this
    val colors = PomoTokens.colors
    val shape = RoundedCornerShape(PomoRadius.Lg)
    return this
        .clip(shape)
        .background(colors.surface.copy(alpha = PANEL_ALPHA))
        .border(1.dp, colors.outline, shape)
}

private const val PANEL_ALPHA = 0.62f

/** Card fill: a translucent panel over the Midnight gradient, the plain surface elsewhere. */
public val PomoCardFill: Color
    @Composable
    @ReadOnlyComposable
    get() {
        val surface = LocalPomoColors.current.surface
        return if (LocalPomoEffects.current.panels) surface.copy(alpha = PANEL_ALPHA) else surface
    }

/** Fill for a chart's peak bar: Midnight's teal-to-cyan gradient, the flat accent elsewhere. */
public val PomoPeakBrush: Brush
    @Composable
    @ReadOnlyComposable
    get() =
        if (LocalPomoEffects.current.glow) {
            Brush.verticalGradient(listOf(MidnightGlow, MidnightTeal))
        } else {
            SolidColor(LocalPomoColors.current.accent)
        }

/** Colour for ordinary chart bars: Midnight tints them teal, other themes keep [flat]. */
@Composable
@ReadOnlyComposable
public fun pomoChartBar(flat: Color): Color = if (LocalPomoEffects.current.glow) MidnightTeal.copy(alpha = 0.7f) else flat

/** Gives an outline-only group the translucent panel fill in Midnight; no-op elsewhere. */
@Composable
public fun Modifier.pomoPanelFill(): Modifier =
    if (LocalPomoEffects.current.panels) background(LocalPomoColors.current.surface.copy(alpha = PANEL_ALPHA)) else this

/** Adds the 1dp panel edge in Midnight; no-op elsewhere. */
@Composable
public fun Modifier.pomoEdge(shape: Shape): Modifier =
    if (LocalPomoEffects.current.panels) border(1.dp, LocalPomoColors.current.outline, shape) else this

/** A soft halo of [color] behind the element, when the active theme glows. */
@Composable
public fun Modifier.pomoGlow(
    cornerRadius: Dp,
    color: Color = PomoTokens.colors.accent,
    blur: Dp = 16.dp,
    alpha: Float = 0.55f,
): Modifier = if (LocalPomoEffects.current.glow) glow(color.copy(alpha = alpha), cornerRadius, blur) else this

/** Draws a blurred rounded rect of [color] behind the content, [blur] wide. */
public fun Modifier.glow(
    color: Color,
    cornerRadius: Dp,
    blur: Dp,
): Modifier =
    drawBehind {
        val blurPx = blur.toPx().coerceAtLeast(1f)
        val corner = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            drawIntoCanvas { canvas ->
                val paint = Paint()
                paint.asFrameworkPaint().apply {
                    isAntiAlias = true
                    this.color = color.toArgb()
                    maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(0f, 0f, size.width, size.height, corner, corner, paint)
            }
        } else {
            // Mask filters need API 28 under hardware rendering; stack faint widening rects instead.
            val steps = 4
            for (i in steps downTo 1) {
                val spread = blurPx * i / steps
                drawRoundRect(
                    color = color.copy(alpha = color.alpha * 0.3f),
                    topLeft = androidx.compose.ui.geometry.Offset(-spread, -spread),
                    size = androidx.compose.ui.geometry.Size(size.width + spread * 2, size.height + spread * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner + spread),
                )
            }
        }
    }

/**
 * Concentric rings and a radial bloom centred on the element, after the Midnight Glow
 * reference. [intensity] in 0..1 brightens it, so the screen glows harder as a session runs down.
 */
public fun Modifier.glowRings(
    color: Color,
    inner: Color,
    intensity: Float,
    radius: Dp,
): Modifier =
    drawBehind {
        val r = radius.toPx()
        val level = intensity.coerceIn(0f, 1f)
        drawCircle(
            brush =
                Brush.radialGradient(
                    0f to color.copy(alpha = 0.16f + 0.26f * level),
                    0.35f to inner.copy(alpha = 0.10f + 0.12f * level),
                    1f to Color.Transparent,
                    center = center,
                    radius = r,
                ),
            radius = r,
        )
        val rings = 7
        val stroke = Stroke(width = 1.dp.toPx())
        for (i in 1..rings) {
            val fade = 1f - i / (rings + 1f)
            drawCircle(
                color = color.copy(alpha = (0.04f + 0.08f * level) * fade),
                radius = r * i / rings,
                style = stroke,
            )
        }
    }
