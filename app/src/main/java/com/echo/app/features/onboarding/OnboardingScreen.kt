package com.echo.app.features.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.PillButton
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val microLabel: String,
    val headline: String,
    val body: String,
)

private val Slides = listOf(
    OnboardingSlide(
        microLabel = "CALM SECOND BRAIN",
        headline = "Capture thoughts without noise",
        body = "Save notes, tasks, events, photos, and voice notes in one quiet monochrome space.",
    ),
    OnboardingSlide(
        microLabel = "REMINDERS & INSTANT Q&A",
        headline = "Remember what matters on time",
        body = "Ask Echo anything about your notes, get timely task notifications, and track daily hydration.",
    ),
    OnboardingSlide(
        microLabel = "PRIVATE BY DESIGN",
        headline = "Yours alone, on this device",
        body = "When AI is on, the text of a memory is sent to Groq to categorize it and answer questions. Everything is stored only on your device.",
    ),
)

@Composable
fun OnboardingScreen(
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { Slides.size })
    val scope = rememberCoroutineScope()
    var displayName by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EchoColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
            .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Md),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ECHO",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextTertiary,
                )
                Box(
                    modifier = Modifier
                        .clip(EchoShapes.Pill)
                        .clickable(role = Role.Button) { onComplete(displayName) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = EchoColors.TextSecondary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Lg))

            BreathingMonochromeOrb(
                modifier = Modifier.size(164.dp),
            )

            Spacer(modifier = Modifier.height(EchoSpacing.Lg))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { page ->
                val slide = Slides[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = EchoSpacing.Xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Text(
                        text = slide.microLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(EchoSpacing.Sm))
                    Text(
                        text = slide.headline,
                        style = MaterialTheme.typography.displayMedium,
                        color = EchoColors.TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(EchoSpacing.Md))
                    Text(
                        text = slide.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = EchoColors.TextSecondary,
                        textAlign = TextAlign.Center,
                    )

                    if (page == Slides.lastIndex) {
                        Spacer(modifier = Modifier.height(EchoSpacing.Lg))
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = EchoShapes.Input,
                            useLiveBlur = false,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = EchoSpacing.Md, vertical = 14.dp),
                            ) {
                                if (displayName.isEmpty()) {
                                    Text(
                                        text = "What should Echo call you? (optional)",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = EchoColors.TextTertiary,
                                    )
                                }
                                BasicTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it.take(28) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = EchoColors.TextPrimary,
                                    ),
                                    cursorBrush = SolidColor(EchoColors.TextPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = "Display name" },
                                )
                            }
                        }
                    }
                }
            }

            // Pager dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(Slides.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (active) 22.dp else 6.dp)
                            .clip(EchoShapes.Pill)
                            .background(
                                if (active) EchoColors.TextPrimary else EchoColors.TextTertiary.copy(alpha = 0.45f),
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Lg))

            val isLast = pagerState.currentPage == Slides.lastIndex
            PillButton(
                label = if (isLast) "Get Started" else "Continue",
                onClick = {
                    if (isLast) {
                        onComplete(displayName)
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                prominent = true,
            )

            Spacer(modifier = Modifier.height(EchoSpacing.Sm))
        }
    }
}

@Composable
fun BreathingMonochromeOrb(
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val pulse = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "onboardingOrb")
        val value by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orbBreath",
        )
        value
    }

    Canvas(modifier = modifier) {
        if (size.minDimension <= 1f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension * 0.36f).coerceAtLeast(1f)
        val glowRadius = (radius * (1.28f + pulse * 0.22f)).coerceAtLeast(1f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    EchoColors.HologramGlow.copy(alpha = 0.16f + pulse * 0.12f),
                    Color.Transparent,
                ),
                center = center,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = center,
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.05f),
                    Color(0xFF131315),
                ),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.2f,
            ),
            radius = radius,
            center = center,
        )

        drawCircle(
            color = Color.White.copy(alpha = 0.22f + pulse * 0.14f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5f),
        )

        drawArc(
            color = Color.White.copy(alpha = 0.55f),
            startAngle = 210f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
            size = androidx.compose.ui.geometry.Size(radius * 1.64f, radius * 1.64f),
            style = Stroke(width = 2.2f),
        )
    }
}
