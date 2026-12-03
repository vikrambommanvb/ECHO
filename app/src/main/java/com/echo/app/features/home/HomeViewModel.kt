package com.echo.app.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.ai.AiError
import com.echo.app.data.ai.AiMemorySuggestion
import com.echo.app.data.ai.AiService
import com.echo.app.data.ai.AiStreamEvent
import com.echo.app.data.ai.MemoryContextSelector
import com.echo.app.data.datastore.EchoPreferences
import com.echo.app.data.datastore.EchoUserPrefs
import com.echo.app.data.repositories.EchoRepository
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.EchoSeedData
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SuggestionSheetState(
    val memory: MemoryEntity,
    val isLoading: Boolean = false,
    val suggestion: AiMemorySuggestion? = null,
    val selectedCategoryId: String = memory.categoryId,
    val selectedType: MemoryType = memory.type,
    val selectedReminderAtMs: Long? = null,
    val errorMessage: String? = null,
)

data class AskSheetState(
    val question: String = "",
    val answer: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val matchedCount: Int = 0,
    val isExpanded: Boolean = true,
)

data class HomeUiState(
    val prefs: EchoUserPrefs = EchoUserPrefs(),
    val isLoadingToday: Boolean = true,
    val todayItems: List<MemoryEntity> = emptyList(),
    val pinnedMemories: List<MemoryEntity> = emptyList(),
    val activeReminderMemoryIds: Set<String> = emptySet(),
    val categories: List<CategoryEntity> = emptyList(),
    val captureText: String = "",
    val askModeActive: Boolean = false,
    val suggestionSheet: SuggestionSheetState? = null,
    val askSheet: AskSheetState? = null,
    val showPlusSheet: Boolean = false,
    val pendingSharedImageUri: String? = null,
    val bannerError: String? = null,
)

class HomeViewModel(
    private val repository: EchoRepository,
    private val preferences: EchoPreferences,
    private val aiService: AiService,
) : ViewModel() {

    private val localControls = MutableStateFlow(LocalHomeControls())
    private var qaJob: Job? = null
    private var aiAnalyzeJob: Job? = null

    val uiState: StateFlow<HomeUiState> = combine(
        preferences.preferencesFlow,
        repository.observeActiveTasksAndEvents(),
        repository.observePinnedMemories(),
        repository.observeActiveReminderMemoryIds(),
        repository.observeCategories(),
        localControls,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val prefs = values[0] as EchoUserPrefs
        @Suppress("UNCHECKED_CAST")
        val activeItems = values[1] as List<MemoryEntity>
        @Suppress("UNCHECKED_CAST")
        val pinned = values[2] as List<MemoryEntity>
        @Suppress("UNCHECKED_CAST")
        val reminderIds = values[3] as List<String>
        @Suppress("UNCHECKED_CAST")
        val categories = values[4] as List<CategoryEntity>
        val controls = values[5] as LocalHomeControls

        val todayOnly = activeItems.filter { item ->
            item.dueAt == null || DateTimeUtils.isDueTodayOrUpcoming(item.dueAt)
        }
        HomeUiState(
            prefs = prefs,
            isLoadingToday = false,
            todayItems = todayOnly,
            pinnedMemories = pinned,
            activeReminderMemoryIds = reminderIds.toSet(),
            categories = categories,
            captureText = controls.captureText,
            askModeActive = controls.askModeActive,
            suggestionSheet = controls.suggestionSheet,
            askSheet = controls.askSheet,
            showPlusSheet = controls.showPlusSheet,
            pendingSharedImageUri = controls.pendingSharedImageUri,
            bannerError = controls.bannerError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun onCaptureTextChanged(text: String) {
        localControls.update { it.copy(captureText = text) }
    }

    fun toggleAskMode(force: Boolean? = null) {
        localControls.update { state ->
            val next = force ?: !state.askModeActive
            state.copy(askModeActive = next)
        }
    }

    fun setPlusSheetVisible(visible: Boolean) {
        localControls.update { it.copy(showPlusSheet = visible) }
    }

    fun clearBannerError() {
        localControls.update { it.copy(bannerError = null) }
    }

    fun logWaterGlass() {
        viewModelScope.launch {
            preferences.incrementWater()
        }
    }

    fun resetWaterGlasses() {
        viewModelScope.launch {
            preferences.resetWater()
        }
    }

    fun completeItem(memoryId: String) {
        viewModelScope.launch {
            runCatching { repository.completeMemory(memoryId) }
                .onFailure {
                    localControls.update { s -> s.copy(bannerError = "Couldn't complete item.") }
                }
        }
    }

    fun scheduleTaskReminder(memory: MemoryEntity, scheduledAtMs: Long) {
        viewModelScope.launch {
            val updated = repository.updateMemory(
                memory = memory,
                dueAt = scheduledAtMs,
            )
            repository.scheduleOrReplaceReminder(updated.id, updated.title, scheduledAtMs)
        }
    }

    fun clearTaskReminder(memoryId: String) {
        viewModelScope.launch {
            repository.clearReminder(memoryId)
        }
    }

    fun submitCaptureBar() {
        val snapshot = uiState.value
        val text = snapshot.captureText.trim()
        if (text.isEmpty()) return

        val shouldAsk = snapshot.askModeActive || looksLikeQuestion(text)
        localControls.update { it.copy(captureText = "") }

        if (shouldAsk) {
            askEcho(text)
        } else {
            captureAndAnalyze(
                title = text.lineSequence().firstOrNull()?.take(64) ?: text,
                content = text,
                type = MemoryType.TEXT,
                imageUri = snapshot.pendingSharedImageUri,
            )
            localControls.update { it.copy(pendingSharedImageUri = null) }
        }
    }

    fun handleIncomingShare(sharedText: String?, sharedImageUri: String?) {
        val text = sharedText?.trim().orEmpty()
        if (text.isBlank() && sharedImageUri == null) return

        val title = when {
            text.isNotBlank() -> text.lineSequence().firstOrNull()?.take(60) ?: "Shared note"
            else -> "Shared photo"
        }
        captureAndAnalyze(
            title = title,
            content = text.ifBlank { "Captured from Share Sheet" },
            type = MemoryType.TEXT,
            imageUri = sharedImageUri,
        )
    }

    fun capturePhotoMemory(imageUri: String, caption: String = "") {
        captureAndAnalyze(
            title = caption.ifBlank { "Photo memory" },
            content = caption.ifBlank { "Saved photo memory" },
            type = MemoryType.TEXT,
            imageUri = imageUri,
        )
    }

    fun captureDetailedMemory(
        title: String,
        content: String,
        type: MemoryType,
        categoryId: String,
        dueAt: Long?,
        reminderAtMs: Long?,
        imageUri: String?,
        requestAiSuggestion: Boolean,
    ) {
        viewModelScope.launch {
            val saved = repository.createMemory(
                type = type,
                title = title,
                content = content,
                categoryId = categoryId,
                importance = if (type == MemoryType.EVENT || type == MemoryType.TASK) 0.72f else 0.5f,
                imageUri = imageUri,
                dueAt = dueAt,
                reminderAtMs = reminderAtMs,
            )
            localControls.update { it.copy(showPlusSheet = false, pendingSharedImageUri = null) }
            if (requestAiSuggestion && uiState.value.prefs.aiEnabled) {
                runAiAnalysisForMemory(saved)
            }
        }
    }

    fun saveVoiceMemory(audioPath: String, durationMs: Long) {
        viewModelScope.launch {
            val label = "Voice note (${DateTimeUtils.formatDuration(durationMs)})"
            val saved = repository.createMemory(
                type = MemoryType.VOICE,
                title = label,
                content = "Recorded locally on device (${DateTimeUtils.formatDuration(durationMs)})",
                categoryId = EchoSeedData.CAT_IDEAS_THOUGHTS,
                importance = 0.6f,
                audioPath = audioPath,
                audioDurationMs = durationMs,
            )
            localControls.update {
                it.copy(
                    suggestionSheet = SuggestionSheetState(
                        memory = saved,
                        isLoading = false,
                        selectedCategoryId = saved.categoryId,
                        selectedType = saved.type,
                    ),
                )
            }
        }
    }

    private fun captureAndAnalyze(
        title: String,
        content: String,
        type: MemoryType,
        imageUri: String?,
    ) {
        viewModelScope.launch {
            val defaultCat = uiState.value.categories
                .firstOrNull { it.id == EchoSeedData.CAT_IDEAS_THOUGHTS }
                ?.id
                ?: uiState.value.categories.firstOrNull()?.id
                ?: EchoSeedData.CAT_IDEAS_THOUGHTS

            // Save immediately so nothing is ever lost even if AI fails or user is offline.
            val saved = repository.createMemory(
                type = type,
                title = title,
                content = content,
                categoryId = defaultCat,
                importance = 0.5f,
                imageUri = imageUri,
            )
            runAiAnalysisForMemory(saved)
        }
    }

    private fun runAiAnalysisForMemory(memory: MemoryEntity) {
        val prefs = uiState.value.prefs
        val categories = uiState.value.categories
        if (!prefs.aiEnabled) {
            localControls.update {
                it.copy(
                    suggestionSheet = SuggestionSheetState(
                        memory = memory,
                        isLoading = false,
                        selectedCategoryId = memory.categoryId,
                        selectedType = memory.type,
                        errorMessage = null,
                    ),
                )
            }
            return
        }

        aiAnalyzeJob?.cancel()
        aiAnalyzeJob = viewModelScope.launch {
            localControls.update {
                it.copy(
                    suggestionSheet = SuggestionSheetState(
                        memory = memory,
                        isLoading = true,
                        selectedCategoryId = memory.categoryId,
                        selectedType = memory.type,
                    ),
                )
            }

            val textToAnalyze = "${memory.title}\n${memory.content}".trim()
            val suggestion = aiService.analyzeMemory(textToAnalyze, categories)
            val suggestedType = when {
                suggestion.reminderAtMs != null && memory.type == MemoryType.TEXT -> MemoryType.TASK
                else -> memory.type
            }
            localControls.update { state ->
                val current = state.suggestionSheet ?: return@update state
                if (current.memory.id != memory.id) return@update state
                state.copy(
                    suggestionSheet = current.copy(
                        isLoading = false,
                        suggestion = suggestion,
                        selectedCategoryId = suggestion.categoryId,
                        selectedType = suggestedType,
                        selectedReminderAtMs = suggestion.reminderAtMs,
                        errorMessage = suggestion.error?.userMessage,
                    ),
                )
            }
        }
    }

    fun retryAiSuggestion() {
        val sheet = localControls.value.suggestionSheet ?: return
        runAiAnalysisForMemory(sheet.memory)
    }

    fun selectSuggestionCategory(categoryId: String) {
        localControls.update { state ->
            val sheet = state.suggestionSheet ?: return@update state
            state.copy(suggestionSheet = sheet.copy(selectedCategoryId = categoryId))
        }
    }

    fun selectSuggestionType(type: MemoryType) {
        localControls.update { state ->
            val sheet = state.suggestionSheet ?: return@update state
            state.copy(suggestionSheet = sheet.copy(selectedType = type))
        }
    }

    fun selectSuggestionReminder(reminderAtMs: Long?) {
        localControls.update { state ->
            val sheet = state.suggestionSheet ?: return@update state
            state.copy(suggestionSheet = sheet.copy(selectedReminderAtMs = reminderAtMs))
        }
    }

    fun confirmSuggestionSheet(scheduleReminder: Boolean = true) {
        val sheet = localControls.value.suggestionSheet ?: return
        viewModelScope.launch {
            val importance = sheet.suggestion?.importance ?: sheet.memory.importance
            val reminderTime = if (scheduleReminder) sheet.selectedReminderAtMs else null
            val updated = repository.updateMemory(
                memory = sheet.memory,
                type = sheet.selectedType,
                categoryId = sheet.selectedCategoryId,
                importance = importance,
                dueAt = reminderTime ?: sheet.memory.dueAt,
            )
            if (reminderTime != null && reminderTime > System.currentTimeMillis()) {
                repository.scheduleOrReplaceReminder(updated.id, updated.title, reminderTime)
            }
            localControls.update { it.copy(suggestionSheet = null) }
        }
    }

    fun dismissSuggestionSheet() {
        localControls.update { it.copy(suggestionSheet = null) }
    }

    fun askEcho(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return

        qaJob?.cancel()
        qaJob = viewModelScope.launch {
            val allMemories = repository.getAllMemoriesSync()
            val categoriesById = repository.getAllCategories().associateBy { it.id }
            val relevant = MemoryContextSelector.selectRelevant(
                query = trimmed,
                memories = allMemories,
                categoriesById = categoriesById,
            )
            val currentPrefs = uiState.value.prefs
            val activeToday = uiState.value.todayItems
            val liveSummary = buildString {
                append("Local time: ${DateTimeUtils.formatDateTimeShort(System.currentTimeMillis())}\n")
                append("Hydration today: ${currentPrefs.waterCount}/${EchoPreferences.MAX_WATER_GLASSES} glasses\n")
                append("Active tasks & events today: ${activeToday.size}")
            }

            localControls.update {
                it.copy(
                    askSheet = AskSheetState(
                        question = trimmed,
                        answer = "",
                        isStreaming = true,
                        matchedCount = relevant.size,
                        isExpanded = true,
                    ),
                )
            }

            aiService.answerQuestion(trimmed, relevant, categoriesById, liveSummary).collect { event ->
                localControls.update { state ->
                    val current = state.askSheet ?: return@update state
                    when (event) {
                        is AiStreamEvent.Loading -> state.copy(
                            askSheet = current.copy(isStreaming = true, errorMessage = null),
                        )
                        is AiStreamEvent.Delta -> state.copy(
                            askSheet = current.copy(
                                answer = current.answer + event.textChunk,
                                isStreaming = true,
                            ),
                        )
                        is AiStreamEvent.Completed -> state.copy(
                            askSheet = current.copy(
                                answer = event.fullText,
                                isStreaming = false,
                                errorMessage = null,
                            ),
                        )
                        is AiStreamEvent.Failed -> {
                            val localFallback = if (event.error is AiError.Disabled || event.error is AiError.NotConfigured) {
                                buildLocalSearchFallback(trimmed, relevant, categoriesById, currentPrefs)
                            } else {
                                null
                            }
                            state.copy(
                                askSheet = current.copy(
                                    answer = localFallback ?: current.answer,
                                    isStreaming = false,
                                    errorMessage = if (localFallback != null) null else event.error.userMessage,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun buildLocalSearchFallback(
        question: String,
        relevant: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        prefs: EchoUserPrefs,
    ): String {
        val lower = question.lowercase()
        if (lower.contains("water") || lower.contains("hydrat") || lower.contains("glass")) {
            return "You've logged ${prefs.waterCount}/${EchoPreferences.MAX_WATER_GLASSES} glasses of water today."
        }
        if (relevant.isEmpty()) {
            return "I don't see that in your memories."
        }
        return buildString {
            append("From your saved memories (AI offline/disabled):\n")
            relevant.take(4).forEach { mem ->
                val cat = categoriesById[mem.categoryId]?.name ?: "Memory"
                append("• [${cat}] ${mem.title}: ${mem.content.take(120)}\n")
            }
        }.trim()
    }

    fun retryAskEcho() {
        val q = localControls.value.askSheet?.question ?: return
        askEcho(q)
    }

    fun toggleAskExpanded() {
        localControls.update { state ->
            val current = state.askSheet ?: return@update state
            state.copy(askSheet = current.copy(isExpanded = !current.isExpanded))
        }
    }

    fun dismissAskSheet() {
        qaJob?.cancel()
        localControls.update { it.copy(askSheet = null, askModeActive = false) }
    }

    private data class LocalHomeControls(
        val captureText: String = "",
        val askModeActive: Boolean = false,
        val suggestionSheet: SuggestionSheetState? = null,
        val askSheet: AskSheetState? = null,
        val showPlusSheet: Boolean = false,
        val pendingSharedImageUri: String? = null,
        val bannerError: String? = null,
    )

    companion object {
        private val questionStarters = listOf(
            "what ", "what's ", "whats ", "when ", "where ", "who ", "whom ", "whose ",
            "which ", "why ", "how ", "did i ", "do i ", "does ", "is my ", "are my ",
            "was my ", "were ", "have i ", "has ", "can you ", "could you ", "will i ",
            "would ", "tell me ", "show me ", "find ", "search ", "list ", "summarize ",
            "remind me what", "check ", "any ",
        )

        fun looksLikeQuestion(text: String): Boolean {
            val normalized = text.trim().lowercase()
            if (normalized.endsWith("?")) return true
            return questionStarters.any { normalized.startsWith(it) }
        }

        fun factory(
            repository: EchoRepository,
            preferences: EchoPreferences,
            aiService: AiService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(repository, preferences, aiService) as T
            }
        }
    }
}
