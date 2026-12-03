package com.echo.app.data.ai

import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.MemoryEntity
import kotlin.math.max

/**
 * Selects only the most relevant memories (capped at [maxCount] and [maxChars])
 * for Q&A prompts so the full database is never sent over the network.
 */
object MemoryContextSelector {
    private val stopWords = setOf(
        "the", "a", "an", "is", "are", "was", "were", "what", "when", "where",
        "who", "why", "how", "do", "did", "does", "my", "me", "i", "in", "on",
        "at", "to", "for", "of", "with", "about", "any", "have", "has", "had",
        "tell", "show", "find", "remind", "and", "or", "can", "you", "echo",
    )

    fun selectRelevant(
        query: String,
        memories: List<MemoryEntity>,
        categoriesById: Map<String, CategoryEntity>,
        maxCount: Int = 20,
        maxChars: Int = 6000,
        nowMs: Long = System.currentTimeMillis(),
    ): List<MemoryEntity> {
        if (memories.isEmpty()) return emptyList()

        val tokens = query.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()

        val scored = memories.map { memory ->
            val categoryName = categoriesById[memory.categoryId]?.name.orEmpty().lowercase()
            val titleLower = memory.title.lowercase()
            val contentLower = memory.content.lowercase()

            var score = 0f
            for (token in tokens) {
                if (titleLower.contains(token)) score += 4f
                if (contentLower.contains(token)) score += 2.5f
                if (categoryName.contains(token)) score += 2f
            }

            // Recency boost (within 14 days) + importance tie-breaker
            val ageDays = max(0f, (nowMs - memory.createdAt) / 86_400_000f)
            val recencyBoost = (1f / (1f + ageDays * 0.25f)) * 1.5f
            val importanceBoost = memory.importance * 1.2f

            memory to (score + recencyBoost + importanceBoost)
        }.sortedByDescending { it.second }

        val selected = mutableListOf<MemoryEntity>()
        var totalChars = 0
        for ((memory, _) in scored) {
            if (selected.size >= maxCount) break
            val approxChars = memory.title.length + memory.content.length + 64
            if (selected.isNotEmpty() && totalChars + approxChars > maxChars) break
            selected += memory
            totalChars += approxChars
        }
        return selected
    }
}
