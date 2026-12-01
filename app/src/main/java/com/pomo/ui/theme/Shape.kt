package com.pomo.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Per-theme corner scale. [control] is the shape of the primary round control (play/pause). */
@Immutable
public data class PomoRadii(
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val pill: Dp = 999.dp,
    val control: Shape,
    val scale: Float = 1f,
)

public val SlateRadii: PomoRadii = PomoRadii(sm = 8.dp, md = 14.dp, lg = 20.dp, control = CircleShape)

/** Midnight rounds harder, toward the soft squares of its reference swatches. */
public val MidnightRadii: PomoRadii =
    PomoRadii(sm = 12.dp, md = 18.dp, lg = 26.dp, control = RoundedCornerShape(24.dp), scale = 1.4f)

public val LocalPomoRadii: androidx.compose.runtime.ProvidableCompositionLocal<PomoRadii> =
    staticCompositionLocalOf { SlateRadii }

/** Corner radii of the active theme. Read inside composition. */
public object PomoRadius {
    public val Sm: Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalPomoRadii.current.sm
    public val Md: Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalPomoRadii.current.md
    public val Lg: Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalPomoRadii.current.lg
    public val Pill: Dp
        @Composable
        @ReadOnlyComposable
        get() = LocalPomoRadii.current.pill
}

/** A one-off corner radius, scaled to the active theme's corner scale. */
public val Dp.themed: Dp
    @Composable
    @ReadOnlyComposable
    get() = this * LocalPomoRadii.current.scale

public fun PomoRadii.toShapes(): Shapes =
    Shapes(
        extraSmall = RoundedCornerShape(sm),
        small = RoundedCornerShape(sm),
        medium = RoundedCornerShape(md),
        large = RoundedCornerShape(lg),
        extraLarge = RoundedCornerShape(lg),
    )

public val PomoShapes: Shapes = SlateRadii.toShapes()
