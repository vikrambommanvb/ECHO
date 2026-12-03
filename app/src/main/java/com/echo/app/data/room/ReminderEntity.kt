package com.echo.app.data.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = MemoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["memoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["memoryId"]),
        Index(value = ["isActive"]),
    ],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val memoryId: String,
    val scheduledAt: Long,
    val isActive: Boolean = true,
)
