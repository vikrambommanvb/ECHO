package com.echo.app.data.ai

import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.EchoSeedData
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class ParsedSuggestionPayload(
    val categoryName: String,
    val importance: Float,
    val reminderAtMs: Long?,
    val isFallback: Boolean,
)

/**
 * Fault-tolerant JSON extractor and validator for AI classification responses.
 * Strips markdown code fences, extracts the first JSON object, clamps importance
 * to [0.0, 1.0], and falls back safely to defaults on any malformed input.
 */
object GroqJsonParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    const val DEFAULT_CATEGORY_NAME = "Ideas & thoughts"
    const val DEFAULT_IMPORTANCE = 0.5f

    fun parseMemoryAnalysis(
        rawContent: String?,
        availableCategories: List<CategoryEntity>,
        nowMs: Long = System.currentTimeMillis(),
    ): ParsedSuggestionPayload {
        if (rawContent.isNullOrBlank()) {
            return defaultPayload()
        }

        val cleaned = stripCodeFences(rawContent)
        val firstJson = extractFirstJsonObject(cleaned) ?: return defaultPayload()

        return runCatching {
            val obj = json.parseToJsonElement(firstJson).jsonObject
            val rawCategory = obj.readString("category", "categoryName", "cat")
            val matchedCategory = matchCategory(rawCategory, availableCategories)
            val importance = obj.readFloat("importance", "score", "priority")
                ?.coerceIn(0f, 1f)
                ?: DEFAULT_IMPORTANCE
            val reminderAtMs = parseReminderTimestamp(
                raw = obj["reminderAt"] ?: obj["reminder_at"] ?: obj["reminderTime"] ?: obj["reminder"],
                nowMs = nowMs,
            )

            ParsedSuggestionPayload(
                categoryName = matchedCategory,
                importance = importance,
                reminderAtMs = reminderAtMs,
                isFallback = false,
            )
        }.getOrElse {
            defaultPayload()
        }
    }

    fun defaultPayload(): ParsedSuggestionPayload = ParsedSuggestionPayload(
        categoryName = DEFAULT_CATEGORY_NAME,
        importance = DEFAULT_IMPORTANCE,
        reminderAtMs = null,
        isFallback = true,
    )

    fun stripCodeFences(input: String): String {
        var text = input.trim()
        if (text.startsWith("```")) {
            val firstNewline = text.indexOf('\n')
            text = if (firstNewline != -1) {
                text.substring(firstNewline + 1)
            } else {
                text.removePrefix("```json").removePrefix("```")
            }
            val lastFence = text.lastIndexOf("```")
            if (lastFence != -1) {
                text = text.substring(0, lastFence)
            }
        }
        return text.trim()
    }

    fun extractFirstJsonObject(text: String): String? {
        val start = text.indexOf('{')
        if (start == -1) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in start until text.length) {
            val c = text[i]
            if (escaped) {
                escaped = false
                continue
            }
            if (c == '\\' && inString) {
                escaped = true
                continue
            }
            if (c == '"') {
                inString = !inString
                continue
            }
            if (!inString) {
                if (c == '{') depth++
                else if (c == '}') {
                    depth--
                    if (depth == 0) {
                        return text.substring(start, i + 1)
                    }
                }
            }
        }
        return null
    }

    private fun matchCategory(
        rawName: String?,
        categories: List<CategoryEntity>,
    ): String {
        if (rawName.isNullOrBlank()) return DEFAULT_CATEGORY_NAME
        val trimmed = rawName.trim()
        val exact = categories.firstOrNull { it.name.equals(trimmed, ignoreCase = true) }
        if (exact != null) return exact.name

        val partial = categories.firstOrNull {
            it.name.contains(trimmed, ignoreCase = true) ||
                trimmed.contains(it.name, ignoreCase = true)
        }
        if (partial != null) return partial.name

        val lower = trimmed.lowercase()
        val fallbackId = when {
            lower.contains("event") || lower.contains("task") || lower.contains("todo") || lower.contains("remind") ->
                EchoSeedData.CAT_EVENTS_TASKS
            lower.contains("work") || lower.contains("study") || lower.contains("code") || lower.contains("project") ->
                EchoSeedData.CAT_WORK_STUDY
            lower.contains("person") || lower.contains("health") || lower.contains("family") || lower.contains("friend") ->
                EchoSeedData.CAT_PERSONAL
            else -> EchoSeedData.CAT_IDEAS_THOUGHTS
        }
        return categories.firstOrNull { it.id == fallbackId }?.name ?: DEFAULT_CATEGORY_NAME
    }

    private fun parseReminderTimestamp(raw: JsonElement?, nowMs: Long): Long? {
        if (raw == null) return null
        val prim = runCatching { raw.jsonPrimitive }.getOrNull() ?: return null
        val str = prim.contentOrNull?.trim() ?: return null
        if (str.isEmpty() || str.equals("null", ignoreCase = true) || str.equals("none", ignoreCase = true)) {
            return null
        }

        // Epoch millis or seconds
        str.toLongOrNull()?.let { numeric ->
            val millis = if (numeric < 10_000_000_000L) numeric * 1000L else numeric
            return millis.takeIf { it > nowMs }
        }

        // Relative offset minutes e.g. "+120m"
        if (str.startsWith("+") && str.endsWith("m")) {
            val mins = str.drop(1).dropLast(1).toLongOrNull()
            if (mins != null && mins > 0) return nowMs + mins * 60_000L
        }

        // ISO-8601 instant with offset/Z
        runCatching { Instant.parse(str).toEpochMilli() }.getOrNull()?.let { millis ->
            return millis.takeIf { it > nowMs }
        }

        // ISO-8601 local date-time (no offset)
        runCatching {
            val ldt = LocalDateTime.parse(str, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
            ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }.getOrNull()?.let { millis ->
            return millis.takeIf { it > nowMs }
        }

        return null
    }

    private fun JsonObject.readString(vararg keys: String): String? {
        for (key in keys) {
            val element = this[key] ?: continue
            val content = runCatching { element.jsonPrimitive.contentOrNull }.getOrNull()
            if (!content.isNullOrBlank()) return content
        }
        return null
    }

    private fun JsonObject.readFloat(vararg keys: String): Float? {
        for (key in keys) {
            val element = this[key] ?: continue
            val prim = runCatching { element.jsonPrimitive }.getOrNull() ?: continue
            prim.floatOrNull?.let { return it }
            prim.contentOrNull?.lowercase()?.let { label ->
                return when (label) {
                    "high", "critical", "urgent" -> 0.85f
                    "medium", "moderate" -> 0.55f
                    "low", "minor" -> 0.25f
                    else -> label.toFloatOrNull()
                }
            }
        }
        return null
    }
}
