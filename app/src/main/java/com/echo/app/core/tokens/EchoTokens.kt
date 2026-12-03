package com.echo.app.core.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Monochrome design tokens for Echo.
 * Every color, radius, spacing, and motion timing in the app derives from this file.
 */
object EchoColors {
    val Background = Color(0xFF0A0A0B)
    val Surface = Color(0xFF131315)
    val SurfaceElevated = Color(0xFF1A1A1D)

    // Translucent glass layers (6-10% white over blur)
    val SurfaceGlass = Color(0x14FFFFFF) // ~8% white
    val SurfaceGlassSubtle = Color(0x0FFFFFFF) // ~6% white
    val SurfaceGlassStrong = Color(0x1AFFFFFF) // 10% white
    val SurfaceGlassFallback = Color(0x14FFFFFF) // ~8% charcoal-white fill

    // Top specular rim & hairline border (10-14% white)
    val SpecularRimTop = Color(0x38FFFFFF) // ~22% top-edge specular highlight
    val Border = Color(0x1FFFFFFF) // ~12% white 1dp hairline
    val BorderSubtle = Color(0x14FFFFFF) // ~8% white inner divider
    val BorderStrong = Color(0x29FFFFFF) // ~16% white emphasized rim
    val BevelTop = Color(0x33FFFFFF) // 20% top bevel edge
    val BevelBottom = Color(0x0DFFFFFF) // 5% bottom bevel fade

    // Typography hierarchy via opacity & value (monochrome only)
    val TextPrimary = Color(0xFFF5F5F6)
    val TextSecondary = Color(0xFF9A9AA0)
    val TextTertiary = Color(0xFF5E5E64)

    // Pill active & interactive fills (monochrome)
    val PillLight = Color(0xFFF5F5F6)
    val PillLightText = Color(0xFF0A0A0B)
    val ActiveGlassCapsule = Color(0x24FFFFFF)
    val Scrim = Color(0xB30A0A0B)

    // Semantic monochrome emphasis (no forbidden hues)
    val DangerFill = Color(0x1FFFFFFF)
    val DangerBorder = Color(0x4DF5F5F6)

    // GLOW COLOR PLACEHOLDER; the user will pick the final color later.
    // Used on the Home figure orb.
    val HologramGlow = Color(0xCCFFFFFF) // #FFFFFF at 80%
}

object EchoSpacing {
    val Xxs = 4.dp
    val Xs = 8.dp
    val Sm = 12.dp
    val Md = 16.dp
    val Lg = 24.dp
    val Xl = 32.dp
    val Xxl = 48.dp
}

object EchoRadii {
    val Card = 28.dp
    val Pill = 999.dp
    val Chip = 16.dp
    val Input = 16.dp
}

object EchoShapes {
    val Card = RoundedCornerShape(EchoRadii.Card)
    val Pill = RoundedCornerShape(EchoRadii.Pill)
    val Chip = RoundedCornerShape(EchoRadii.Chip)
    val Input = RoundedCornerShape(EchoRadii.Input)
    val Sheet = RoundedCornerShape(topStart = EchoRadii.Card, topEnd = EchoRadii.Card)
}

object EchoMotion {
    const val EnterDurationMs = 320
    const val ExitDurationMs = 220
    const val StaggerStepMs = 45
    const val PressScale = 0.97f
    val SlideDistance = 10.dp
    val EaseOutCubic: Easing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
    val FastOutSlowIn: Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
}
