package com.echo.app.data.room

import androidx.room.Embedded

data class CategoryWithStats(
    @Embedded val category: CategoryEntity,
    val memoryCount: Int,
    val lastUpdatedAt: Long?,
)

data class DeletedCategorySnapshot(
    val category: CategoryEntity,
    val memories: List<MemoryEntity>,
    val reminders: List<ReminderEntity>,
)
