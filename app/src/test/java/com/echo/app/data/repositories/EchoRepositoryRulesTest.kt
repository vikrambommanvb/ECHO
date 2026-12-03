package com.echo.app.data.repositories

import com.echo.app.data.ai.MemoryContextSelector
import com.echo.app.data.reminders.ReminderAlarmController
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.CategoryWithStats
import com.echo.app.data.room.EchoDao
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.data.room.ReminderEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EchoRepositoryRulesTest {

    private class FakeReminderController : ReminderAlarmController {
        val scheduled = linkedMapOf<String, ReminderEntity>()
        val cancelled = mutableListOf<String>()

        override fun scheduleReminder(reminder: ReminderEntity, title: String) {
            scheduled[reminder.id] = reminder
        }

        override fun cancelReminder(reminderId: String) {
            scheduled.remove(reminderId)
            cancelled.add(reminderId)
        }
    }

    private class InMemoryEchoDao : EchoDao {
        val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())
        val memories = MutableStateFlow<List<MemoryEntity>>(emptyList())
        val reminders = MutableStateFlow<List<ReminderEntity>>(emptyList())

        override fun observeCategoriesWithStats(): Flow<List<CategoryWithStats>> =
            categories.map { cats ->
                cats.map { c ->
                    val mems = memories.value.filter { it.categoryId == c.id }
                    CategoryWithStats(c, mems.size, mems.maxOfOrNull { it.createdAt } ?: c.updatedAt)
                }
            }

        override fun observeCategories(): Flow<List<CategoryEntity>> = categories
        override suspend fun getAllCategories(): List<CategoryEntity> = categories.value
        override suspend fun getCategoryById(id: String): CategoryEntity? =
            categories.value.firstOrNull { it.id == id }

        override suspend fun insertCategory(category: CategoryEntity) {
            categories.value = categories.value.filterNot { it.id == category.id } + category
        }

        override suspend fun insertCategories(categories: List<CategoryEntity>) {
            categories.forEach { insertCategory(it) }
        }

        override suspend fun updateCategory(category: CategoryEntity) = insertCategory(category)

        override suspend fun deleteCategoryById(categoryId: String) {
            val memIds = memories.value.filter { it.categoryId == categoryId }.map { it.id }.toSet()
            categories.value = categories.value.filterNot { it.id == categoryId }
            memories.value = memories.value.filterNot { it.categoryId == categoryId }
            reminders.value = reminders.value.filterNot { it.memoryId in memIds }
        }

        override fun observeAllMemories(): Flow<List<MemoryEntity>> = memories
        override fun observePinnedMemories(): Flow<List<MemoryEntity>> =
            memories.map { list -> list.filter { it.isPinned } }
        override fun observeHologramMemories(limit: Int): Flow<List<MemoryEntity>> =
            memories.map { it.take(limit) }

        override fun observeMemoriesByCategory(categoryId: String): Flow<List<MemoryEntity>> =
            memories.map { list -> list.filter { it.categoryId == categoryId } }

        override fun observeActiveTasksAndEvents(): Flow<List<MemoryEntity>> =
            memories.map { list -> list.filter { it.completedAt == null && (it.type == MemoryType.TASK || it.type == MemoryType.EVENT) } }

        override fun observeCompletedMemories(): Flow<List<MemoryEntity>> =
            memories.map { list -> list.filter { it.completedAt != null } }

        override fun observeMemoryById(id: String): Flow<MemoryEntity?> =
            memories.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getMemoryById(id: String): MemoryEntity? =
            memories.value.firstOrNull { it.id == id }

        override suspend fun getMemoriesByCategorySync(categoryId: String): List<MemoryEntity> =
            memories.value.filter { it.categoryId == categoryId }

        override suspend fun getAllMemoriesSync(): List<MemoryEntity> = memories.value

        override suspend fun insertMemory(memory: MemoryEntity) {
            memories.value = memories.value.filterNot { it.id == memory.id } + memory
        }

        override suspend fun insertMemories(memories: List<MemoryEntity>) {
            memories.forEach { insertMemory(it) }
        }

        override suspend fun updateMemory(memory: MemoryEntity) = insertMemory(memory)

        override suspend fun deleteMemoryById(memoryId: String) {
            memories.value = memories.value.filterNot { it.id == memoryId }
            reminders.value = reminders.value.filterNot { it.memoryId == memoryId }
        }

        override suspend fun reassignMemoryCategory(memoryId: String, newCategoryId: String) {
            memories.value = memories.value.map {
                if (it.id == memoryId) it.copy(categoryId = newCategoryId) else it
            }
        }

        override suspend fun setMemoryCompleted(memoryId: String, completedAt: Long?) {
            memories.value = memories.value.map {
                if (it.id == memoryId) it.copy(completedAt = completedAt) else it
            }
        }

        override suspend fun setMemoryPinned(memoryId: String, isPinned: Boolean) {
            memories.value = memories.value.map {
                if (it.id == memoryId) it.copy(isPinned = isPinned) else it
            }
        }

        override suspend fun deleteAllReminders() {
            reminders.value = emptyList()
        }

        override suspend fun deleteAllMemories() {
            memories.value = emptyList()
        }

        override suspend fun touchCategoryUpdatedAt(categoryId: String, updatedAt: Long) {
            categories.value = categories.value.map {
                if (it.id == categoryId) it.copy(updatedAt = updatedAt) else it
            }
        }

        override fun observeReminderForMemory(memoryId: String): Flow<ReminderEntity?> =
            reminders.map { list -> list.firstOrNull { it.memoryId == memoryId } }

        override fun observeActiveReminderMemoryIds(): Flow<List<String>> =
            reminders.map { list -> list.filter { it.isActive }.map { it.memoryId } }

        override suspend fun getRemindersForMemory(memoryId: String): List<ReminderEntity> =
            reminders.value.filter { it.memoryId == memoryId }

        override suspend fun getRemindersForMemories(memoryIds: List<String>): List<ReminderEntity> =
            reminders.value.filter { it.memoryId in memoryIds }

        override suspend fun getAllActiveReminders(): List<ReminderEntity> =
            reminders.value.filter { it.isActive }

        override suspend fun insertReminder(reminder: ReminderEntity) {
            reminders.value = reminders.value.filterNot { it.id == reminder.id } + reminder
        }

        override suspend fun insertReminders(reminders: List<ReminderEntity>) {
            reminders.forEach { insertReminder(it) }
        }

        override suspend fun deactivateRemindersForMemory(memoryId: String) {
            reminders.value = reminders.value.map {
                if (it.memoryId == memoryId) it.copy(isActive = false) else it
            }
        }

        override suspend fun deactivateReminder(reminderId: String) {
            reminders.value = reminders.value.map {
                if (it.id == reminderId) it.copy(isActive = false) else it
            }
        }

        override suspend fun deleteRemindersForMemory(memoryId: String) {
            reminders.value = reminders.value.filterNot { it.memoryId == memoryId }
        }
    }

    @Test
    fun deleteCategoryAndUndoRestoresCategoryMemoriesAndReminders() = runTest {
        val dao = InMemoryEchoDao()
        val alarmController = FakeReminderController()
        val repo = EchoRepository(dao, alarmController)

        val category = repo.createCategory("Travel", "compass")
        val futureMs = System.currentTimeMillis() + 3_600_000L
        val mem = repo.createMemory(
            type = MemoryType.TASK,
            title = "Pack passport",
            content = "Put passport in carry-on",
            categoryId = category.id,
            reminderAtMs = futureMs,
        )

        assertEquals(1, dao.getMemoriesByCategorySync(category.id).size)
        assertEquals(1, alarmController.scheduled.size)

        val snapshot = repo.deleteCategoryWithUndo(category.id)
        assertNotNull(snapshot)
        assertNull(dao.getCategoryById(category.id))
        assertTrue(dao.getMemoriesByCategorySync(category.id).isEmpty())
        assertTrue(alarmController.scheduled.isEmpty())
        assertEquals(1, alarmController.cancelled.size)

        repo.restoreDeletedCategory(snapshot!!)
        assertNotNull(dao.getCategoryById(category.id))
        assertEquals(1, dao.getMemoriesByCategorySync(category.id).size)
        assertEquals(mem.id, dao.getMemoriesByCategorySync(category.id).first().id)
        assertEquals(1, dao.getAllActiveReminders().size)
        assertEquals(1, alarmController.scheduled.size)
    }

    @Test
    fun completingMemoryCancelsReminderAndOnlyTasksCanBeRestored() = runTest {
        val dao = InMemoryEchoDao()
        val alarmController = FakeReminderController()
        val repo = EchoRepository(dao, alarmController)

        val cat = repo.createCategory("Agenda", "calendar")
        val futureMs = System.currentTimeMillis() + 3_600_000L
        val task = repo.createMemory(
            type = MemoryType.TASK,
            title = "Submit form",
            content = "Tax PDF",
            categoryId = cat.id,
            reminderAtMs = futureMs,
        )
        val event = repo.createMemory(
            type = MemoryType.EVENT,
            title = "Dentist",
            content = "3pm checkup",
            categoryId = cat.id,
            reminderAtMs = futureMs,
        )

        repo.completeMemory(task.id)
        repo.completeMemory(event.id)

        assertNotNull(dao.getMemoryById(task.id)?.completedAt)
        assertNotNull(dao.getMemoryById(event.id)?.completedAt)
        assertTrue(dao.getAllActiveReminders().isEmpty())
        assertTrue(alarmController.scheduled.isEmpty())

        // Task restores cleanly; Event is permanent history and cannot be restored
        assertTrue(repo.restoreCompletedTask(task.id))
        assertNull(dao.getMemoryById(task.id)?.completedAt)

        assertFalse(repo.restoreCompletedTask(event.id))
        assertNotNull(dao.getMemoryById(event.id)?.completedAt)
    }

    @Test
    fun contextSelectorCapsAtTwentyAndPrioritizesMatches() {
        val cat = CategoryEntity("c1", "Work & study", "briefcase", true, 1L, 1L)
        val now = 1_700_000_000_000L
        val memories = (1..30).map { i ->
            MemoryEntity(
                id = "m_$i",
                type = MemoryType.TEXT,
                title = if (i == 27) "Passport renewal details" else "Note $i",
                content = if (i == 27) "Bring utility bill for passport renewal" else "Generic filler note $i",
                categoryId = cat.id,
                importance = 0.5f,
                posX = 0f,
                posY = 0f,
                posZ = 0f,
                createdAt = now - i * 1_000L,
            )
        }

        val selected = MemoryContextSelector.selectRelevant(
            query = "Where are my passport details?",
            memories = memories,
            categoriesById = mapOf(cat.id to cat),
            maxCount = 20,
            nowMs = now,
        )

        assertEquals(20, selected.size)
        assertEquals("m_27", selected.first().id)
    }

    @Test
    fun masterDeleteAllMemoriesCancelsAlarmsAndClearsStorage() = runTest {
        val dao = InMemoryEchoDao()
        val alarmController = FakeReminderController()
        val repo = EchoRepository(dao, alarmController)

        val cat = repo.createCategory("Personal", "heart")
        val futureMs = System.currentTimeMillis() + 3_600_000L
        val m1 = repo.createMemory(MemoryType.TASK, "Task 1", "Body 1", cat.id, reminderAtMs = futureMs)
        val m2 = repo.createMemory(MemoryType.TEXT, "Note 2", "Body 2", cat.id)
        repo.toggleMemoryPinned(m2.id, true)
        assertTrue(dao.getMemoryById(m2.id)?.isPinned == true)
        assertEquals(1, alarmController.scheduled.size)

        val deletedCount = repo.deleteAllMemories()
        assertEquals(2, deletedCount)
        assertTrue(dao.getAllMemoriesSync().isEmpty())
        assertTrue(dao.getAllActiveReminders().isEmpty())
        assertTrue(alarmController.scheduled.isEmpty())
        // Category itself remains intact
        assertNotNull(dao.getCategoryById(cat.id))
        assertNull(dao.getMemoryById(m1.id))
    }
}
