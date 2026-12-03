package com.echo.app.data.room

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconKey: String,
    val isDefault: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
