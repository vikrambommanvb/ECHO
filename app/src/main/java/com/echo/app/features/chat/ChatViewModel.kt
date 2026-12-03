package com.echo.app.features.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.ai.AiError
import com.echo.app.data.ai.AiService
import com.echo.app.data.ai.AiStreamEvent
import com.echo.app.data.ai.ChatTurn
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val groundedCount: Int = 0,
    val errorMessage: String? = null,
    val savedAsMemory: Boolean = false,
)

data class ChatUiState(
    val prefs: EchoUserPrefs = EchoUserPrefs(),
    val input: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val totalMemoriesCount: Int = 0,
)

class ChatViewModel(
    private val repository: EchoRepository,
    private val preferences: EchoPreferences,
    private val aiService: AiService,
) : ViewModel() {

    private val inputText = MutableStateFlow("")
    private val messagesFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val isSendingFlow = MutableStateFlow(false)
    private var activeJob: Job? = null

    val uiState: StateFlow<ChatUiState> = combine(
        preferences.preferencesFlow,
        repository.observeAllMemories(),
        inputText,
        messagesFlow,
        isSendingFlow,
    ) { prefs, allMemories, input, messages, sending ->
        ChatUiState(
            prefs = prefs,
            input = input,
            messages = messages,
            isSending = sending,
            totalMemoriesCount = allMemories.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    fun onInputChange(value: String) {
        inputText.value = value
    }

    fun startNewChat() {
        activeJob?.cancel()
        isSendingFlow.value = false
        messagesFlow.value = emptyList()
    }

    fun sendMessage(overridePrompt: String? = null) {
        val text = (overridePrompt ?: inputText.value).trim()
        if (text.isEmpty() || isSendingFlow.value) return
        if (overridePrompt == null) {
            inputText.value = ""
        }

        val userMsg = ChatMessage(isUser = true, text = text)
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true,
        )

        val historySnapshot = messagesFlow.value + userMsg
        messagesFlow.value = historySnapshot + assistantPlaceholder
        isSendingFlow.value = true

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            val allMemories = repository.getAllMemoriesSync()
            val categoriesById = repository.getAllCategories().associateBy { it.id }
            val relevant = MemoryContextSelector.selectRelevant(
                query = text,
                memories = allMemories,
                categoriesById = categoriesById,
            )
            val currentPrefs = uiState.value.prefs
            val activeTasksCount = allMemories.count {
                it.completedAt == null && (it.type == MemoryType.TASK || it.type == MemoryType.EVENT)
            }
            val liveSummary = buildString {
                append("Local time: ${DateTimeUtils.formatDateTimeShort(System.currentTimeMillis())}\n")
                append("Hydration today: ${currentPrefs.waterCount}/${EchoPreferences.MAX_WATER_GLASSES} glasses\n")
                append("Active tasks & events: $activeTasksCount\n")
                append("Total saved memories: ${allMemories.size}")
            }

            // Update grounded count on the assistant bubble
            updateAssistantMessage(assistantMsgId) { it.copy(groundedCount = relevant.size) }

            val turns = historySnapshot
                .filter { it.text.isNotBlank() && it.errorMessage == null }
                .takeLast(8)
                .map { ChatTurn(role = if (it.isUser) "user" else "assistant", content = it.text) }

            aiService.chatWithMemories(turns, relevant, categoriesById, liveSummary).collect { event ->
                when (event) {
                    is AiStreamEvent.Loading -> {
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(isStreaming = true, errorMessage = null)
                        }
                    }
                    is AiStreamEvent.Delta -> {
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(text = it.text + event.textChunk, isStreaming = true)
                        }
                    }
                    is AiStreamEvent.Completed -> {
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(text = event.fullText, isStreaming = false, errorMessage = null)
                        }
                        isSendingFlow.value = false
                    }
                    is AiStreamEvent.Failed -> {
                        val fallback = if (event.error is AiError.Disabled || event.error is AiError.NotConfigured) {
                            buildLocalFallback(text, relevant, categoriesById, currentPrefs)
                        } else {
                            null
                        }
                        updateAssistantMessage(assistantMsgId) {
                            it.copy(
                                text = fallback ?: it.text,
                                isStreaming = false,
                                errorMessage = if (fallback != null) null else event.error.userMessage,
                            )
                        }
                        isSendingFlow.value = false
                    }
                }
            }
            isSendingFlow.value = false
        }
    }

    fun retryLastMessage() {
        val lastUser = messagesFlow.value.lastOrNull { it.isUser } ?: return
        // Drop the trailing failed assistant bubble so retry stays clean
        val trimmed = messagesFlow.value.dropLastWhile { !it.isUser }
        messagesFlow.value = trimmed.dropLast(1)
        sendMessage(lastUser.text)
    }

    fun saveReplyAsMemory(messageId: String) {
        val msg = messagesFlow.value.firstOrNull { it.id == messageId } ?: return
        if (msg.text.isBlank() || msg.savedAsMemory) return
        viewModelScope.launch {
            repository.createMemory(
                type = MemoryType.TEXT,
                title = msg.text.lineSequence().firstOrNull()?.take(60) ?: "Echo note",
                content = msg.text,
                categoryId = EchoSeedData.CAT_IDEAS_THOUGHTS,
                importance = 0.6f,
            )
            updateAssistantMessage(messageId) { it.copy(savedAsMemory = true) }
        }
    }

    private fun updateAssistantMessage(id: String, transform: (ChatMessage) -> ChatMessage) {
        messagesFlow.update { list ->
            list.map { if (it.id == id) transform(it) else it }
        }
    }

    private fun buildLocalFallback(
        query: String,
        relevant: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        prefs: EchoUserPrefs,
    ): String {
        val lower = query.lowercase()
        if (lower.contains("water") || lower.contains("hydrat") || lower.contains("glass")) {
            return "You've logged ${prefs.waterCount}/${EchoPreferences.MAX_WATER_GLASSES} glasses of water today."
        }
        if (relevant.isEmpty()) {
            return "AI is off or unconfigured, and no matching local memories were found."
        }
        return buildString {
            append("From your local memories:\n")
            relevant.take(4).forEach { mem ->
                val cat = categoriesById[mem.categoryId]?.name ?: "Memory"
                append("• [$cat] ${mem.title}: ${mem.content.take(120)}\n")
            }
        }.trim()
    }

    companion object {
        fun factory(
            repository: EchoRepository,
            preferences: EchoPreferences,
            aiService: AiService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ChatViewModel(repository, preferences, aiService) as T
            }
        }
    }
}
