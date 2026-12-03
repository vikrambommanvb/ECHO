package com.echo.app.features.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.echo.app.data.repositories.EchoRepository
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.CategoryWithStats
import com.echo.app.data.room.DeletedCategorySnapshot
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val categories: List<CategoryWithStats> = emptyList(),
    val selectedCategoryId: String? = null,
    val selectedCategoryMemories: List<MemoryEntity> = emptyList(),
    val searchQuery: String = "",
    val typeFilter: MemoryType? = null,
    val filteredAllMemories: List<MemoryEntity> = emptyList(),
    val pendingUndoSnapshot: DeletedCategorySnapshot? = null,
)

class CategoriesViewModel(
    private val repository: EchoRepository,
) : ViewModel() {

    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val pendingUndo = MutableStateFlow<DeletedCategorySnapshot?>(null)
    private val searchQuery = MutableStateFlow("")
    private val typeFilter = MutableStateFlow<MemoryType?>(null)

    val uiState: StateFlow<CategoriesUiState> = combine(
        repository.observeCategoriesWithStats(),
        repository.observeAllMemories(),
        selectedCategoryId,
        searchQuery,
        typeFilter,
        pendingUndo,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val categories = values[0] as List<CategoryWithStats>
        @Suppress("UNCHECKED_CAST")
        val allMemories = values[1] as List<MemoryEntity>
        val selectedId = values[2] as String?
        val query = values[3] as String
        val filter = values[4] as MemoryType?
        val undoSnapshot = values[5] as DeletedCategorySnapshot?

        val q = query.trim().lowercase()
        val matchingAll = if (q.isNotEmpty() || filter != null) {
            allMemories.filter { mem ->
                val matchesType = filter == null || mem.type == filter
                val matchesText = q.isEmpty() ||
                    mem.title.lowercase().contains(q) ||
                    mem.content.lowercase().contains(q)
                matchesType && matchesText
            }
        } else {
            emptyList()
        }

        val filteredByCategory = if (selectedId != null) {
            allMemories.filter { it.categoryId == selectedId }
        } else {
            emptyList()
        }

        CategoriesUiState(
            isLoading = false,
            categories = categories,
            selectedCategoryId = selectedId,
            selectedCategoryMemories = filteredByCategory,
            searchQuery = query,
            typeFilter = filter,
            filteredAllMemories = matchingAll,
            pendingUndoSnapshot = undoSnapshot,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CategoriesUiState(),
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTypeFilterChange(type: MemoryType?) {
        typeFilter.value = type
    }

    fun openCategory(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun createCategory(name: String, iconKey: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCategory(name, iconKey)
        }
    }

    fun editCategory(category: CategoryEntity, newName: String, newIconKey: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.updateCategory(category, newName, newIconKey)
        }
    }

    fun deleteCategory(categoryId: String, onDeleted: (DeletedCategorySnapshot) -> Unit) {
        viewModelScope.launch {
            val snapshot = repository.deleteCategoryWithUndo(categoryId)
            if (snapshot != null) {
                pendingUndo.value = snapshot
                if (selectedCategoryId.value == categoryId) {
                    selectedCategoryId.value = null
                }
                onDeleted(snapshot)
            }
        }
    }

    fun undoLastDelete() {
        val snapshot = pendingUndo.value ?: return
        viewModelScope.launch {
            repository.restoreDeletedCategory(snapshot)
            pendingUndo.value = null
        }
    }

    fun clearPendingUndo() {
        pendingUndo.value = null
    }

    fun reassignMemoryCategory(memoryId: String, newCategoryId: String) {
        viewModelScope.launch {
            repository.reassignMemoryCategory(memoryId, newCategoryId)
        }
    }

    fun completeMemory(memoryId: String) {
        viewModelScope.launch {
            repository.completeMemory(memoryId)
        }
    }

    companion object {
        fun factory(repository: EchoRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CategoriesViewModel(repository) as T
                }
            }
    }
}
