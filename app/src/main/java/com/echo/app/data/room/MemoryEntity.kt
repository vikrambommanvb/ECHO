package com.echo.app.data.room

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "memories",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["completedAt"]),
        Index(value = ["dueAt"]),
    ],
)
data class MemoryEntity(
    @PrimaryKey val id: String,
    val type: MemoryType,
    val title: String,
    val content: String,
    val audioPath: String? = null,
    val audioDurationMs: Long = 0L,
    val imageUri: String? = null,
    val categoryId: String,
    val importance: Float,
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val createdAt: Long,
    val dueAt: Long? = null,
    val completedAt: Long? = null,
    val isPinned: Boolean = false,
)
