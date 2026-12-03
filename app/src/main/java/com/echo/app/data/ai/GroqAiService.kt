package com.echo.app.data.ai

import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.EchoSeedData
import com.echo.app.data.room.MemoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

// AI PROVIDER PLACEHOLDER: Groq implementation over OpenAI-compatible HTTP endpoints.
class GroqAiService(
    private val apiKeyProvider: () -> String,
    private val aiEnabledProvider: () -> Boolean,
    private val baseUrl: String = DEFAULT_BASE_URL,
    client: OkHttpClient? = null,
) : AiService {

    companion object {
        const val DEFAULT_BASE_URL = "https://api.groq.com/openai/v1"

        // Verified against GET https://api.groq.com/openai/v1/models
        const val AI_MODEL_NAME = "openai/gpt-oss-20b"

        private const val TIMEOUT_SECONDS = 45L
        private const val RETRY_BACKOFF_MS = 650L
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    private val httpClient: OkHttpClient = client ?: OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    private val modelMutex = Mutex()

    @Volatile
    private var resolvedModelId: String? = null

    @Volatile
    private var resolvedSupportsJsonMode: Boolean = true

    @Volatile
    private var resolvedSupportsReasoningEffort: Boolean = false

    override suspend fun suggestCategory(
        text: String,
        categories: List<CategoryEntity>,
    ): Result<String> {
        val analysis = analyzeMemory(text, categories)
        return if (analysis.error != null) {
            Result.failure(IllegalStateException(analysis.error.userMessage))
        } else {
            Result.success(analysis.categoryId)
        }
    }

    override suspend fun scoreImportance(text: String): Result<Float> {
        val analysis = analyzeMemory(text, emptyList())
        return if (analysis.error != null) {
            Result.failure(IllegalStateException(analysis.error.userMessage))
        } else {
            Result.success(analysis.importance)
        }
    }

    override suspend fun suggestReminderTime(text: String, nowMs: Long): Result<Long?> {
        val analysis = analyzeMemory(text, emptyList(), nowMs)
        return if (analysis.error != null) {
            Result.failure(IllegalStateException(analysis.error.userMessage))
        } else {
            Result.success(analysis.reminderAtMs)
        }
    }

    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!aiEnabledProvider()) {
            return@withContext Result.failure(IllegalStateException(AiError.Disabled.userMessage))
        }
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException(AiError.NotConfigured.userMessage))
        }
        resolvedModelId = null
        ensureModelVerified(apiKey).map { modelId ->
            "Connected to Groq ($modelId)"
        }.recoverCatching { throwable ->
            val msg = (throwable as? GroqException)?.aiError?.userMessage
                ?: mapThrowable(throwable).userMessage
            throw IllegalStateException(msg)
        }
    }

    override suspend fun analyzeMemory(
        text: String,
        categories: List<CategoryEntity>,
        nowMs: Long,
    ): AiMemorySuggestion = withContext(Dispatchers.IO) {
        val fallbackCategory = categories.firstOrNull { it.id == EchoSeedData.CAT_IDEAS_THOUGHTS }
            ?: categories.firstOrNull()
        val fallbackId = fallbackCategory?.id ?: EchoSeedData.CAT_IDEAS_THOUGHTS
        val fallbackName = fallbackCategory?.name ?: GroqJsonParser.DEFAULT_CATEGORY_NAME

        fun fallbackWithError(error: AiError?): AiMemorySuggestion = AiMemorySuggestion(
            categoryId = fallbackId,
            categoryName = fallbackName,
            importance = GroqJsonParser.DEFAULT_IMPORTANCE,
            reminderAtMs = null,
            isFallback = true,
            error = error,
        )

        if (!aiEnabledProvider()) {
            return@withContext fallbackWithError(AiError.Disabled)
        }
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            return@withContext fallbackWithError(AiError.NotConfigured)
        }

        val modelResolution = ensureModelVerified(apiKey)
        if (modelResolution.isFailure) {
            val err = (modelResolution.exceptionOrNull() as? GroqException)?.aiError
                ?: mapThrowable(modelResolution.exceptionOrNull() ?: IOException())
            return@withContext fallbackWithError(err)
        }

        val categoryList = if (categories.isNotEmpty()) {
            categories.joinToString(", ") { it.name }
        } else {
            "Events & tasks, Ideas & thoughts, Work & study, Personal"
        }
        val isoNow = DateTimeFormatter.ISO_OFFSET_DATE_TIME
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(nowMs))

        val systemPrompt = """
            You organize private personal memories.
            Return ONLY a compact JSON object with keys:
            - "category": exact match from [$categoryList]
            - "importance": float from 0.0 to 1.0 (0.85+ urgent/key, 0.5 normal, 0.2 minor)
            - "reminderAt": ISO-8601 datetime with offset if the text mentions a specific future time/event/deadline, otherwise null.
            Current local datetime: $isoNow.
        """.trimIndent()

        val requestPayload = GroqChatRequest(
            model = resolvedModelId ?: AI_MODEL_NAME,
            messages = listOf(
                GroqMessage(role = "system", content = systemPrompt),
                GroqMessage(role = "user", content = text.take(2500)),
            ),
            temperature = 0.2,
            maxTokens = 600,
            stream = false,
            responseFormat = if (resolvedSupportsJsonMode) GroqResponseFormat("json_object") else null,
            reasoningEffort = if (resolvedSupportsReasoningEffort) "low" else null,
        )

        val responseResult = executeWithRetry {
            executeChatCompletion(apiKey, requestPayload)
        }

        responseResult.fold(
            onSuccess = { content ->
                val parsed = GroqJsonParser.parseMemoryAnalysis(content, categories, nowMs)
                val matchedCat = categories.firstOrNull {
                    it.name.equals(parsed.categoryName, ignoreCase = true)
                }
                AiMemorySuggestion(
                    categoryId = matchedCat?.id ?: fallbackId,
                    categoryName = matchedCat?.name ?: parsed.categoryName,
                    importance = parsed.importance,
                    reminderAtMs = parsed.reminderAtMs,
                    isFallback = parsed.isFallback,
                    error = null,
                )
            },
            onFailure = { throwable ->
                val aiError = (throwable as? GroqException)?.aiError
                    ?: mapThrowable(throwable)
                fallbackWithError(aiError)
            },
        )
    }

    override fun answerQuestion(
        question: String,
        relevantMemories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        liveContextSummary: String,
    ): Flow<AiStreamEvent> = chatWithMemories(
        messages = listOf(ChatTurn(role = "user", content = question)),
        relevantMemories = relevantMemories,
        categoriesById = categoriesById,
        liveContextSummary = liveContextSummary,
    )

    override fun chatWithMemories(
        messages: List<ChatTurn>,
        relevantMemories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        liveContextSummary: String,
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Loading)

        if (!aiEnabledProvider()) {
            emit(AiStreamEvent.Failed(AiError.Disabled))
            return@flow
        }
        val apiKey = apiKeyProvider().trim()
        if (apiKey.isEmpty()) {
            emit(AiStreamEvent.Failed(AiError.NotConfigured))
            return@flow
        }

        val modelResolution = ensureModelVerified(apiKey)
        if (modelResolution.isFailure) {
            val err = (modelResolution.exceptionOrNull() as? GroqException)?.aiError
                ?: mapThrowable(modelResolution.exceptionOrNull() ?: IOException())
            emit(AiStreamEvent.Failed(err))
            return@flow
        }

        val contextBlock = buildMemoriesContext(relevantMemories, categoriesById)
        val liveBlock = if (liveContextSummary.isNotBlank()) {
            "\nToday status:\n$liveContextSummary\n"
        } else {
            ""
        }
        val systemPrompt = """
            You are Echo, a calm, helpful personal second-brain assistant.
            You have access to the user's relevant saved memories and today's status below.
            - For personal questions (schedules, notes, tasks, hydration, people, reminders), answer accurately from the provided memories and today status. If a requested personal detail is absent, clearly say "I don't see that in your memories."
            - For greetings or general conversational questions, respond warmly and concisely.
            $liveBlock
            Saved memories:
            $contextBlock
        """.trimIndent()

        val recentTurns = messages.takeLast(8).map {
            GroqMessage(
                role = if (it.role == "assistant") "assistant" else "user",
                content = it.content.take(2000),
            )
        }

        val streamRequest = GroqChatRequest(
            model = resolvedModelId ?: AI_MODEL_NAME,
            messages = listOf(GroqMessage(role = "system", content = systemPrompt)) + recentTurns,
            temperature = 0.3,
            maxTokens = 1024,
            stream = true,
            reasoningEffort = if (resolvedSupportsReasoningEffort) "low" else null,
        )

        val accumulated = StringBuilder()

        // Real-time SSE emission; falls back to standard non-streaming only if SSE yields no content
        // or encounters a stream read issue (not auth/404/429).
        val sseOutcome = tryStreamRealTime(
            apiKey = apiKey,
            request = streamRequest,
            onDelta = { chunk ->
                accumulated.append(chunk)
                emit(AiStreamEvent.Delta(chunk))
            },
        )

        if (sseOutcome.isSuccess) {
            val finalOutput = accumulated.toString().trim()
            if (finalOutput.isNotEmpty()) {
                emit(AiStreamEvent.Completed(finalOutput))
                return@flow
            }
        } else {
            val streamErr = (sseOutcome.exceptionOrNull() as? GroqException)?.aiError
            if (streamErr is AiError.Unauthorized || streamErr is AiError.ModelNotFound) {
                emit(AiStreamEvent.Failed(streamErr))
                return@flow
            }
        }

        // Non-streaming fallback with one retry
        val fallbackReq = streamRequest.copy(stream = false)
        val normalResult = executeWithRetry {
            executeChatCompletion(apiKey, fallbackReq)
        }
        normalResult.fold(
            onSuccess = { full ->
                val text = full.trim().ifEmpty { "I don't see that in your memories." }
                if (accumulated.isEmpty()) {
                    emit(AiStreamEvent.Delta(text))
                }
                emit(AiStreamEvent.Completed(text))
            },
            onFailure = { throwable ->
                val err = (throwable as? GroqException)?.aiError ?: mapThrowable(throwable)
                emit(AiStreamEvent.Failed(err))
            },
        )
    }.flowOn(Dispatchers.IO)

    private suspend fun tryStreamRealTime(
        apiKey: String,
        request: GroqChatRequest,
        onDelta: suspend (String) -> Unit,
    ): Result<Unit> {
        return try {
            val bodyJson = json.encodeToString(request)
            val httpReq = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "text/event-stream")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(httpReq).execute().use { response ->
                if (!response.isSuccessful) {
                    throw GroqException(mapHttpStatus(response.code, response.body?.string()))
                }
                val source = response.body?.source()
                    ?: throw GroqException(AiError.Unexpected("Empty response stream"))
                while (!source.exhausted()) {
                    val line = source.readUtf8Line() ?: break
                    val trimmed = line.trim()
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue
                    val delta = parseSseDelta(data)
                    if (!delta.isNullOrEmpty()) {
                        onDelta(delta)
                    }
                }
            }
            Result.success(Unit)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    internal fun parseSseDelta(dataJson: String): String? {
        return runCatching {
            val root = json.parseToJsonElement(dataJson).jsonObject
            val choices = root["choices"]?.jsonArray ?: return null
            val first = choices.firstOrNull()?.jsonObject ?: return null
            val deltaObj = first["delta"]?.jsonObject ?: return null
            deltaObj["content"]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    private suspend fun ensureModelVerified(apiKey: String): Result<String> {
        resolvedModelId?.let { return Result.success(it) }
        return modelMutex.withLock {
            resolvedModelId?.let { return@withLock Result.success(it) }
            val req = Request.Builder()
                .url("${baseUrl.trimEnd('/')}/models")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()

            executeWithRetry {
                httpClient.newCall(req).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw GroqException(mapHttpStatus(response.code, rawBody))
                    }
                    val parsed = json.decodeFromString<GroqModelsResponse>(rawBody)
                    val activeModels = parsed.data.filter { model ->
                        val active = model.active ?: true
                        val inText = model.inputModalities?.contains("text") ?: true
                        val outText = model.outputModalities?.contains("text") ?: true
                        val idLower = model.id.lowercase()
                        val isExcluded = idLower.contains("whisper") ||
                            idLower.contains("guard") ||
                            idLower.contains("safeguard") ||
                            idLower.contains("orpheus") ||
                            idLower.contains("tts")
                        active && inText && outText && !isExcluded
                    }

                    val preferred = activeModels.firstOrNull { it.id == AI_MODEL_NAME }
                        ?: activeModels.firstOrNull()
                        ?: throw GroqException(AiError.ModelNotFound)

                    resolvedModelId = preferred.id
                    resolvedSupportsJsonMode = preferred.supportedFeatures
                        ?.contains("json_mode") ?: true
                    resolvedSupportsReasoningEffort = preferred.supportedFeatures
                        ?.contains("reasoning") ?: false
                    preferred.id
                }
            }
        }
    }

    private fun executeChatCompletion(apiKey: String, request: GroqChatRequest): String {
        val bodyJson = json.encodeToString(request)
        val httpReq = Request.Builder()
            .url("${baseUrl.trimEnd('/')}/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(httpReq).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw GroqException(mapHttpStatus(response.code, rawBody))
            }
            val parsed = json.decodeFromString<GroqChatResponse>(rawBody)
            return parsed.choices.firstOrNull()?.message?.content.orEmpty()
        }
    }

    private suspend fun <T> executeWithRetry(block: () -> T): Result<T> {
        var lastError: Throwable? = null
        repeat(2) { attempt ->
            try {
                return Result.success(block())
            } catch (t: Throwable) {
                lastError = t
                val aiErr = (t as? GroqException)?.aiError
                val retryable = aiErr == null ||
                    aiErr is AiError.Timeout ||
                    aiErr is AiError.RateLimited
                if (!retryable || attempt == 1) {
                    return Result.failure(t)
                }
                delay(RETRY_BACKOFF_MS * (attempt + 1))
            }
        }
        return Result.failure(lastError ?: GroqException(AiError.Unexpected("Request failed")))
    }

    private fun buildMemoriesContext(
        memories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
    ): String {
        if (memories.isEmpty()) return "(No saved memories)"
        return memories.joinToString("\n") { mem ->
            val cat = categoriesById[mem.categoryId]?.name ?: "Uncategorized"
            val whenStr = mem.dueAt?.let { " | Due: ${DateTimeUtils.formatDateTimeShort(it)}" }.orEmpty()
            val status = if (mem.completedAt != null) " | Completed" else ""
            val pin = if (mem.isPinned) " | Pinned" else ""
            "- [${mem.type.name} | $cat$whenStr$status$pin] ${mem.title}: ${mem.content.take(260)}"
        }
    }

    private fun mapHttpStatus(code: Int, body: String?): AiError {
        return when (code) {
            401, 403 -> AiError.Unauthorized
            404 -> AiError.ModelNotFound
            429 -> AiError.RateLimited
            else -> AiError.Unexpected("Groq error ($code). ${body?.take(100).orEmpty()}".trim())
        }
    }

    private fun mapThrowable(t: Throwable): AiError {
        return when (t) {
            is SocketTimeoutException -> AiError.Timeout
            is UnknownHostException, is IOException -> AiError.Offline
            else -> AiError.Unexpected(t.message ?: "Something went wrong")
        }
    }
}

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

private class GroqException(val aiError: AiError) : RuntimeException(aiError.userMessage)

@Serializable
private data class GroqModelsResponse(
    val data: List<GroqModelInfo> = emptyList(),
)

@Serializable
private data class GroqModelInfo(
    val id: String,
    val active: Boolean? = null,
    @kotlinx.serialization.SerialName("input_modalities")
    val inputModalities: List<String>? = null,
    @kotlinx.serialization.SerialName("output_modalities")
    val outputModalities: List<String>? = null,
    @kotlinx.serialization.SerialName("supported_features")
    val supportedFeatures: List<String>? = null,
)

@Serializable
private data class GroqChatRequest(
    val model: String,
    val messages: List<GroqMessage>,
    val temperature: Double = 0.2,
    @kotlinx.serialization.SerialName("max_tokens")
    val maxTokens: Int = 256,
    val stream: Boolean = false,
    @kotlinx.serialization.SerialName("response_format")
    val responseFormat: GroqResponseFormat? = null,
    @kotlinx.serialization.SerialName("reasoning_effort")
    val reasoningEffort: String? = null,
)

@Serializable
private data class GroqMessage(
    val role: String,
    val content: String,
)

@Serializable
private data class GroqResponseFormat(
    val type: String,
)

@Serializable
private data class GroqChatResponse(
    val choices: List<GroqChoice> = emptyList(),
)

@Serializable
private data class GroqChoice(
    val message: GroqMessage? = null,
)
