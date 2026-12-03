package com.echo.app.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EchoDao {

    // ---- Categories ----

    @Query(
        """
        SELECT c.*,
               COUNT(m.id) AS memoryCount,
               MAX(COALESCE(m.createdAt, c.updatedAt)) AS lastUpdatedAt
        FROM categories c
        LEFT JOIN memories m ON m.categoryId = c.id
        GROUP BY c.id
        ORDER BY c.isDefault DESC, c.createdAt ASC
        """
    )
    fun observeCategoriesWithStats(): Flow<List<CategoryWithStats>>

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, createdAt ASC")
    suspend fun getAllCategories(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: String): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :categoryId")
    suspend fun deleteCategoryById(categoryId: String)

    // ---- Memories ----

    @Query("SELECT * FROM memories ORDER BY isPinned DESC, createdAt DESC")
    fun observeAllMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE isPinned = 1 ORDER BY createdAt DESC")
    fun observePinnedMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories ORDER BY importance DESC, createdAt DESC LIMIT :limit")
    fun observeHologramMemories(limit: Int = 200): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    fun observeMemoriesByCategory(categoryId: String): Flow<List<MemoryEntity>>

    @Query(
        """
        SELECT * FROM memories
        WHERE completedAt IS NULL
          AND type IN ('TASK', 'EVENT')
        ORDER BY CASE WHEN dueAt IS NULL THEN 1 ELSE 0 END, dueAt ASC, createdAt DESC
        """
    )
    fun observeActiveTasksAndEvents(): Flow<List<MemoryEntity>>

    @Query(
        """
        SELECT * FROM memories
        WHERE completedAt IS NOT NULL
          AND type IN ('TASK', 'EVENT')
        ORDER BY completedAt DESC
        """
    )
    fun observeCompletedMemories(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    fun observeMemoryById(id: String): Flow<MemoryEntity?>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    suspend fun getMemoryById(id: String): MemoryEntity?

    @Query("SELECT * FROM memories WHERE categoryId = :categoryId")
    suspend fun getMemoriesByCategorySync(categoryId: String): List<MemoryEntity>

    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    suspend fun getAllMemoriesSync(): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemories(memories: List<MemoryEntity>)

    @Update
    suspend fun updateMemory(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :memoryId")
    suspend fun deleteMemoryById(memoryId: String)

    @Query("UPDATE memories SET categoryId = :newCategoryId WHERE id = :memoryId")
    suspend fun reassignMemoryCategory(memoryId: String, newCategoryId: String)

    @Query("UPDATE memories SET completedAt = :completedAt WHERE id = :memoryId")
    suspend fun setMemoryCompleted(memoryId: String, completedAt: Long?)

    @Query("UPDATE memories SET isPinned = :isPinned WHERE id = :memoryId")
    suspend fun setMemoryPinned(memoryId: String, isPinned: Boolean)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()

    @Query("DELETE FROM memories")
    suspend fun deleteAllMemories()

    @Query("UPDATE categories SET updatedAt = :updatedAt WHERE id = :categoryId")
    suspend fun touchCategoryUpdatedAt(categoryId: String, updatedAt: Long)

    // ---- Reminders ----

    @Query("SELECT * FROM reminders WHERE memoryId = :memoryId ORDER BY scheduledAt ASC LIMIT 1")
    fun observeReminderForMemory(memoryId: String): Flow<ReminderEntity?>

    @Query("SELECT memoryId FROM reminders WHERE isActive = 1")
    fun observeActiveReminderMemoryIds(): Flow<List<String>>

    @Query("SELECT * FROM reminders WHERE memoryId = :memoryId")
    suspend fun getRemindersForMemory(memoryId: String): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE memoryId IN (:memoryIds)")
    suspend fun getRemindersForMemories(memoryIds: List<String>): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE isActive = 1")
    suspend fun getAllActiveReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(reminders: List<ReminderEntity>)

    @Query("UPDATE reminders SET isActive = 0 WHERE memoryId = :memoryId")
    suspend fun deactivateRemindersForMemory(memoryId: String)

    @Query("UPDATE reminders SET isActive = 0 WHERE id = :reminderId")
    suspend fun deactivateReminder(reminderId: String)

    @Query("DELETE FROM reminders WHERE memoryId = :memoryId")
    suspend fun deleteRemindersForMemory(memoryId: String)

    // ---- Transactional operations ----

    @Transaction
    suspend fun completeMemoryWithReminders(memoryId: String, completedAt: Long) {
        setMemoryCompleted(memoryId, completedAt)
        deactivateRemindersForMemory(memoryId)
    }

    @Transaction
    suspend fun restoreTaskMemory(memoryId: String): Boolean {
        val memory = getMemoryById(memoryId) ?: return false
        if (memory.type != MemoryType.TASK) return false
        setMemoryCompleted(memoryId, null)
        return true
    }

    @Transaction
    suspend fun deleteCategoryWithSnapshot(categoryId: String): DeletedCategorySnapshot? {
        val category = getCategoryById(categoryId) ?: return null
        val memories = getMemoriesByCategorySync(categoryId)
        val reminders = if (memories.isNotEmpty()) {
            getRemindersForMemories(memories.map { it.id })
        } else {
            emptyList()
        }
        deleteCategoryById(categoryId)
        return DeletedCategorySnapshot(
            category = category,
            memories = memories,
            reminders = reminders,
        )
    }

    @Transaction
    suspend fun restoreCategorySnapshot(snapshot: DeletedCategorySnapshot) {
        insertCategory(snapshot.category)
        if (snapshot.memories.isNotEmpty()) {
            insertMemories(snapshot.memories)
        }
        if (snapshot.reminders.isNotEmpty()) {
            insertReminders(snapshot.reminders)
        }
    }

    @Transaction
    suspend fun deleteAllMemoriesAndReminders() {
        deleteAllReminders()
        deleteAllMemories()
    }
}
