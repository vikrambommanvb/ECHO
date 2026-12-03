package com.echo.app.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import com.echo.app.core.tokens.EchoMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.theme.LocalReducedGlass
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Shared HazeState provided by the root navigation shell so floating glass panels
 * and the pill tab bar blur live content behind them on Android 12+ (API 31+).
 */
val LocalEchoHazeState = staticCompositionLocalOf<HazeState?> { null }

fun supportsLiveGlassBlur(reducedGlassOverride: Boolean): Boolean {
    return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !reducedGlassOverride
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = EchoShapes.Card,
    fillColor: Color = EchoColors.SurfaceGlass,
    borderColor: Color = EchoColors.Border,
    blurRadius: Dp = 24.dp,
    useLiveBlur: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val reducedGlass = LocalReducedGlass.current
    val hazeState = LocalEchoHazeState.current
    val canBlur = useLiveBlur && hazeState != null && supportsLiveGlassBlur(reducedGlass)

    val glassModifier = if (canBlur) {
        Modifier
            .hazeChild(
                state = hazeState!!,
                style = HazeStyle(
                    backgroundColor = EchoColors.Surface,
                    tint = HazeTint(fillColor),
                    blurRadius = blurRadius,
                    noiseFactor = 0.025f,
                ),
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.02f),
                    ),
                ),
            )
    } else {
        // Automatic fallback for API < 31 or reduced-glass mode:
        // top-lit translucent charcoal-white fill (~8%) + specular top rim + bevel border.
        Modifier.background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.105f),
                    EchoColors.SurfaceGlassFallback.copy(alpha = 0.065f),
                    Color.White.copy(alpha = 0.035f),
                ),
            ),
        )
    }

    val bevelBorderBrush = Brush.verticalGradient(
        colors = listOf(
            EchoColors.BevelTop,
            borderColor,
            EchoColors.BevelBottom,
        ),
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(glassModifier)
            .border(width = 1.dp, brush = bevelBorderBrush, shape = shape)
            .drawBehind {
                // Crisp specular top rim light catching the upper edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            EchoColors.SpecularRimTop,
                            Color.Transparent,
                        ),
                    ),
                    start = Offset(size.width * 0.10f, 1.2f),
                    end = Offset(size.width * 0.90f, 1.2f),
                    strokeWidth = 1.6f,
                )
            }
            .then(clickableModifier),
        content = content,
    )
}

@Composable
fun GlassModalDragHandle(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .width(36.dp)
            .height(4.dp)
            .clip(EchoShapes.Pill)
            .background(Color.White.copy(alpha = 0.24f)),
    )
}

@Composable
fun GlassShimmerBox(
    modifier: Modifier = Modifier,
    height: Dp = 64.dp,
    shape: Shape = EchoShapes.Card,
) {
    val reduceMotion = LocalReduceMotion.current
    val shimmerAlpha = if (reduceMotion) {
        0.08f
    } else {
        val transition = rememberInfiniteTransition(label = "glassShimmer")
        val value by transition.animateFloat(
            initialValue = 0.05f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "shimmerAlpha",
        )
        value
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(Color.White.copy(alpha = shimmerAlpha))
            .border(1.dp, EchoColors.BorderSubtle, shape),
    )
}

@Composable
fun GlassErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = EchoShapes.Chip,
        fillColor = EchoColors.SurfaceGlassStrong,
        borderColor = EchoColors.BorderStrong,
        useLiveBlur = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EchoSpacing.Md, vertical = EchoSpacing.Sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = EchoColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.width(EchoSpacing.Xs))
                Surface(
                    shape = EchoShapes.Pill,
                    color = EchoColors.SurfaceGlassStrong,
                    border = BorderStroke(1.dp, EchoColors.Border),
                    modifier = Modifier.clickable(role = Role.Button, onClick = onRetry),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = EchoIcons.Retry,
                            contentDescription = "Retry",
                            tint = EchoColors.TextPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }
                }
            }
            if (onDismiss != null) {
                Spacer(modifier = Modifier.width(EchoSpacing.Xxs))
                GlassIconButton(
                    icon = EchoIcons.Close,
                    contentDescription = "Dismiss",
                    onClick = onDismiss,
                    size = 36.dp,
                )
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        useLiveBlur = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EchoSpacing.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(EchoShapes.Pill)
                    .background(EchoColors.SurfaceGlassStrong)
                    .border(1.dp, EchoColors.Border, EchoShapes.Pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EchoColors.TextSecondary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(EchoSpacing.Md))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = EchoColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = EchoColors.TextSecondary,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(EchoSpacing.Md))
                PillButton(
                    label = actionLabel,
                    onClick = onAction,
                    prominent = false,
                )
            }
        }
    }
}

/**
 * Staggered fade + 10dp vertical slide entrance respecting system reduce-motion.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduceMotion) 0f else 1f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            alpha.snapTo(1f)
            offsetY.snapTo(0f)
        } else {
            delay((index.coerceAtMost(8) * EchoMotion.StaggerStepMs).toLong())
            val spec = tween<Float>(
                durationMillis = EchoMotion.EnterDurationMs,
                easing = EchoMotion.EaseOutCubic,
            )
            launch { alpha.animateTo(1f, spec) }
            launch { offsetY.animateTo(0f, spec) }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value * EchoMotion.SlideDistance.toPx()
        },
    ) {
        content()
    }
}
