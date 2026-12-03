package com.echo.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.echo.app.core.theme.EchoTheme
import com.echo.app.core.theme.LocalReduceMotion
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoMotion
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.data.reminders.ReminderAlarmReceiver
import com.echo.app.features.capture.MemoryDetailScreen
import com.echo.app.features.capture.MemoryDetailViewModel
import com.echo.app.features.categories.CategoriesScreen
import com.echo.app.features.categories.CategoriesViewModel
import com.echo.app.features.chat.ChatScreen
import com.echo.app.features.chat.ChatViewModel
import com.echo.app.features.completed.CompletedScreen
import com.echo.app.features.completed.CompletedViewModel
import com.echo.app.features.home.HomeScreen
import com.echo.app.features.home.HomeViewModel
import com.echo.app.features.onboarding.OnboardingScreen
import com.echo.app.features.settings.SettingsSheet
import com.echo.app.ui.components.EchoTab
import com.echo.app.ui.components.GlassNavigationRail
import com.echo.app.ui.components.GlassTabBar
import com.echo.app.ui.components.LocalEchoHazeState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

data class IncomingSharePayload(
    val text: String?,
    val imageUri: String?,
    val token: Long = System.nanoTime(),
)

class MainActivity : ComponentActivity() {

    private var incomingShare by mutableStateOf<IncomingSharePayload?>(null)
    private var deepLinkMemoryId by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        val container = (application as EchoApplication).container

        setContent {
            val prefs by container.preferences.preferencesFlow.collectAsState(
                initial = container.currentPrefs.value,
            )
            val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
            val isTablet = widthSizeClass != WindowWidthSizeClass.Compact

            EchoTheme(reducedGlassOverride = prefs.reducedGlassOverride) {
                if (!prefs.hasCompletedOnboarding) {
                    val scope = rememberCoroutineScope()
                    OnboardingScreen(
                        onComplete = { enteredName ->
                            scope.launch {
                                container.preferences.completeOnboarding(enteredName)
                            }
                        },
                    )
                } else {
                    EchoRootShell(
                        container = container,
                        isTablet = isTablet,
                        incomingShare = incomingShare,
                        onConsumeShare = { incomingShare = null },
                        deepLinkMemoryId = deepLinkMemoryId,
                        onConsumeDeepLink = { deepLinkMemoryId = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val openMemId = intent.getStringExtra(ReminderAlarmReceiver.EXTRA_OPEN_MEMORY_ID)
        if (!openMemId.isNullOrBlank()) {
            deepLinkMemoryId = openMemId
        }

        if (intent.action == Intent.ACTION_SEND) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            val sharedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (!sharedText.isNullOrBlank() || sharedUri != null) {
                incomingShare = IncomingSharePayload(
                    text = sharedText,
                    imageUri = sharedUri?.toString(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EchoRootShell(
    container: EchoContainer,
    isTablet: Boolean,
    incomingShare: IncomingSharePayload?,
    onConsumeShare: () -> Unit,
    deepLinkMemoryId: String?,
    onConsumeDeepLink: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val hazeState = remember { HazeState() }
    val snackbarHostState = remember { SnackbarHostState() }
    val reduceMotion = LocalReduceMotion.current
    val imeVisible = WindowInsets.isImeVisible

    var selectedTab by remember { mutableStateOf(EchoTab.HOME) }
    var activeDetailMemoryId by remember { mutableStateOf<String?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(container.repository, container.preferences, container.aiService),
    )
    val chatViewModel: ChatViewModel = viewModel(
        factory = ChatViewModel.factory(container.repository, container.preferences, container.aiService),
    )
    val categoriesViewModel: CategoriesViewModel = viewModel(
        factory = CategoriesViewModel.factory(container.repository),
    )
    val completedViewModel: CompletedViewModel = viewModel(
        factory = CompletedViewModel.factory(container.repository),
    )

    val homeState by homeViewModel.uiState.collectAsState()
    val chatState by chatViewModel.uiState.collectAsState()
    val categoriesState by categoriesViewModel.uiState.collectAsState()
    val completedState by completedViewModel.uiState.collectAsState()

    val canInterceptBack = showSettings ||
        activeDetailMemoryId != null ||
        (selectedTab == EchoTab.CATEGORIES && categoriesState.selectedCategoryId != null) ||
        (selectedTab == EchoTab.HOME && (homeState.askSheet != null || homeState.askModeActive)) ||
        selectedTab != EchoTab.HOME

    BackHandler(enabled = canInterceptBack) {
        when {
            showSettings -> showSettings = false
            activeDetailMemoryId != null -> activeDetailMemoryId = null
            selectedTab == EchoTab.CATEGORIES && categoriesState.selectedCategoryId != null ->
                categoriesViewModel.openCategory(null)
            selectedTab == EchoTab.HOME && (homeState.askSheet != null || homeState.askModeActive) ->
                homeViewModel.dismissAskSheet()
            selectedTab != EchoTab.HOME -> selectedTab = EchoTab.HOME
        }
    }

    LaunchedEffect(incomingShare?.token) {
        val share = incomingShare ?: return@LaunchedEffect
        activeDetailMemoryId = null
        selectedTab = EchoTab.HOME
        homeViewModel.handleIncomingShare(share.text, share.imageUri)
        onConsumeShare()
    }

    LaunchedEffect(deepLinkMemoryId) {
        val id = deepLinkMemoryId ?: return@LaunchedEffect
        activeDetailMemoryId = id
        onConsumeDeepLink()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EchoColors.Background),
    ) {
        AnimatedContent(
            targetState = activeDetailMemoryId,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                } else if (targetState != null) {
                    (slideInHorizontally(tween(280, easing = EchoMotion.EaseOutCubic)) { it / 6 } +
                        fadeIn(tween(240))) togetherWith fadeOut(tween(180))
                } else {
                    fadeIn(tween(220)) togetherWith
                        (slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(180)))
                }
            },
            label = "detailTransition",
        ) { detailId ->
            if (detailId != null) {
                val detailViewModel: MemoryDetailViewModel = viewModel(
                    key = "detail_$detailId",
                    factory = MemoryDetailViewModel.factory(detailId, container.repository),
                )
                val detailState by detailViewModel.uiState.collectAsState()
                MemoryDetailScreen(
                    state = detailState,
                    audioManager = container.voiceAudioManager,
                    onBack = { activeDetailMemoryId = null },
                    onSaveEdits = detailViewModel::saveEdits,
                    onSetReminder = detailViewModel::setReminder,
                    onClearReminder = detailViewModel::clearReminder,
                    onComplete = detailViewModel::completeMemory,
                    onRestoreTask = detailViewModel::restoreTask,
                    onTogglePinned = detailViewModel::togglePinned,
                    onDelete = {
                        detailViewModel.deleteMemory {
                            activeDetailMemoryId = null
                        }
                    },
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                val bottomTabReserve = if (isTablet) 16.dp else 92.dp

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                if (isTablet) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = EchoSpacing.Md),
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalEchoHazeState provides hazeState) {
                            GlassNavigationRail(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .haze(state = hazeState),
                ) {
                        AnimatedContent(
                            targetState = selectedTab,
                            transitionSpec = {
                                if (reduceMotion) {
                                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                                } else {
                                    val forward = targetState.ordinal >= initialState.ordinal
                                    val enterOffset = if (forward) 1 else -1
                                    (slideInHorizontally(
                                        animationSpec = tween(
                                            durationMillis = EchoMotion.EnterDurationMs,
                                            easing = EchoMotion.EaseOutCubic,
                                        ),
                                    ) { it / 14 * enterOffset } + fadeIn(
                                        animationSpec = tween(
                                            durationMillis = EchoMotion.EnterDurationMs,
                                            easing = EchoMotion.EaseOutCubic,
                                        ),
                                    ) + scaleIn(
                                        initialScale = 0.985f,
                                        animationSpec = tween(
                                            durationMillis = EchoMotion.EnterDurationMs,
                                            easing = EchoMotion.EaseOutCubic,
                                        ),
                                    )) togetherWith (slideOutHorizontally(
                                        animationSpec = tween(
                                            durationMillis = EchoMotion.ExitDurationMs,
                                            easing = EchoMotion.FastOutSlowIn,
                                        ),
                                    ) { -it / 16 * enterOffset } + fadeOut(
                                        animationSpec = tween(
                                            durationMillis = EchoMotion.ExitDurationMs,
                                            easing = EchoMotion.FastOutSlowIn,
                                        ),
                                    ))
                                }
                            },
                            label = "tabTransition",
                        ) { tab ->
                            when (tab) {
                                EchoTab.HOME -> HomeScreen(
                                    state = homeState,
                                    audioManager = container.voiceAudioManager,
                                    bottomInsetPadding = bottomTabReserve,
                                    onCaptureTextChange = homeViewModel::onCaptureTextChanged,
                                    onSubmitCapture = homeViewModel::submitCaptureBar,
                                    onOpenChatWithQuestion = { question ->
                                        selectedTab = EchoTab.CHAT
                                        if (!question.isNullOrBlank()) {
                                            chatViewModel.sendMessage(question)
                                        }
                                    },
                                    onOpenSettings = { showSettings = true },
                                    onLogWater = homeViewModel::logWaterGlass,
                                    onResetWater = homeViewModel::resetWaterGlasses,
                                    onCompleteItem = homeViewModel::completeItem,
                                    onScheduleTaskReminder = homeViewModel::scheduleTaskReminder,
                                    onClearTaskReminder = homeViewModel::clearTaskReminder,
                                    onOpenMemory = { activeDetailMemoryId = it },
                                    onSetPlusSheetVisible = homeViewModel::setPlusSheetVisible,
                                    onCapturePhoto = homeViewModel::capturePhotoMemory,
                                    onSaveDetailedMemory = homeViewModel::captureDetailedMemory,
                                    onSaveVoiceMemory = homeViewModel::saveVoiceMemory,
                                    onSelectSuggestionCategory = homeViewModel::selectSuggestionCategory,
                                    onSelectSuggestionType = homeViewModel::selectSuggestionType,
                                    onSelectSuggestionReminder = homeViewModel::selectSuggestionReminder,
                                    onConfirmSuggestion = homeViewModel::confirmSuggestionSheet,
                                    onRetrySuggestion = homeViewModel::retryAiSuggestion,
                                    onDismissSuggestion = homeViewModel::dismissSuggestionSheet,
                                    onRetryAsk = homeViewModel::retryAskEcho,
                                    onToggleAskExpanded = homeViewModel::toggleAskExpanded,
                                    onDismissAsk = homeViewModel::dismissAskSheet,
                                    onClearError = homeViewModel::clearBannerError,
                                )

                                EchoTab.CHAT -> ChatScreen(
                                    state = chatState,
                                    bottomInsetPadding = bottomTabReserve,
                                    onInputChange = chatViewModel::onInputChange,
                                    onSend = chatViewModel::sendMessage,
                                    onNewChat = chatViewModel::startNewChat,
                                    onRetryLast = chatViewModel::retryLastMessage,
                                    onSaveAsMemory = chatViewModel::saveReplyAsMemory,
                                )

                                EchoTab.CATEGORIES -> CategoriesScreen(
                                    state = categoriesState,
                                    bottomInsetPadding = bottomTabReserve,
                                    onSearchChange = categoriesViewModel::onSearchQueryChange,
                                    onTypeFilterChange = categoriesViewModel::onTypeFilterChange,
                                    onOpenCategory = categoriesViewModel::openCategory,
                                    onCreateCategory = categoriesViewModel::createCategory,
                                    onEditCategory = categoriesViewModel::editCategory,
                                    onDeleteCategory = categoriesViewModel::deleteCategory,
                                    onReassignMemory = categoriesViewModel::reassignMemoryCategory,
                                    onOpenMemory = { activeDetailMemoryId = it },
                                    onShowUndoSnackbar = { snapshot ->
                                        scope.launch {
                                            val count = snapshot.memories.size
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Deleted ${snapshot.category.name} ($count memories)",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Long,
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                categoriesViewModel.undoLastDelete()
                                            } else {
                                                categoriesViewModel.clearPendingUndo()
                                            }
                                        }
                                    },
                                )

                                EchoTab.COMPLETED -> CompletedScreen(
                                    state = completedState,
                                    bottomInsetPadding = bottomTabReserve,
                                    onToggleSection = completedViewModel::toggleCategoryExpanded,
                                    onRestoreTask = completedViewModel::restoreTask,
                                    onOpenMemory = { activeDetailMemoryId = it },
                                )
                            }
                        }
                    }
                }

                // Floating inset frosted-glass pill navigation bar (phones, hidden while typing)
                if (!isTablet) {
                    AnimatedVisibility(
                        visible = !imeVisible,
                        enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                        exit = fadeOut(tween(120)) + slideOutVertically { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
                    ) {
                        CompositionLocalProvider(LocalEchoHazeState provides hazeState) {
                            GlassTabBar(
                                selectedTab = selectedTab,
                                onSelectTab = { selectedTab = it },
                            )
                        }
                    }
                }

                // Monochrome glass snackbar host (Undo category deletion)
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(
                            start = EchoSpacing.Lg,
                            end = EchoSpacing.Lg,
                            bottom = if (isTablet) EchoSpacing.Lg else 88.dp,
                        ),
                ) { data ->
                    Snackbar(
                        modifier = Modifier
                            .clip(EchoShapes.Pill)
                            .border(1.dp, EchoColors.BorderStrong, EchoShapes.Pill),
                        containerColor = EchoColors.SurfaceElevated,
                        contentColor = EchoColors.TextPrimary,
                        action = {
                            data.visuals.actionLabel?.let { actionLabel ->
                                TextButton(onClick = { data.performAction() }) {
                                    Text(
                                        text = actionLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EchoColors.TextPrimary,
                                    )
                                }
                            }
                        },
                    ) {
                        Text(
                            text = data.visuals.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }
                }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            prefs = homeState.prefs,
            totalMemoriesCount = chatState.totalMemoriesCount,
            backupService = container.backupService,
            onDismiss = { showSettings = false },
            onSaveDisplayName = { name ->
                scope.launch { container.preferences.setUserName(name) }
            },
            onToggleAi = { enabled ->
                scope.launch { container.preferences.setAiEnabled(enabled) }
            },
            onTestAiConnection = { container.aiService.testConnection() },
            onToggleReducedGlass = { reduced ->
                scope.launch { container.preferences.setReducedGlassOverride(reduced) }
            },
            onToggleWaterReminders = { enabled ->
                scope.launch { container.preferences.setWaterRemindersEnabled(enabled) }
            },
            onSelectWaterIntervalHours = { hrs ->
                scope.launch { container.preferences.setWaterReminderIntervalHours(hrs) }
            },
            onMasterDeleteAllMemories = {
                scope.launch {
                    val deleted = container.repository.deleteAllMemories()
                    chatViewModel.startNewChat()
                    showSettings = false
                    snackbarHostState.showSnackbar(
                        message = "Deleted all $deleted memories",
                        duration = SnackbarDuration.Short,
                    )
                }
            },
        )
    }
}
