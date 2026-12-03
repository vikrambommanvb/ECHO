package com.echo.app.features.categories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.room.CategoryEntity
import com.echo.app.data.room.CategoryWithStats
import com.echo.app.data.room.DeletedCategorySnapshot
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.ui.components.CategoryCard
import com.echo.app.ui.components.EmptyStatePanel
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassIconButton
import com.echo.app.ui.components.GlassModalDragHandle
import com.echo.app.ui.components.GlassShimmerBox
import com.echo.app.ui.components.PillButton
import com.echo.app.ui.components.StaggeredEntrance

@Composable
fun CategoriesScreen(
    state: CategoriesUiState,
    bottomInsetPadding: Dp,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (MemoryType?) -> Unit,
    onOpenCategory: (String?) -> Unit,
    onCreateCategory: (String, String) -> Unit,
    onEditCategory: (CategoryEntity, String, String) -> Unit,
    onDeleteCategory: (String, (DeletedCategorySnapshot) -> Unit) -> Unit,
    onReassignMemory: (String, String) -> Unit,
    onOpenMemory: (String) -> Unit,
    onShowUndoSnackbar: (DeletedCategorySnapshot) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingTarget by remember { mutableStateOf<CategoryWithStats?>(null) }
    var reassignTarget by remember { mutableStateOf<MemoryEntity?>(null) }

    val selectedCategoryStats = state.categories.firstOrNull {
        it.category.id == state.selectedCategoryId
    }
    val isFilteringAll = state.searchQuery.isNotBlank() || state.typeFilter != null

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedCategoryStats?.category?.id,
            transitionSpec = {
                fadeIn(tween(240)) togetherWith fadeOut(tween(180))
            },
            label = "categoryDetailTransition",
        ) { selectedCatId ->
            val activeStats = state.categories.firstOrNull { it.category.id == selectedCatId }
            if (activeStats != null) {
                CategoryMemoryListView(
                    categoryStats = activeStats,
                    memories = state.selectedCategoryMemories,
                    bottomInsetPadding = bottomInsetPadding,
                    onBack = { onOpenCategory(null) },
                    onOpenMemory = onOpenMemory,
                    onRequestReassign = { reassignTarget = it },
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter),
                )
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = EchoSpacing.Lg),
                ) {
                    Spacer(modifier = Modifier.height(EchoSpacing.Md))
                    Text(
                        text = "ORGANIZATION",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.displayMedium,
                        color = EchoColors.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(EchoSpacing.Sm))

                    // Global search bar across all memories
                    GlassCard(shape = EchoShapes.Pill) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = EchoIcons.Search,
                                contentDescription = "Search memories",
                                tint = EchoColors.TextSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search all memories...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = EchoColors.TextTertiary,
                                    )
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = EchoColors.TextPrimary),
                                    cursorBrush = SolidColor(EchoColors.TextPrimary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (state.searchQuery.isNotEmpty()) {
                                GlassIconButton(
                                    icon = EchoIcons.Close,
                                    contentDescription = "Clear search",
                                    onClick = { onSearchChange("") },
                                    size = 30.dp,
                                    showBorder = false,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(EchoSpacing.Xs))

                    // Type filter pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                    ) {
                        val filters: List<Pair<String, MemoryType?>> = listOf(
                            "All" to null,
                            "Tasks" to MemoryType.TASK,
                            "Events" to MemoryType.EVENT,
                            "Notes" to MemoryType.TEXT,
                            "Voice" to MemoryType.VOICE,
                        )
                        filters.forEach { (label, typeVal) ->
                            val active = state.typeFilter == typeVal
                            Box(
                                modifier = Modifier
                                    .clip(EchoShapes.Pill)
                                    .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                    .border(1.dp, EchoColors.Border, EchoShapes.Pill)
                                    .clickable(role = Role.Button) { onTypeFilterChange(typeVal) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) EchoColors.PillLightText else EchoColors.TextSecondary,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(EchoSpacing.Md))

                    if (state.isLoading) {
                        GlassShimmerBox(height = 140.dp)
                    } else if (isFilteringAll) {
                        if (state.filteredAllMemories.isEmpty()) {
                            EmptyStatePanel(
                                icon = EchoIcons.Search,
                                title = "No matching memories",
                                subtitle = "Try another keyword or switch filters.",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp),
                                verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(state.filteredAllMemories, key = { it.id }) { mem ->
                                    val catName = state.categories.firstOrNull {
                                        it.category.id == mem.categoryId
                                    }?.category?.name ?: "Memory"
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onOpenMemory(mem.id) },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(EchoSpacing.Md),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = mem.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = EchoColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "$catName · ${mem.type.name} · ${DateTimeUtils.formatRelativeTime(mem.createdAt)}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = EchoColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (mem.isPinned) {
                                                Icon(
                                                    imageVector = EchoIcons.Pin,
                                                    contentDescription = "Pinned",
                                                    tint = EchoColors.TextPrimary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(bottom = bottomInsetPadding + 24.dp),
                            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                            horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(state.categories, key = { _, item -> item.category.id }) { index, item ->
                                StaggeredEntrance(index = index) {
                                    CategoryCard(
                                        item = item,
                                        onClick = { onOpenCategory(item.category.id) },
                                        onEdit = { editingCategory = item.category },
                                        onDelete = { deletingTarget = item },
                                    )
                                }
                            }
                            item(key = "add_category_card") {
                                AddCategoryCard(onClick = { showCreateDialog = true })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CategoryEditorDialog(
            title = "New category",
            initialName = "",
            initialIconKey = "folder",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, icon ->
                onCreateCategory(name, icon)
                showCreateDialog = false
            },
        )
    }

    editingCategory?.let { cat ->
        CategoryEditorDialog(
            title = "Edit category",
            initialName = cat.name,
            initialIconKey = cat.iconKey,
            confirmLabel = "Save",
            onDismiss = { editingCategory = null },
            onConfirm = { name, icon ->
                onEditCategory(cat, name, icon)
                editingCategory = null
            },
        )
    }

    deletingTarget?.let { target ->
        HighFrictionDeleteCategoryDialog(
            target = target,
            onDismiss = { deletingTarget = null },
            onConfirmDelete = {
                val id = target.category.id
                deletingTarget = null
                onDeleteCategory(id) { snapshot ->
                    onShowUndoSnackbar(snapshot)
                }
            },
        )
    }

    reassignTarget?.let { memory ->
        ReassignCategorySheet(
            memory = memory,
            categories = state.categories.map { it.category },
            onSelect = { newCatId ->
                onReassignMemory(memory.id, newCatId)
                reassignTarget = null
            },
            onDismiss = { reassignTarget = null },
        )
    }
}

@Composable
private fun AddCategoryCard(onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
        useLiveBlur = false,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(EchoSpacing.Md),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(EchoShapes.Pill)
                    .background(EchoColors.SurfaceGlassStrong)
                    .border(1.dp, EchoColors.Border, EchoShapes.Pill),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = EchoIcons.Plus,
                    contentDescription = "Create category",
                    tint = EchoColors.TextPrimary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(EchoSpacing.Sm))
            Text(
                text = "New category",
                style = MaterialTheme.typography.titleMedium,
                color = EchoColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun CategoryMemoryListView(
    categoryStats: CategoryWithStats,
    memories: List<MemoryEntity>,
    bottomInsetPadding: Dp,
    onBack: () -> Unit,
    onOpenMemory: (String) -> Unit,
    onRequestReassign: (MemoryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = EchoSpacing.Lg,
            end = EchoSpacing.Lg,
            top = EchoSpacing.Md,
            bottom = bottomInsetPadding + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
    ) {
        item(key = "cat_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
            ) {
                GlassIconButton(
                    icon = EchoIcons.ChevronLeft,
                    contentDescription = "Back to categories",
                    onClick = onBack,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${categoryStats.memoryCount} MEMORIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                    Text(
                        text = categoryStats.category.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = EchoColors.TextPrimary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(EchoSpacing.Sm))
        }

        if (memories.isEmpty()) {
            item(key = "cat_empty") {
                EmptyStatePanel(
                    icon = EchoIcons.forCategoryKey(categoryStats.category.iconKey),
                    title = "No memories here yet",
                    subtitle = "Memories captured or reassigned to ${categoryStats.category.name} will appear here.",
                )
            }
        } else {
            items(memories, key = { it.id }) { mem ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    useLiveBlur = false,
                    onClick = { onOpenMemory(mem.id) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mem.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = EchoColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${mem.type.name} · ${DateTimeUtils.formatRelativeTime(mem.createdAt)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EchoColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(EchoSpacing.Xs))
                        Box(
                            modifier = Modifier
                                .clip(EchoShapes.Chip)
                                .background(EchoColors.SurfaceGlassStrong)
                                .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                .clickable(role = Role.Button) { onRequestReassign(mem) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Move",
                                style = MaterialTheme.typography.labelMedium,
                                color = EchoColors.TextPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryEditorDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EchoColors.SurfaceElevated,
        titleContentColor = EchoColors.TextPrimary,
        textContentColor = EchoColors.TextSecondary,
        shape = EchoShapes.Card,
        title = {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md)) {
                GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                    ) {
                        if (name.isEmpty()) {
                            Text(
                                text = "Category name",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextTertiary,
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it.take(32) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = EchoColors.TextPrimary),
                            cursorBrush = SolidColor(EchoColors.TextPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Text(
                    text = "ICON",
                    style = MaterialTheme.typography.labelSmall,
                    color = EchoColors.TextTertiary,
                )

                Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                    EchoIcons.CategoryIconOptions.chunked(4).forEach { rowIcons ->
                        Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                            rowIcons.forEach { (key, vector) ->
                                val active = key == iconKey
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(EchoShapes.Chip)
                                        .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                        .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                        .clickable(role = Role.Button) { iconKey = key },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = vector,
                                        contentDescription = key,
                                        tint = if (active) EchoColors.PillLightText else EchoColors.TextPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            PillButton(
                label = confirmLabel,
                onClick = { onConfirm(name.trim(), iconKey) },
                enabled = name.isNotBlank(),
                prominent = true,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = EchoColors.TextSecondary)
            }
        },
    )
}

@Composable
private fun HighFrictionDeleteCategoryDialog(
    target: CategoryWithStats,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    var typedName by remember { mutableStateOf("") }
    val count = target.memoryCount
    val matchesName = typedName.trim() == target.category.name

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EchoColors.SurfaceElevated,
        titleContentColor = EchoColors.TextPrimary,
        textContentColor = EchoColors.TextSecondary,
        shape = EchoShapes.Card,
        title = {
            Text(
                text = "Delete \"${target.category.name}\"?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md)) {
                Text(
                    text = "Deleting this category ALSO DELETES all $count ${if (count == 1) "memory" else "memories"} inside it and cancels their reminders.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EchoColors.TextPrimary,
                )
                Text(
                    text = "Type \"${target.category.name}\" to confirm:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextSecondary,
                )
                GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                    ) {
                        if (typedName.isEmpty()) {
                            Text(
                                text = target.category.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextTertiary,
                            )
                        }
                        BasicTextField(
                            value = typedName,
                            onValueChange = { typedName = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = EchoColors.TextPrimary),
                            cursorBrush = SolidColor(EchoColors.TextPrimary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            PillButton(
                label = "Delete all ($count)",
                onClick = onConfirmDelete,
                enabled = matchesName,
                prominent = true,
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = EchoColors.TextSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReassignCategorySheet(
    memory: MemoryEntity,
    categories: List<CategoryEntity>,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EchoColors.Surface,
        contentColor = EchoColors.TextPrimary,
        shape = EchoShapes.Sheet,
        dragHandle = { GlassModalDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
        ) {
            Text(
                text = "MOVE MEMORY TO CATEGORY",
                style = MaterialTheme.typography.labelSmall,
                color = EchoColors.TextSecondary,
            )
            Text(
                text = memory.title,
                style = MaterialTheme.typography.titleMedium,
                color = EchoColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
            categories.forEach { cat ->
                val isCurrent = cat.id == memory.categoryId
                GlassCard(
                    useLiveBlur = false,
                    shape = EchoShapes.Input,
                    fillColor = if (isCurrent) EchoColors.SurfaceGlassStrong else EchoColors.SurfaceGlass,
                    onClick = { onSelect(cat.id) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = EchoIcons.forCategoryKey(cat.iconKey),
                                contentDescription = null,
                                tint = EchoColors.TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = cat.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextPrimary,
                            )
                        }
                        if (isCurrent) {
                            Icon(
                                imageVector = EchoIcons.Check,
                                contentDescription = "Current category",
                                tint = EchoColors.TextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }
}
