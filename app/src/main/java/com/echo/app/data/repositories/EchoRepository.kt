package com.echo.app.data.repositories

import com.echo.app.core.utils.SphericalPlacement
import com.echo.app.data.reminders.ReminderAlarmController
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.CategoryWithStats
import com.echo.app.data.room.DeletedCategorySnapshot
import com.echo.app.data.room.EchoDao
import com.echo.app.data.room.EchoSeedData
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.data.room.ReminderEntity
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class EchoRepository(
    private val dao: EchoDao,
    private val reminderController: ReminderAlarmController,
) {
    fun observeCategoriesWithStats(): Flow<List<CategoryWithStats>> =
        dao.observeCategoriesWithStats()

    fun observeCategories(): Flow<List<CategoryEntity>> =
        dao.observeCategories()

    fun observeAllMemories(): Flow<List<MemoryEntity>> =
        dao.observeAllMemories()

    fun observePinnedMemories(): Flow<List<MemoryEntity>> =
        dao.observePinnedMemories()

    fun observeHologramMemories(limit: Int = 200): Flow<List<MemoryEntity>> =
        dao.observeHologramMemories(limit)

    fun observeMemoriesByCategory(categoryId: String): Flow<List<MemoryEntity>> =
        dao.observeMemoriesByCategory(categoryId)

    fun observeActiveTasksAndEvents(): Flow<List<MemoryEntity>> =
        dao.observeActiveTasksAndEvents()

    fun observeCompletedMemories(): Flow<List<MemoryEntity>> =
        dao.observeCompletedMemories()

    fun observeMemoryById(id: String): Flow<MemoryEntity?> =
        dao.observeMemoryById(id)

    fun observeReminderForMemory(memoryId: String): Flow<ReminderEntity?> =
        dao.observeReminderForMemory(memoryId)

    fun observeActiveReminderMemoryIds(): Flow<List<String>> =
        dao.observeActiveReminderMemoryIds()

    suspend fun getAllCategories(): List<CategoryEntity> = dao.getAllCategories()

    suspend fun getAllMemoriesSync(): List<MemoryEntity> = dao.getAllMemoriesSync()

    suspend fun ensureSeedDataIfEmpty() {
        val existing = dao.getAllCategories()
        if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            dao.insertCategories(EchoSeedData.starterCategories(now))
            dao.insertMemories(EchoSeedData.starterMemories(now))
        }
    }

    suspend fun createCategory(name: String, iconKey: String): CategoryEntity {
        val now = System.currentTimeMillis()
        val category = CategoryEntity(
            id = "cat_${UUID.randomUUID()}",
            name = name.trim(),
            iconKey = iconKey,
            isDefault = false,
            createdAt = now,
            updatedAt = now,
        )
        dao.insertCategory(category)
        return category
    }

    suspend fun updateCategory(category: CategoryEntity, newName: String, newIconKey: String) {
        val updated = category.copy(
            name = newName.trim(),
            iconKey = newIconKey,
            updatedAt = System.currentTimeMillis(),
        )
        dao.updateCategory(updated)
    }

    suspend fun deleteCategoryWithUndo(categoryId: String): DeletedCategorySnapshot? {
        val snapshot = dao.deleteCategoryWithSnapshot(categoryId) ?: return null
        snapshot.reminders.forEach { reminder ->
            reminderController.cancelReminder(reminder.id)
        }
        return snapshot
    }

    suspend fun restoreDeletedCategory(snapshot: DeletedCategorySnapshot) {
        dao.restoreCategorySnapshot(snapshot)
        val now = System.currentTimeMillis()
        val titlesByMemoryId = snapshot.memories.associate { it.id to it.title }
        snapshot.reminders
            .filter { it.isActive && it.scheduledAt > now }
            .forEach { reminder ->
                reminderController.scheduleReminder(
                    reminder = reminder,
                    title = titlesByMemoryId[reminder.memoryId] ?: "Echo reminder",
                )
            }
    }

    suspend fun createMemory(
        type: MemoryType,
        title: String,
        content: String,
        categoryId: String = EchoSeedData.CAT_IDEAS_THOUGHTS,
        importance: Float = 0.5f,
        audioPath: String? = null,
        audioDurationMs: Long = 0L,
        imageUri: String? = null,
        dueAt: Long? = null,
        reminderAtMs: Long? = null,
    ): MemoryEntity {
        val now = System.currentTimeMillis()
        val id = "mem_${UUID.randomUUID()}"
        val clampedImportance = importance.coerceIn(0f, 1f)
        val pos = SphericalPlacement.computePosition(id, clampedImportance)
        val cleanedTitle = title.trim().ifBlank {
            content.trim().lineSequence().firstOrNull()?.take(60) ?: "Untitled memory"
        }
        val memory = MemoryEntity(
            id = id,
            type = type,
            title = cleanedTitle,
            content = content.trim(),
            audioPath = audioPath,
            audioDurationMs = audioDurationMs,
            imageUri = imageUri,
            categoryId = categoryId,
            importance = clampedImportance,
            posX = pos.x,
            posY = pos.y,
            posZ = pos.z,
            createdAt = now,
            dueAt = dueAt,
            completedAt = null,
        )
        dao.insertMemory(memory)
        dao.touchCategoryUpdatedAt(categoryId, now)

        if (reminderAtMs != null && reminderAtMs > now) {
            scheduleOrReplaceReminder(memory.id, memory.title, reminderAtMs)
        }
        return memory
    }

    suspend fun updateMemory(
        memory: MemoryEntity,
        title: String = memory.title,
        content: String = memory.content,
        type: MemoryType = memory.type,
        categoryId: String = memory.categoryId,
        importance: Float = memory.importance,
        dueAt: Long? = memory.dueAt,
    ): MemoryEntity {
        val clampedImportance = importance.coerceIn(0f, 1f)
        val newPos = if (clampedImportance != memory.importance) {
            SphericalPlacement.computePosition(memory.id, clampedImportance)
        } else {
            com.echo.app.core.utils.Vec3(memory.posX, memory.posY, memory.posZ)
        }
        val updated = memory.copy(
            title = title.trim().ifBlank { memory.title },
            content = content.trim(),
            type = type,
            categoryId = categoryId,
            importance = clampedImportance,
            posX = newPos.x,
            posY = newPos.y,
            posZ = newPos.z,
            dueAt = dueAt,
        )
        dao.updateMemory(updated)
        dao.touchCategoryUpdatedAt(categoryId, System.currentTimeMillis())
        return updated
    }

    suspend fun reassignMemoryCategory(memoryId: String, newCategoryId: String) {
        dao.reassignMemoryCategory(memoryId, newCategoryId)
        dao.touchCategoryUpdatedAt(newCategoryId, System.currentTimeMillis())
    }

    suspend fun completeMemory(memoryId: String) {
        val now = System.currentTimeMillis()
        val reminders = dao.getRemindersForMemory(memoryId)
        dao.completeMemoryWithReminders(memoryId, now)
        reminders.forEach { reminderController.cancelReminder(it.id) }
    }

    /**
     * Only TASK memories can be restored from Completed; EVENT memories are permanent history.
     */
    suspend fun restoreCompletedTask(memoryId: String): Boolean {
        return dao.restoreTaskMemory(memoryId)
    }

    suspend fun deleteMemory(memoryId: String) {
        val memory = dao.getMemoryById(memoryId)
        val reminders = dao.getRemindersForMemory(memoryId)
        reminders.forEach { reminderController.cancelReminder(it.id) }
        dao.deleteMemoryById(memoryId)
        memory?.audioPath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun toggleMemoryPinned(memoryId: String, pinned: Boolean) {
        dao.setMemoryPinned(memoryId, pinned)
    }

    /**
     * Master delete: removes every memory, cancels every active reminder/alarm,
     * and deletes all local recorded voice note files while preserving categories.
     */
    suspend fun deleteAllMemories(): Int {
        val allMemories = dao.getAllMemoriesSync()
        val activeReminders = dao.getAllActiveReminders()
        activeReminders.forEach { reminderController.cancelReminder(it.id) }
        dao.deleteAllMemoriesAndReminders()
        allMemories.mapNotNull { it.audioPath }.forEach { path ->
            runCatching { File(path).delete() }
        }
        return allMemories.size
    }

    suspend fun scheduleOrReplaceReminder(memoryId: String, title: String, scheduledAtMs: Long) {
        val existing = dao.getRemindersForMemory(memoryId)
        existing.forEach { reminderController.cancelReminder(it.id) }
        dao.deleteRemindersForMemory(memoryId)

        val reminder = ReminderEntity(
            id = "rem_${UUID.randomUUID()}",
            memoryId = memoryId,
            scheduledAt = scheduledAtMs,
            isActive = true,
        )
        dao.insertReminder(reminder)
        reminderController.scheduleReminder(reminder, title)
    }

    suspend fun clearReminder(memoryId: String) {
        val existing = dao.getRemindersForMemory(memoryId)
        existing.forEach { reminderController.cancelReminder(it.id) }
        dao.deleteRemindersForMemory(memoryId)
    }
}
