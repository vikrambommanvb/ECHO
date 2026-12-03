package com.echo.app.data.ai

import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.MemoryEntity
import kotlinx.coroutines.flow.Flow

// AI PROVIDER PLACEHOLDER: GroqAiService is the active provider implementation.
// Swap or decorate this interface to introduce another provider or local model.
interface AiService {
    suspend fun suggestCategory(
        text: String,
        categories: List<CategoryEntity>,
    ): Result<String>

    suspend fun scoreImportance(text: String): Result<Float>

    suspend fun suggestReminderTime(
        text: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Result<Long?>

    suspend fun analyzeMemory(
        text: String,
        categories: List<CategoryEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): AiMemorySuggestion

    fun answerQuestion(
        question: String,
        relevantMemories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        liveContextSummary: String = "",
    ): Flow<AiStreamEvent>

    fun chatWithMemories(
        messages: List<ChatTurn>,
        relevantMemories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        liveContextSummary: String = "",
    ): Flow<AiStreamEvent>

    suspend fun testConnection(): Result<String>
}

data class ChatTurn(
    val role: String, // "user" or "assistant"
    val content: String,
)

data class AiMemorySuggestion(
    val categoryId: String,
    val categoryName: String,
    val importance: Float,
    val reminderAtMs: Long?,
    val isFallback: Boolean = false,
    val error: AiError? = null,
)

sealed interface AiStreamEvent {
    data object Loading : AiStreamEvent
    data class Delta(val textChunk: String) : AiStreamEvent
    data class Completed(val fullText: String) : AiStreamEvent
    data class Failed(val error: AiError) : AiStreamEvent
}

sealed class AiError(val userMessage: String) {
    data object NotConfigured : AiError("AI is not set up yet")
    data object Disabled : AiError("AI is turned off in Settings")
    data object Offline : AiError("You appear offline. Saved locally.")
    data object RateLimited : AiError("Echo is busy, try again in a moment")
    data object Unauthorized : AiError("Invalid Groq API key. Check your key in local.properties.")
    data object ModelNotFound : AiError("Configured AI model was not found on Groq.")
    data object Timeout : AiError("Echo took too long to respond. Try again.")
    data class Unexpected(val detail: String) : AiError(detail)
}
