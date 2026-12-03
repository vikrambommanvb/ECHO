package com.echo.app.features.completed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.echo.app.data.repositories.EchoRepository
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.MemoryEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CompletedCategoryGroup(
    val categoryId: String,
    val categoryName: String,
    val iconKey: String,
    val items: List<MemoryEntity>,
    val isExpanded: Boolean,
)

data class CompletedUiState(
    val isLoading: Boolean = true,
    val groups: List<CompletedCategoryGroup> = emptyList(),
)

class CompletedViewModel(
    private val repository: EchoRepository,
) : ViewModel() {

    private val collapsedCategoryIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<CompletedUiState> = combine(
        repository.observeCompletedMemories(),
        repository.observeCategories(),
        collapsedCategoryIds,
    ) { completed, categories, collapsed ->
        val catsById = categories.associateBy { it.id }
        val grouped = completed.groupBy { it.categoryId }
            .map { (catId, items) ->
                val cat: CategoryEntity? = catsById[catId]
                CompletedCategoryGroup(
                    categoryId = catId,
                    categoryName = cat?.name ?: "Archive",
                    iconKey = cat?.iconKey ?: "folder",
                    items = items.sortedByDescending { it.completedAt ?: it.createdAt },
                    isExpanded = catId !in collapsed,
                )
            }
            .sortedBy { it.categoryName }

        CompletedUiState(
            isLoading = false,
            groups = grouped,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CompletedUiState(),
    )

    fun toggleCategoryExpanded(categoryId: String) {
        collapsedCategoryIds.update { current ->
            if (categoryId in current) current - categoryId else current + categoryId
        }
    }

    fun restoreTask(memoryId: String) {
        viewModelScope.launch {
            repository.restoreCompletedTask(memoryId)
        }
    }

    companion object {
        fun factory(repository: EchoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CompletedViewModel(repository) as T
                }
            }
    }
}
