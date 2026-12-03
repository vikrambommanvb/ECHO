package com.echo.app.features.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoMotion
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.datastore.EchoPreferences
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.EchoSeedData
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.features.capture.VoiceAudioManager
import com.echo.app.features.capture.VoiceRecorderSheet
import com.echo.app.ui.components.AiCaptureBar
import com.echo.app.ui.components.EmptyStatePanel
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassErrorBanner
import com.echo.app.ui.components.GlassIconButton
import com.echo.app.ui.components.GlassModalDragHandle
import com.echo.app.ui.components.GlassShimmerBox
import com.echo.app.ui.components.LocalEchoHazeState
import com.echo.app.ui.components.PillButton
import com.echo.app.ui.components.ReminderDateTimeDialog
import com.echo.app.ui.components.StaggeredEntrance
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    audioManager: VoiceAudioManager,
    bottomInsetPadding: Dp,
    onCaptureTextChange: (String) -> Unit,
    onSubmitCapture: () -> Unit,
    onOpenChatWithQuestion: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onLogWater: () -> Unit,
    onResetWater: () -> Unit,
    onCompleteItem: (String) -> Unit,
    onScheduleTaskReminder: (MemoryEntity, Long) -> Unit,
    onClearTaskReminder: (String) -> Unit,
    onOpenMemory: (String) -> Unit,
    onSetPlusSheetVisible: (Boolean) -> Unit,
    onCapturePhoto: (String) -> Unit,
    onSaveDetailedMemory: (
        title: String,
        content: String,
        type: MemoryType,
        categoryId: String,
        dueAt: Long?,
        reminderAtMs: Long?,
        imageUri: String?,
        requestAiSuggestion: Boolean,
    ) -> Unit,
    onSaveVoiceMemory: (String, Long) -> Unit,
    onSelectSuggestionCategory: (String) -> Unit,
    onSelectSuggestionType: (MemoryType) -> Unit,
    onSelectSuggestionReminder: (Long?) -> Unit,
    onConfirmSuggestion: (Boolean) -> Unit,
    onRetrySuggestion: () -> Unit,
    onDismissSuggestion: () -> Unit,
    onRetryAsk: () -> Unit,
    onToggleAskExpanded: () -> Unit,
    onDismissAsk: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showVoiceRecorder by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var reminderTargetMemory by remember { mutableStateOf<MemoryEntity?>(null) }
    val imeVisible = WindowInsets.isImeVisible

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showVoiceRecorder = true
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onSetPlusSheetVisible(false)
            onCapturePhoto(uri.toString())
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingNotificationAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && state.prefs.waterRemindersEnabled) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val homeHazeState = remember { HazeState() }
    val activeBottomPad = if (imeVisible) 8.dp else bottomInsetPadding

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .imePadding()
                .haze(state = homeHazeState),
            contentPadding = PaddingValues(
                start = EchoSpacing.Lg,
                end = EchoSpacing.Lg,
                top = EchoSpacing.Md,
                bottom = activeBottomPad + 92.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            // Greeting header + Settings button
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateTimeUtils.timeOfDayGreeting(),
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
                        Text(
                            text = "Hey, ${state.prefs.userName}",
                            style = MaterialTheme.typography.displayLarge,
                            color = EchoColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    GlassIconButton(
                        icon = EchoIcons.Settings,
                        contentDescription = "Open settings",
                        onClick = onOpenSettings,
                    )
                }
            }

            // Glass Figure Orb + Hydration side-quest pill
            item(key = "orb_and_hydration") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HomeFigureOrb(
                        askModeActive = state.askModeActive,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenChatWithQuestion(null)
                        },
                    )

                    Spacer(modifier = Modifier.width(EchoSpacing.Md))

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                        horizontalAlignment = Alignment.End,
                    ) {
                        HydrationSideQuestPill(
                            count = state.prefs.waterCount,
                            goal = EchoPreferences.MAX_WATER_GLASSES,
                            onLog = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onLogWater()
                            },
                            onReset = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onResetWater()
                            },
                        )

                        GlassCard(
                            shape = EchoShapes.Pill,
                            useLiveBlur = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenChatWithQuestion(null)
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = EchoIcons.Chat,
                                    contentDescription = null,
                                    tint = EchoColors.TextPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Ask Echo AI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EchoColors.TextPrimary,
                                )
                            }
                        }
                    }
                }
            }

            if (state.pinnedMemories.isNotEmpty()) {
                item(key = "pinned_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                        Text(
                            text = "PINNED",
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextSecondary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                        ) {
                            state.pinnedMemories.forEach { pinned ->
                                GlassCard(
                                    shape = EchoShapes.Chip,
                                    onClick = { onOpenMemory(pinned.id) },
                                    modifier = Modifier.widthIn(min = 140.dp, max = 210.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = EchoIcons.Pin,
                                            contentDescription = null,
                                            tint = EchoColors.TextSecondary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = pinned.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = EchoColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.bannerError != null) {
                item(key = "banner_error") {
                    GlassErrorBanner(
                        message = state.bannerError,
                        onDismiss = onClearError,
                    )
                }
            }

            // Today frosted card
            item(key = "today_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                    Text(
                        text = "${state.todayItems.size} active",
                        style = MaterialTheme.typography.labelMedium,
                        color = EchoColors.TextTertiary,
                    )
                }
            }

            if (state.isLoadingToday) {
                item(key = "today_shimmer") {
                    GlassShimmerBox(height = 140.dp)
                }
            } else if (state.todayItems.isEmpty()) {
                item(key = "today_empty") {
                    EmptyStatePanel(
                        icon = EchoIcons.Completed,
                        title = "Today is clear",
                        subtitle = "Type below or tap + to add a task, event, or quick thought.",
                    )
                }
            } else {
                item(key = "today_card") {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.82f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ),
                        useLiveBlur = false,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            state.todayItems.forEachIndexed { index, item ->
                                key(item.id) {
                                    StaggeredEntrance(index = index) {
                                        TodayRowItem(
                                            item = item,
                                            hasReminder = item.id in state.activeReminderMemoryIds,
                                            onToggleComplete = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCompleteItem(item.id)
                                            },
                                            onReminderClick = { reminderTargetMemory = item },
                                            onClick = { onOpenMemory(item.id) },
                                        )
                                    }
                                }
                                if (index < state.todayItems.lastIndex) {
                                    HorizontalDivider(
                                        color = EchoColors.BorderSubtle,
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(horizontal = EchoSpacing.Md),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom frosted capture/AI bar floating above the tab bar or keyboard (sibling of LazyColumn haze source)
        CompositionLocalProvider(LocalEchoHazeState provides homeHazeState) {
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
                AiCaptureBar(
                    text = state.captureText,
                    onTextChange = onCaptureTextChange,
                    onSubmit = {
                        val trimmed = state.captureText.trim()
                        if (HomeViewModel.looksLikeQuestion(trimmed)) {
                            onCaptureTextChange("")
                            onOpenChatWithQuestion(trimmed)
                        } else {
                            onSubmitCapture()
                        }
                    },
                    onPlusClick = { onSetPlusSheetVisible(true) },
                    onMicClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            showVoiceRecorder = true
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    askModeActive = state.askModeActive,
                    placeholder = "Capture a memory or ask a question...",
                )
            }

            // Expandable Glass Q&A response sheet (sibling of LazyColumn haze source)
            AnimatedVisibility(
                visible = state.askSheet != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 3 }),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 680.dp)
                    .imePadding()
                    .padding(
                        start = EchoSpacing.Md,
                        end = EchoSpacing.Md,
                        bottom = activeBottomPad + 76.dp,
                    ),
            ) {
                state.askSheet?.let { ask ->
                    AskResponseGlassPanel(
                        state = ask,
                        onToggleExpand = onToggleAskExpanded,
                        onRetry = onRetryAsk,
                        onClose = onDismissAsk,
                    )
                }
            }
        }
    }

    if (state.showPlusSheet) {
        AddDetailedMemorySheet(
            categories = state.categories,
            onDismiss = { onSetPlusSheetVisible(false) },
            onPickPhoto = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onSave = { title, content, type, categoryId, dueAt, reminderAt ->
                if (reminderAt != null) {
                    runWithNotificationPermission {
                        onSaveDetailedMemory(title, content, type, categoryId, dueAt, reminderAt, null, true)
                    }
                } else {
                    onSaveDetailedMemory(title, content, type, categoryId, dueAt, null, null, true)
                }
            },
        )
    }

    if (showVoiceRecorder) {
        VoiceRecorderSheet(
            audioManager = audioManager,
            onSave = { path, duration ->
                showVoiceRecorder = false
                onSaveVoiceMemory(path, duration)
            },
            onDismiss = { showVoiceRecorder = false },
        )
    }

    state.suggestionSheet?.let { suggestion ->
        AiSuggestionSheet(
            state = suggestion,
            categories = state.categories,
            onSelectCategory = onSelectSuggestionCategory,
            onSelectType = onSelectSuggestionType,
            onSelectReminder = onSelectSuggestionReminder,
            onConfirm = { scheduleReminder ->
                if (scheduleReminder && suggestion.selectedReminderAtMs != null) {
                    runWithNotificationPermission { onConfirmSuggestion(true) }
                } else {
                    onConfirmSuggestion(false)
                }
            },
            onRetry = onRetrySuggestion,
            onDismiss = onDismissSuggestion,
        )
    }

    reminderTargetMemory?.let { target ->
        QuickTaskReminderSheet(
            memory = target,
            hasActiveReminder = target.id in state.activeReminderMemoryIds,
            onPickTime = { ms ->
                reminderTargetMemory = null
                runWithNotificationPermission { onScheduleTaskReminder(target, ms) }
            },
            onClear = {
                reminderTargetMemory = null
                onClearTaskReminder(target.id)
            },
            onDismiss = { reminderTargetMemory = null },
        )
    }
}

@Composable
private fun HomeFigureOrb(
    askModeActive: Boolean,
    onClick: () -> Unit,
) {
    // FIGURE PLACEHOLDER: Replace or enhance with custom vector/Lottie silhouette if desired.
    val reduceMotion = LocalReduceMotion.current
    val breath = if (reduceMotion) {
        0.5f
    } else {
        val transition = rememberInfiniteTransition(label = "figureOrbBreath")
        val value by transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orbPulse",
        )
        value
    }

    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(EchoShapes.Pill)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.minDimension <= 1f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbRadius = (size.minDimension * 0.34f).coerceAtLeast(1f)
            val glowRadius = (orbRadius * (if (askModeActive) 1.55f else 1.32f + breath * 0.18f)).coerceAtLeast(1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EchoColors.HologramGlow.copy(
                            alpha = (if (askModeActive) 0.28f else 0.14f) + breath * 0.12f,
                        ),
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
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.06f),
                        Color(0xFF131315),
                    ),
                    center = Offset(center.x - orbRadius * 0.25f, center.y - orbRadius * 0.28f),
                    radius = orbRadius * 1.2f,
                ),
                radius = orbRadius,
                center = center,
            )

            drawCircle(
                color = Color.White.copy(alpha = if (askModeActive) 0.54f else 0.24f + breath * 0.14f),
                radius = orbRadius,
                center = center,
                style = Stroke(width = 1.6f),
            )

            // Crisp top-left Liquid Glass specular crescent
            drawArc(
                color = Color.White.copy(alpha = 0.62f),
                startAngle = 205f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = Offset(center.x - orbRadius * 0.84f, center.y - orbRadius * 0.84f),
                size = androidx.compose.ui.geometry.Size(orbRadius * 1.68f, orbRadius * 1.68f),
                style = Stroke(width = 2.0f),
            )

            // Secondary lower-right bounce reflection
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = 28f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(center.x - orbRadius * 0.86f, center.y - orbRadius * 0.86f),
                size = androidx.compose.ui.geometry.Size(orbRadius * 1.72f, orbRadius * 1.72f),
                style = Stroke(width = 1.2f),
            )

            // Subtle inner horizon ring inside figure orb
            drawCircle(
                color = Color.White.copy(alpha = 0.14f + breath * 0.08f),
                radius = orbRadius * 0.52f,
                center = center,
                style = Stroke(width = 1.0f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HydrationSideQuestPill(
    count: Int,
    goal: Int,
    onLog: () -> Unit,
    onReset: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val targetProgress = (count.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = if (reduceMotion) Spring.StiffnessHigh else Spring.StiffnessMediumLow,
        ),
        label = "waterRingProgress",
    )
    GlassCard(
        shape = EchoShapes.Pill,
        useLiveBlur = false,
        modifier = Modifier
            .clip(EchoShapes.Pill)
            .combinedClickable(
                onClick = onLog,
                onLongClick = onReset,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = EchoColors.BorderSubtle,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    if (animatedProgress > 0f) {
                        drawArc(
                            color = EchoColors.TextPrimary,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(
                                width = 2.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            ),
                        )
                    }
                }
                Icon(
                    imageVector = EchoIcons.WaterDrop,
                    contentDescription = "Hydration tracker",
                    tint = EchoColors.TextPrimary,
                    modifier = Modifier.size(11.dp),
                )
            }
            Text(
                text = "$count/$goal glasses",
                style = MaterialTheme.typography.labelLarge,
                color = EchoColors.TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodayRowItem(
    item: MemoryEntity,
    hasReminder: Boolean,
    onToggleComplete: () -> Unit,
    onReminderClick: () -> Unit,
    onClick: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                onToggleComplete()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            if (dismissState.dismissDirection != SwipeToDismissBoxValue.Settled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(EchoColors.SurfaceGlassStrong)
                        .padding(horizontal = EchoSpacing.Md),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        imageVector = EchoIcons.Check,
                        contentDescription = "Complete",
                        tint = EchoColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = EchoSpacing.Md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 48dp touch target checkbox
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(EchoShapes.Pill)
                    .clickable(role = Role.Checkbox, onClick = onToggleComplete),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(EchoShapes.Pill)
                        .border(1.5.dp, EchoColors.TextSecondary, EchoShapes.Pill),
                )
            }

            Spacer(modifier = Modifier.width(EchoSpacing.Sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = EchoColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildString {
                    append(if (item.type == MemoryType.EVENT) "Event" else "Task")
                    item.dueAt?.let {
                        append(" · ")
                        append(DateTimeUtils.formatDateTimeShort(it))
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(EchoSpacing.Xs))

            GlassIconButton(
                icon = EchoIcons.Bell,
                contentDescription = if (hasReminder) "Edit task reminder" else "Set task reminder",
                onClick = onReminderClick,
                size = 38.dp,
                iconTint = if (hasReminder) EchoColors.TextPrimary else EchoColors.TextTertiary,
                fillColor = if (hasReminder) EchoColors.SurfaceGlassStrong else Color.Transparent,
                showBorder = hasReminder,
            )
        }
    }
}

@Composable
private fun AskResponseGlassPanel(
    state: AskSheetState,
    onToggleExpand: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = EchoShapes.Card,
        fillColor = EchoColors.SurfaceGlassStrong,
        borderColor = EchoColors.BorderStrong,
        blurRadius = 28.dp,
        useLiveBlur = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EchoSpacing.Md),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Button, onClick = onToggleExpand),
                ) {
                    Icon(
                        imageVector = EchoIcons.Spark,
                        contentDescription = null,
                        tint = EchoColors.TextPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "ECHO ANSWER · ${state.matchedCount} MEMORIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                }
                GlassIconButton(
                    icon = EchoIcons.Close,
                    contentDescription = "Close answer",
                    onClick = onClose,
                    size = 36.dp,
                )
            }

            Text(
                text = state.question,
                style = MaterialTheme.typography.labelLarge,
                color = EchoColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (state.isExpanded) {
                when {
                    state.errorMessage != null -> {
                        GlassErrorBanner(
                            message = state.errorMessage,
                            onRetry = onRetry,
                        )
                    }
                    state.isStreaming && state.answer.isBlank() -> {
                        GlassShimmerBox(height = 56.dp, shape = EchoShapes.Input)
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (state.answer.length > 220) 180.dp else 110.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = state.answer + if (state.isStreaming) " ▍" else "",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiSuggestionSheet(
    state: SuggestionSheetState,
    categories: List<CategoryEntity>,
    onSelectCategory: (String) -> Unit,
    onSelectType: (MemoryType) -> Unit,
    onSelectReminder: (Long?) -> Unit,
    onConfirm: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectedCategory = categories.firstOrNull { it.id == state.selectedCategoryId }
    var showCustomReminder by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EchoColors.Surface,
        contentColor = EchoColors.TextPrimary,
        shape = EchoShapes.Sheet,
        dragHandle = { GlassModalDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            if (state.isLoading) {
                Text(
                    text = "ANALYZING MEMORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextSecondary,
                )
                GlassShimmerBox(height = 72.dp, shape = EchoShapes.Input)
            } else {
                val heading = if (state.suggestion != null && !state.suggestion.isFallback) {
                    "AI suggests: ${selectedCategory?.name ?: state.suggestion.categoryName}"
                } else {
                    "Saved to ${selectedCategory?.name ?: "Ideas & thoughts"}"
                }

                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleLarge,
                    color = EchoColors.TextPrimary,
                )

                Text(
                    text = state.memory.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (state.errorMessage != null) {
                    GlassErrorBanner(
                        message = state.errorMessage,
                        onRetry = onRetry,
                    )
                }

                // Type selector chips
                Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                    listOf(MemoryType.TEXT, MemoryType.TASK, MemoryType.EVENT).forEach { type ->
                        val active = state.selectedType == type
                        Box(
                            modifier = Modifier
                                .clip(EchoShapes.Chip)
                                .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                .clickable(role = Role.Button) { onSelectType(type) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = type.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) EchoColors.PillLightText else EchoColors.TextPrimary,
                            )
                        }
                    }
                }

                // Change category chips
                Text(
                    text = "CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextTertiary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                    categories.chunked(2).forEach { rowCats ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                        ) {
                            rowCats.forEach { cat ->
                                val active = cat.id == state.selectedCategoryId
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(EchoShapes.Chip)
                                        .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                        .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                        .clickable(role = Role.Button) { onSelectCategory(cat.id) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = EchoIcons.forCategoryKey(cat.iconKey),
                                        contentDescription = null,
                                        tint = if (active) EchoColors.PillLightText else EchoColors.TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) EchoColors.PillLightText else EchoColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowCats.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                state.suggestion?.let { sug ->
                    val pct = (sug.importance * 100f).roundToInt()
                    Text(
                        text = "Importance $pct%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoColors.TextSecondary,
                    )
                }

                // Reminder time selector for any captured task/memory
                Text(
                    text = state.selectedReminderAtMs?.let {
                        "REMINDER · ${DateTimeUtils.formatDateTimeShort(it).uppercase()}"
                    } ?: "REMINDER",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextTertiary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                    listOf<Pair<String, Long?>>(
                        "None" to null,
                        "In 30m" to 30L,
                        "In 2h" to 120L,
                    ).forEach { (label, mins) ->
                        val active = (mins == null && state.selectedReminderAtMs == null)
                        Box(
                            modifier = Modifier
                                .clip(EchoShapes.Chip)
                                .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                .clickable(role = Role.Button) {
                                    onSelectReminder(mins?.let { System.currentTimeMillis() + it * 60_000L })
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) EchoColors.PillLightText else EchoColors.TextSecondary,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(EchoShapes.Chip)
                            .background(if (state.selectedReminderAtMs != null) EchoColors.PillLight else EchoColors.SurfaceGlass)
                            .border(1.dp, EchoColors.BorderStrong, EchoShapes.Chip)
                            .clickable(role = Role.Button) { showCustomReminder = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = if (state.selectedReminderAtMs != null) "Change" else "Custom",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.selectedReminderAtMs != null) EchoColors.PillLightText else EchoColors.TextPrimary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                ) {
                    if (state.errorMessage != null || state.suggestion != null) {
                        PillButton(
                            label = "Retry",
                            onClick = onRetry,
                            prominent = false,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        PillButton(
                            label = "Dismiss",
                            onClick = onDismiss,
                            prominent = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    PillButton(
                        label = "Confirm",
                        onClick = { onConfirm(true) },
                        prominent = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }

    if (showCustomReminder) {
        ReminderDateTimeDialog(
            initialMillis = state.selectedReminderAtMs ?: (System.currentTimeMillis() + 3_600_000L),
            onDismiss = { showCustomReminder = false },
            onConfirm = { chosen ->
                onSelectReminder(chosen)
                showCustomReminder = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickTaskReminderSheet(
    memory: MemoryEntity,
    hasActiveReminder: Boolean,
    onPickTime: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustom by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EchoColors.Surface,
        contentColor = EchoColors.TextPrimary,
        shape = EchoShapes.Sheet,
        dragHandle = { GlassModalDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            Text(
                text = "TASK REMINDER NOTIFICATION",
                style = MaterialTheme.typography.labelSmall,
                color = EchoColors.TextSecondary,
            )
            Text(
                text = memory.title,
                style = MaterialTheme.typography.titleMedium,
                color = EchoColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                listOf(
                    "In 15m" to 15L,
                    "In 1h" to 60L,
                    "In 3h" to 180L,
                    "Tomorrow" to 24 * 60L,
                ).forEach { (label, mins) ->
                    Box(
                        modifier = Modifier
                            .clip(EchoShapes.Chip)
                            .background(EchoColors.SurfaceGlassStrong)
                            .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                            .clickable(role = Role.Button) {
                                onPickTime(System.currentTimeMillis() + mins * 60_000L)
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
            ) {
                if (hasActiveReminder) {
                    PillButton(
                        label = "Clear",
                        onClick = onClear,
                        prominent = false,
                        modifier = Modifier.weight(1f),
                    )
                }
                PillButton(
                    label = "Pick date & time",
                    onClick = { showCustom = true },
                    prominent = true,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }

    if (showCustom) {
        ReminderDateTimeDialog(
            initialMillis = memory.dueAt ?: (System.currentTimeMillis() + 3_600_000L),
            onDismiss = { showCustom = false },
            onConfirm = { ms ->
                showCustom = false
                onPickTime(ms)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDetailedMemorySheet(
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onPickPhoto: () -> Unit,
    onSave: (
        title: String,
        content: String,
        type: MemoryType,
        categoryId: String,
        dueAt: Long?,
        reminderAtMs: Long?,
    ) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(MemoryType.TEXT) }
    var selectedCategoryId by remember(categories) {
        mutableStateOf(
            categories.firstOrNull { it.id == EchoSeedData.CAT_IDEAS_THOUGHTS }?.id
                ?: categories.firstOrNull()?.id
                ?: EchoSeedData.CAT_IDEAS_THOUGHTS,
        )
    }
    var reminderOffsetMinutes by remember { mutableStateOf<Long?>(null) }
    var customReminderAtMs by remember { mutableStateOf<Long?>(null) }
    var showCustomPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EchoColors.Surface,
        contentColor = EchoColors.TextPrimary,
        shape = EchoShapes.Sheet,
        dragHandle = { GlassModalDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "NEW MEMORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextSecondary,
                )
                PillButton(
                    label = "Attach photo",
                    leadingIcon = EchoIcons.Image,
                    onClick = onPickPhoto,
                    prominent = false,
                )
            }

            GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(EchoSpacing.Md),
                ) {
                    if (title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = MaterialTheme.typography.titleMedium,
                            color = EchoColors.TextTertiary,
                        )
                    }
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = EchoColors.TextPrimary),
                        cursorBrush = SolidColor(EchoColors.TextPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .padding(EchoSpacing.Md),
                ) {
                    if (content.isEmpty()) {
                        Text(
                            text = "Details or notes...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = EchoColors.TextTertiary,
                        )
                    }
                    BasicTextField(
                        value = content,
                        onValueChange = { content = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = EchoColors.TextPrimary),
                        cursorBrush = SolidColor(EchoColors.TextPrimary),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                listOf(MemoryType.TEXT, MemoryType.TASK, MemoryType.EVENT).forEach { type ->
                    val active = selectedType == type
                    Box(
                        modifier = Modifier
                            .clip(EchoShapes.Chip)
                            .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                            .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                            .clickable(role = Role.Button) { selectedType = type }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = type.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) EchoColors.PillLightText else EchoColors.TextPrimary,
                        )
                    }
                }
            }

            // Reminder quick presets + Custom picker
            Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                val options = listOf<Pair<String, Long?>>(
                    "None" to null,
                    "In 1h" to 60L,
                    "Tomorrow" to 24 * 60L,
                )
                options.forEach { (label, mins) ->
                    val active = customReminderAtMs == null && reminderOffsetMinutes == mins
                    Box(
                        modifier = Modifier
                            .clip(EchoShapes.Chip)
                            .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                            .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                            .clickable(role = Role.Button) {
                                customReminderAtMs = null
                                reminderOffsetMinutes = mins
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) EchoColors.PillLightText else EchoColors.TextSecondary,
                        )
                    }
                }
                val isCustom = customReminderAtMs != null
                Box(
                    modifier = Modifier
                        .clip(EchoShapes.Chip)
                        .background(if (isCustom) EchoColors.PillLight else EchoColors.SurfaceGlass)
                        .border(1.dp, EchoColors.BorderStrong, EchoShapes.Chip)
                        .clickable(role = Role.Button) { showCustomPicker = true }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = if (isCustom) DateTimeUtils.formatDateTimeShort(customReminderAtMs!!) else "Custom",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isCustom) EchoColors.PillLightText else EchoColors.TextPrimary,
                    )
                }
            }

            PillButton(
                label = "Save memory",
                onClick = {
                    val now = System.currentTimeMillis()
                    val remAt = customReminderAtMs ?: reminderOffsetMinutes?.let { now + it * 60_000L }
                    onSave(
                        title,
                        content,
                        selectedType,
                        selectedCategoryId,
                        remAt,
                        remAt,
                    )
                },
                enabled = title.isNotBlank() || content.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                prominent = true,
            )

            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }

    if (showCustomPicker) {
        ReminderDateTimeDialog(
            initialMillis = customReminderAtMs ?: (System.currentTimeMillis() + 3_600_000L),
            onDismiss = { showCustomPicker = false },
            onConfirm = { chosenMs ->
                customReminderAtMs = chosenMs
                reminderOffsetMinutes = null
                showCustomPicker = false
            },
        )
    }
}
