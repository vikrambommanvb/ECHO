package com.echo.app.features.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.features.onboarding.BreathingMonochromeOrb
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassErrorBanner
import com.echo.app.ui.components.GlassIconButton
import com.echo.app.ui.components.LocalEchoHazeState
import com.echo.app.ui.components.PillButton
import com.echo.app.ui.components.StaggeredEntrance
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

private val StarterPrompts = listOf(
    "What's on my schedule today?",
    "Summarize my recent notes",
    "How much water have I had today?",
    "Which tasks are still pending?",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    state: ChatUiState,
    bottomInsetPadding: Dp,
    onInputChange: (String) -> Unit,
    onSend: (String?) -> Unit,
    onNewChat: () -> Unit,
    onRetryLast: () -> Unit,
    onSaveAsMemory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chatHazeState = remember { HazeState() }
    val listState = rememberLazyListState()
    val imeVisible = WindowInsets.isImeVisible
    val activeBottomPad = if (imeVisible) 8.dp else bottomInsetPadding
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.text?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .imePadding()
                .haze(state = chatHazeState),
            contentPadding = PaddingValues(
                start = EchoSpacing.Lg,
                end = EchoSpacing.Lg,
                top = EchoSpacing.Md,
                bottom = activeBottomPad + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
        ) {
            item(key = "chat_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (state.prefs.aiEnabled) {
                                "ECHO CHAT · ${state.totalMemoriesCount} MEMORIES"
                            } else {
                                "ECHO CHAT · AI OFF (LOCAL SEARCH)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
                        Text(
                            text = "Ask Echo",
                            style = MaterialTheme.typography.displayMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }

                    if (state.messages.isNotEmpty()) {
                        PillButton(
                            label = "New chat",
                            onClick = onNewChat,
                            prominent = false,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(EchoSpacing.Xs))
            }

            if (state.messages.isEmpty()) {
                item(key = "chat_empty_intro") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = EchoSpacing.Md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BreathingMonochromeOrb(
                            modifier = Modifier.size(124.dp),
                        )
                        Spacer(modifier = Modifier.height(EchoSpacing.Md))
                        Text(
                            text = "Ask about your notes, tasks, schedule, or anything at all.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = EchoColors.TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(EchoSpacing.Lg))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                        ) {
                            StarterPrompts.forEachIndexed { idx, prompt ->
                                StaggeredEntrance(index = idx) {
                                    GlassCard(
                                        shape = EchoShapes.Pill,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSend(prompt)
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 13.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = EchoColors.TextPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Icon(
                                                imageVector = EchoIcons.ChevronRight,
                                                contentDescription = null,
                                                tint = EchoColors.TextTertiary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(state.messages, key = { _, msg -> msg.id }) { index, msg ->
                    StaggeredEntrance(index = index.coerceAtMost(4)) {
                        ChatBubbleItem(
                            message = msg,
                            onCopy = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clipboard.setText(AnnotatedString(msg.text))
                            },
                            onSave = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSaveAsMemory(msg.id)
                            },
                            onRetry = onRetryLast,
                        )
                    }
                }
            }
        }

        // Bottom floating Liquid Glass Chat input bar
        CompositionLocalProvider(LocalEchoHazeState provides chatHazeState) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .imePadding()
                    .padding(
                        start = EchoSpacing.Lg,
                        end = EchoSpacing.Lg,
                        bottom = activeBottomPad + 8.dp,
                    ),
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = EchoShapes.Pill,
                    fillColor = EchoColors.SurfaceGlassStrong,
                    borderColor = EchoColors.BorderStrong,
                    blurRadius = 28.dp,
                    useLiveBlur = true,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (state.input.isEmpty()) {
                                Text(
                                    text = "Message Echo...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = EchoColors.TextTertiary,
                                )
                            }
                            BasicTextField(
                                value = state.input,
                                onValueChange = onInputChange,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = EchoColors.TextPrimary,
                                ),
                                cursorBrush = SolidColor(EchoColors.TextPrimary),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = {
                                    if (state.input.isNotBlank() && !state.isSending) {
                                        onSend(null)
                                    }
                                }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(modifier = Modifier.width(EchoSpacing.Xs))

                        val canSend = state.input.isNotBlank() && !state.isSending
                        GlassIconButton(
                            icon = EchoIcons.Send,
                            contentDescription = "Send message",
                            onClick = {
                                if (canSend) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSend(null)
                                }
                            },
                            size = 42.dp,
                            iconTint = if (canSend) EchoColors.PillLightText else EchoColors.TextTertiary,
                            fillColor = if (canSend) EchoColors.PillLight else EchoColors.SurfaceGlass,
                            showBorder = !canSend,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
) {
    if (message.isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(EchoShapes.Card)
                    .background(EchoColors.PillLight)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = EchoColors.PillLightText,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
        ) {
            GlassCard(
                modifier = Modifier.widthIn(max = 360.dp),
                shape = EchoShapes.Card,
                fillColor = EchoColors.SurfaceGlassStrong,
            ) {
                Column(
                    modifier = Modifier.padding(EchoSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                ) {
                    if (message.groundedCount > 0) {
                        Text(
                            text = "GROUNDED IN ${message.groundedCount} MEMORIES",
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextTertiary,
                        )
                    }

                    when {
                        message.errorMessage != null -> {
                            GlassErrorBanner(
                                message = message.errorMessage,
                                onRetry = onRetry,
                            )
                        }
                        message.isStreaming && message.text.isBlank() -> {
                            ThinkingDots()
                        }
                        else -> {
                            Text(
                                text = message.text + if (message.isStreaming) " ▍" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextPrimary,
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = !message.isStreaming && message.errorMessage == null && message.text.isNotBlank(),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            ChatActionChip(
                                icon = EchoIcons.Copy,
                                label = "Copy",
                                onClick = onCopy,
                            )
                            ChatActionChip(
                                icon = if (message.savedAsMemory) EchoIcons.Check else EchoIcons.Plus,
                                label = if (message.savedAsMemory) "Saved" else "Save note",
                                onClick = { if (!message.savedAsMemory) onSave() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(EchoShapes.Pill)
            .background(EchoColors.SurfaceGlass)
            .border(1.dp, EchoColors.BorderSubtle, EchoShapes.Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = EchoColors.TextSecondary,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = EchoColors.TextSecondary,
        )
    }
}

@Composable
private fun ThinkingDots() {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "thinkingDots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dotPhase",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp),
    ) {
        repeat(3) { idx ->
            val alpha = if (reduceMotion) {
                0.6f
            } else {
                val dist = kotlin.math.abs((phase % 3f) - idx)
                (1f - (dist / 1.5f)).coerceIn(0.25f, 1f)
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(EchoShapes.Pill)
                    .background(Color.White.copy(alpha = alpha)),
            )
        }
    }
}
