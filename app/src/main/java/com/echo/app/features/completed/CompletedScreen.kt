package com.echo.app.features.completed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.room.MemoryEntity
import com.echo.app.data.room.MemoryType
import com.echo.app.ui.components.EmptyStatePanel
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassShimmerBox
import com.echo.app.ui.components.StaggeredEntrance

@Composable
fun CompletedScreen(
    state: CompletedUiState,
    bottomInsetPadding: Dp,
    onToggleSection: (String) -> Unit,
    onRestoreTask: (String) -> Unit,
    onOpenMemory: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = EchoSpacing.Lg,
                end = EchoSpacing.Lg,
                top = EchoSpacing.Md,
                bottom = bottomInsetPadding + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            item(key = "completed_header") {
                Column {
                    Text(
                        text = "ARCHIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )
                    Spacer(modifier = Modifier.height(EchoSpacing.Xxs))
                    Text(
                        text = "Completed",
                        style = MaterialTheme.typography.displayMedium,
                        color = EchoColors.TextPrimary,
                    )
                }
            }

            if (state.isLoading) {
                item(key = "completed_shimmer") {
                    GlassShimmerBox(height = 120.dp)
                }
            } else if (state.groups.isEmpty()) {
                item(key = "completed_empty") {
                    EmptyStatePanel(
                        icon = EchoIcons.Completed,
                        title = "Nothing completed yet",
                        subtitle = "Finished tasks can be restored here; past events remain as quiet history.",
                    )
                }
            } else {
                itemsIndexed(state.groups, key = { _, group -> group.categoryId }) { index, group ->
                    StaggeredEntrance(index = index) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            useLiveBlur = false,
                        ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) {
                                        onToggleSection(group.categoryId)
                                    }
                                    .padding(EchoSpacing.Md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = EchoIcons.forCategoryKey(group.iconKey),
                                        contentDescription = null,
                                        tint = EchoColors.TextPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = group.categoryName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EchoColors.TextPrimary,
                                    )
                                    Text(
                                        text = "${group.items.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EchoColors.TextTertiary,
                                    )
                                }

                                Icon(
                                    imageVector = EchoIcons.ChevronDown,
                                    contentDescription = if (group.isExpanded) "Collapse" else "Expand",
                                    tint = EchoColors.TextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            rotationZ = if (group.isExpanded) 0f else -90f
                                        },
                                )
                            }

                            AnimatedVisibility(visible = group.isExpanded) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    group.items.forEachIndexed { idx, item ->
                                        HorizontalDivider(
                                            color = EchoColors.BorderSubtle,
                                            thickness = 1.dp,
                                            modifier = Modifier.padding(horizontal = EchoSpacing.Md),
                                        )
                                        CompletedItemRow(
                                            item = item,
                                            onRestore = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRestoreTask(item.id)
                                            },
                                            onOpen = { onOpenMemory(item.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedItemRow(
    item: MemoryEntity,
    onRestore: () -> Unit,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = EchoSpacing.Md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = EchoIcons.Check,
            contentDescription = null,
            tint = EchoColors.TextTertiary,
            modifier = Modifier.size(16.dp),
        )

        Spacer(modifier = Modifier.width(EchoSpacing.Sm))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = EchoColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val completedWhen = item.completedAt?.let { DateTimeUtils.formatRelativeTime(it) }.orEmpty()
            val kindLabel = if (item.type == MemoryType.EVENT) "Event · History" else "Task"
            Text(
                text = "$kindLabel · $completedWhen",
                style = MaterialTheme.typography.bodyMedium,
                color = EchoColors.TextTertiary,
            )
        }

        // Completed TASKS have one-tap Restore; completed EVENTS are permanent history.
        if (item.type == MemoryType.TASK) {
            Spacer(modifier = Modifier.width(EchoSpacing.Xs))
            Row(
                modifier = Modifier
                    .clip(EchoShapes.Pill)
                    .background(EchoColors.SurfaceGlassStrong)
                    .border(1.dp, EchoColors.Border, EchoShapes.Pill)
                    .clickable(role = Role.Button, onClick = onRestore)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = EchoIcons.Restore,
                    contentDescription = "Restore task",
                    tint = EchoColors.TextPrimary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Restore",
                    style = MaterialTheme.typography.labelMedium,
                    color = EchoColors.TextPrimary,
                )
            }
        }
    }
}
