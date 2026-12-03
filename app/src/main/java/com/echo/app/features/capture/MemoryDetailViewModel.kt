package com.echo.app.features.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.echo.app.data.repositories.EchoRepository
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.data.room.ReminderEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MemoryDetailUiState(
    val isLoading: Boolean = true,
    val memory: MemoryEntity? = null,
    val categories: List<CategoryEntity> = emptyList(),
    val reminder: ReminderEntity? = null,
)

class MemoryDetailViewModel(
    private val memoryId: String,
    private val repository: EchoRepository,
) : ViewModel() {

    val uiState: StateFlow<MemoryDetailUiState> = combine(
        repository.observeMemoryById(memoryId),
        repository.observeCategories(),
        repository.observeReminderForMemory(memoryId),
    ) { memory, categories, reminder ->
        MemoryDetailUiState(
            isLoading = false,
            memory = memory,
            categories = categories,
            reminder = reminder,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MemoryDetailUiState(),
    )

    fun saveEdits(
        title: String,
        content: String,
        type: MemoryType,
        categoryId: String,
        importance: Float,
    ) {
        val mem = uiState.value.memory ?: return
        viewModelScope.launch {
            repository.updateMemory(
                memory = mem,
                title = title,
                content = content,
                type = type,
                categoryId = categoryId,
                importance = importance,
            )
        }
    }

    fun reassignCategory(categoryId: String) {
        viewModelScope.launch {
            repository.reassignMemoryCategory(memoryId, categoryId)
        }
    }

    fun setReminder(scheduledAtMs: Long) {
        val mem = uiState.value.memory ?: return
        viewModelScope.launch {
            repository.scheduleOrReplaceReminder(mem.id, mem.title, scheduledAtMs)
        }
    }

    fun clearReminder() {
        viewModelScope.launch {
            repository.clearReminder(memoryId)
        }
    }

    fun completeMemory() {
        viewModelScope.launch {
            repository.completeMemory(memoryId)
        }
    }

    fun restoreTask() {
        viewModelScope.launch {
            repository.restoreCompletedTask(memoryId)
        }
    }

    fun togglePinned() {
        val mem = uiState.value.memory ?: return
        viewModelScope.launch {
            repository.toggleMemoryPinned(mem.id, !mem.isPinned)
        }
    }

    fun deleteMemory(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteMemory(memoryId)
            onDeleted()
        }
    }

    companion object {
        fun factory(memoryId: String, repository: EchoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MemoryDetailViewModel(memoryId, repository) as T
                }
            }
    }
}
