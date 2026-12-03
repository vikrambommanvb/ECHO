package com.echo.app.core.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.echo.app.R
import com.echo.app.core.tokens.EchoColors

@OptIn(ExperimentalTextApi::class)
val InterTightFontFamily = FontFamily(
    Font(
        resId = R.font.inter_tight_variable,
        weight = FontWeight.Light,
        variationSettings = FontVariation.Settings(FontVariation.weight(300)),
    ),
    Font(
        resId = R.font.inter_tight_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400)),
    ),
    Font(
        resId = R.font.inter_tight_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        resId = R.font.inter_tight_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

val EchoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
        color = EchoColors.TextPrimary,
    ),
    displayMedium = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp,
        color = EchoColors.TextPrimary,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
        color = EchoColors.TextPrimary,
    ),
    titleLarge = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp,
        color = EchoColors.TextPrimary,
    ),
    titleMedium = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = EchoColors.TextPrimary,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = EchoColors.TextPrimary,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = EchoColors.TextSecondary,
    ),
    labelLarge = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        color = EchoColors.TextPrimary,
    ),
    labelMedium = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = EchoColors.TextSecondary,
    ),
    // Tracked uppercase micro-label style
    labelSmall = TextStyle(
        fontFamily = InterTightFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
        color = EchoColors.TextSecondary,
    ),
)

private val EchoColorScheme = darkColorScheme(
    primary = EchoColors.TextPrimary,
    onPrimary = EchoColors.Background,
    primaryContainer = EchoColors.SurfaceGlassStrong,
    onPrimaryContainer = EchoColors.TextPrimary,
    secondary = EchoColors.TextSecondary,
    onSecondary = EchoColors.Background,
    secondaryContainer = EchoColors.SurfaceElevated,
    onSecondaryContainer = EchoColors.TextPrimary,
    tertiary = EchoColors.TextTertiary,
    onTertiary = EchoColors.TextPrimary,
    background = EchoColors.Background,
    onBackground = EchoColors.TextPrimary,
    surface = EchoColors.Surface,
    onSurface = EchoColors.TextPrimary,
    surfaceVariant = EchoColors.SurfaceElevated,
    onSurfaceVariant = EchoColors.TextSecondary,
    outline = EchoColors.Border,
    outlineVariant = EchoColors.BorderSubtle,
    error = EchoColors.TextPrimary,
    onError = EchoColors.Background,
)

val LocalReduceMotion = staticCompositionLocalOf { false }
val LocalReducedGlass = staticCompositionLocalOf { false }

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun EchoTheme(
    reducedGlassOverride: Boolean = false,
    content: @Composable () -> Unit,
) {
    val reduceMotion = rememberSystemReduceMotion()
    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalReducedGlass provides reducedGlassOverride,
    ) {
        MaterialTheme(
            colorScheme = EchoColorScheme,
            typography = EchoTypography,
            content = content,
        )
    }
}
