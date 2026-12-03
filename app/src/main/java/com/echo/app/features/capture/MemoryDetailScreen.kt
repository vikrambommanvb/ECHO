package com.echo.app.features.capture

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.core.utils.DateTimeUtils
import com.echo.app.data.room.MemoryType
import com.echo.app.ui.components.EmptyStatePanel
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassIconButton
import com.echo.app.ui.components.GlassShimmerBox
import com.echo.app.ui.components.PillButton
import com.echo.app.ui.components.ReminderDateTimeDialog
import kotlin.math.roundToInt

@Composable
fun MemoryDetailScreen(
    state: MemoryDetailUiState,
    audioManager: VoiceAudioManager,
    onBack: () -> Unit,
    onSaveEdits: (String, String, MemoryType, String, Float) -> Unit,
    onSetReminder: (Long) -> Unit,
    onClearReminder: () -> Unit,
    onComplete: () -> Unit,
    onRestoreTask: () -> Unit,
    onTogglePinned: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val playbackState by audioManager.playbackState.collectAsState()
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCustomReminderPicker by remember { mutableStateOf(false) }
    var pendingReminderMs by remember { mutableStateOf<Long?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        pendingReminderMs?.let { onSetReminder(it) }
        pendingReminderMs = null
    }

    fun scheduleWithPermission(ms: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingReminderMs = ms
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onSetReminder(ms)
    }

    DisposableEffect(Unit) {
        onDispose {
            audioManager.stopPlayback()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EchoColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        val memory = state.memory
        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(EchoSpacing.Lg),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
                ) {
                    GlassShimmerBox(height = 48.dp)
                    GlassShimmerBox(height = 180.dp)
                }
            }
            memory == null -> {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .padding(EchoSpacing.Lg),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
                ) {
                    GlassIconButton(
                        icon = EchoIcons.ChevronLeft,
                        contentDescription = "Back",
                        onClick = onBack,
                    )
                    EmptyStatePanel(
                        icon = EchoIcons.Folder,
                        title = "Memory not found",
                        subtitle = "This memory may have been deleted.",
                        actionLabel = "Go back",
                        onAction = onBack,
                    )
                }
            }
            else -> {
                var isEditing by remember(memory.id) { mutableStateOf(false) }
                var titleDraft by remember(memory.id, memory.title) { mutableStateOf(memory.title) }
                var contentDraft by remember(memory.id, memory.content) { mutableStateOf(memory.content) }
                var typeDraft by remember(memory.id, memory.type) { mutableStateOf(memory.type) }
                var categoryDraft by remember(memory.id, memory.categoryId) { mutableStateOf(memory.categoryId) }
                var importanceDraft by remember(memory.id, memory.importance) {
                    mutableFloatStateOf(memory.importance)
                }

                val currentCat = state.categories.firstOrNull { it.id == categoryDraft }

                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(EchoSpacing.Lg),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconButton(
                            icon = EchoIcons.ChevronLeft,
                            contentDescription = "Back",
                            onClick = onBack,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                            GlassIconButton(
                                icon = EchoIcons.Pin,
                                contentDescription = if (memory.isPinned) "Unpin memory" else "Pin memory",
                                onClick = onTogglePinned,
                                iconTint = if (memory.isPinned) EchoColors.PillLightText else EchoColors.TextPrimary,
                                fillColor = if (memory.isPinned) EchoColors.PillLight else EchoColors.SurfaceGlass,
                                showBorder = !memory.isPinned,
                            )
                            GlassIconButton(
                                icon = EchoIcons.Copy,
                                contentDescription = "Copy memory text",
                                onClick = {
                                    val shareBody = buildString {
                                        append(memory.title)
                                        if (memory.content.isNotBlank()) {
                                            append("\n\n")
                                            append(memory.content)
                                        }
                                    }
                                    clipboard.setText(AnnotatedString(shareBody))
                                },
                            )
                            GlassIconButton(
                                icon = EchoIcons.Share,
                                contentDescription = "Share memory",
                                onClick = {
                                    val shareBody = buildString {
                                        append(memory.title)
                                        if (memory.content.isNotBlank()) {
                                            append("\n\n")
                                            append(memory.content)
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareBody)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share memory"))
                                },
                            )
                            GlassIconButton(
                                icon = if (isEditing) EchoIcons.Check else EchoIcons.Edit,
                                contentDescription = if (isEditing) "Save edits" else "Edit memory",
                                onClick = {
                                    if (isEditing) {
                                        onSaveEdits(
                                            titleDraft,
                                            contentDraft,
                                            typeDraft,
                                            categoryDraft,
                                            importanceDraft,
                                        )
                                    }
                                    isEditing = !isEditing
                                },
                            )
                            GlassIconButton(
                                icon = EchoIcons.Trash,
                                contentDescription = "Delete memory",
                                onClick = { showDeleteConfirm = true },
                            )
                        }
                    }

                    // Metadata micro-label
                    Text(
                        text = "${memory.type.name} · ${DateTimeUtils.formatRelativeTime(memory.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextSecondary,
                    )

                    // Title & Content
                    if (isEditing) {
                        GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(EchoSpacing.Md),
                            ) {
                                BasicTextField(
                                    value = titleDraft,
                                    onValueChange = { titleDraft = it },
                                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                                        color = EchoColors.TextPrimary,
                                    ),
                                    cursorBrush = SolidColor(EchoColors.TextPrimary),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        GlassCard(useLiveBlur = false, shape = EchoShapes.Input) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(EchoSpacing.Md),
                            ) {
                                BasicTextField(
                                    value = contentDraft,
                                    onValueChange = { contentDraft = it },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = EchoColors.TextPrimary,
                                    ),
                                    cursorBrush = SolidColor(EchoColors.TextPrimary),
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        Text(
                            text = memory.title,
                            style = MaterialTheme.typography.displayMedium,
                            color = EchoColors.TextPrimary,
                        )
                        if (memory.content.isNotBlank()) {
                            GlassCard(useLiveBlur = false) {
                                Text(
                                    text = memory.content,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = EchoColors.TextPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(EchoSpacing.Md),
                                )
                            }
                        }
                    }

                    // Photo preview if present
                    memory.imageUri?.let { uriStr ->
                        GlassCard(useLiveBlur = false) {
                            AsyncImage(
                                model = Uri.parse(uriStr),
                                contentDescription = "Attached memory photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp),
                            )
                        }
                    }

                    // Audio player with scrubber if VOICE memory
                    memory.audioPath?.let { path ->
                        val isThisActive = playbackState.activePath == path
                        val duration = if (isThisActive && playbackState.durationMs > 0) {
                            playbackState.durationMs
                        } else {
                            memory.audioDurationMs.coerceAtLeast(1000L)
                        }
                        val pos = if (isThisActive) playbackState.positionMs else 0L

                        GlassCard(useLiveBlur = false) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(EchoSpacing.Md),
                                verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                                ) {
                                    GlassIconButton(
                                        icon = if (isThisActive && playbackState.isPlaying) {
                                            EchoIcons.Pause
                                        } else {
                                            EchoIcons.Play
                                        },
                                        contentDescription = "Play or pause voice note",
                                        onClick = { audioManager.togglePlay(path) },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Voice note",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = EchoColors.TextPrimary,
                                        )
                                        Text(
                                            text = "${DateTimeUtils.formatDuration(pos)} / ${DateTimeUtils.formatDuration(duration)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = EchoColors.TextSecondary,
                                        )
                                    }
                                }

                                Slider(
                                    value = (pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                                    onValueChange = { fraction ->
                                        if (isThisActive) {
                                            audioManager.seekTo((fraction * duration).toLong())
                                        }
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = EchoColors.TextPrimary,
                                        activeTrackColor = EchoColors.TextPrimary,
                                        inactiveTrackColor = EchoColors.Border,
                                    ),
                                )
                            }
                        }
                    }

                    // Category chip & Importance indicator
                    GlassCard(useLiveBlur = false) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(EchoSpacing.Md),
                            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = EchoIcons.forCategoryKey(currentCat?.iconKey ?: "folder"),
                                        contentDescription = null,
                                        tint = EchoColors.TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = currentCat?.name ?: "Uncategorized",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EchoColors.TextPrimary,
                                    )
                                }
                                Text(
                                    text = "Importance ${(importanceDraft * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EchoColors.TextSecondary,
                                )
                            }

                            if (isEditing) {
                                Slider(
                                    value = importanceDraft,
                                    onValueChange = { importanceDraft = it },
                                    colors = SliderDefaults.colors(
                                        thumbColor = EchoColors.TextPrimary,
                                        activeTrackColor = EchoColors.TextPrimary,
                                        inactiveTrackColor = EchoColors.Border,
                                    ),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                                    state.categories.take(4).forEach { cat ->
                                        val selected = cat.id == categoryDraft
                                        Box(
                                            modifier = Modifier
                                                .clip(EchoShapes.Chip)
                                                .background(if (selected) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                                .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                                .clickable(role = Role.Button) { categoryDraft = cat.id }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = cat.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) EchoColors.PillLightText else EchoColors.TextSecondary,
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Monochrome importance bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(EchoShapes.Pill)
                                        .background(EchoColors.BorderSubtle),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(importanceDraft.coerceIn(0.05f, 1f))
                                            .height(4.dp)
                                            .clip(EchoShapes.Pill)
                                            .background(EchoColors.TextPrimary),
                                    )
                                }
                            }
                        }
                    }

                    // Reminder editor
                    GlassCard(useLiveBlur = false) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(EchoSpacing.Md),
                            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = EchoIcons.Bell,
                                        contentDescription = null,
                                        tint = EchoColors.TextSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = if (state.reminder != null && state.reminder.isActive) {
                                            DateTimeUtils.formatDateTimeShort(state.reminder.scheduledAt)
                                        } else {
                                            "No active reminder"
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = EchoColors.TextPrimary,
                                    )
                                }
                                if (state.reminder != null && state.reminder.isActive) {
                                    TextButton(onClick = onClearReminder) {
                                        Text("Clear", color = EchoColors.TextSecondary)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs)) {
                                listOf(
                                    "In 30m" to 30L,
                                    "In 2h" to 120L,
                                    "Tomorrow" to 24 * 60L,
                                ).forEach { (label, mins) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(EchoShapes.Chip)
                                            .background(EchoColors.SurfaceGlassStrong)
                                            .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                            .clickable(role = Role.Button) {
                                                scheduleWithPermission(System.currentTimeMillis() + mins * 60_000L)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EchoColors.TextPrimary,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(EchoShapes.Chip)
                                        .background(EchoColors.SurfaceGlassStrong)
                                        .border(1.dp, EchoColors.BorderStrong, EchoShapes.Chip)
                                        .clickable(role = Role.Button) { showCustomReminderPicker = true }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "Custom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EchoColors.TextPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Complete / Restore action for TASK / EVENT
                    if (memory.type == MemoryType.TASK || memory.type == MemoryType.EVENT) {
                        if (memory.completedAt == null) {
                            PillButton(
                                label = "Mark completed",
                                leadingIcon = EchoIcons.Check,
                                onClick = onComplete,
                                modifier = Modifier.fillMaxWidth(),
                                prominent = true,
                            )
                        } else if (memory.type == MemoryType.TASK) {
                            PillButton(
                                label = "Restore task",
                                leadingIcon = EchoIcons.Restore,
                                onClick = onRestoreTask,
                                modifier = Modifier.fillMaxWidth(),
                                prominent = false,
                            )
                        } else {
                            Text(
                                text = "Completed event · Permanent history",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EchoColors.TextTertiary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(EchoSpacing.Lg))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = EchoColors.SurfaceElevated,
            titleContentColor = EchoColors.TextPrimary,
            textContentColor = EchoColors.TextSecondary,
            shape = EchoShapes.Card,
            title = { Text("Delete memory?") },
            text = { Text("This removes the memory and cancels any active reminder on this device.") },
            confirmButton = {
                PillButton(
                    label = "Delete",
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    prominent = true,
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = EchoColors.TextSecondary)
                }
            },
        )
    }

    if (showCustomReminderPicker) {
        ReminderDateTimeDialog(
            initialMillis = state.reminder?.scheduledAt ?: (System.currentTimeMillis() + 3_600_000L),
            onDismiss = { showCustomReminderPicker = false },
            onConfirm = { chosenMs ->
                showCustomReminderPicker = false
                scheduleWithPermission(chosenMs)
            },
        )
    }
}
