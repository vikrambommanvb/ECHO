package com.echo.app.features.settings

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.echo.app.BuildConfig
import com.echo.app.core.icons.EchoIcons
import com.echo.app.core.tokens.EchoColors
import com.echo.app.core.tokens.EchoShapes
import com.echo.app.core.tokens.EchoSpacing
import com.echo.app.data.ai.GroqAiService
import com.echo.app.data.backup.LocalEncryptedBackupService
import com.echo.app.data.datastore.EchoPreferences
import com.echo.app.data.datastore.EchoUserPrefs
import com.echo.app.data.reminders.WaterReminderScheduler
import com.echo.app.ui.components.GlassCard
import com.echo.app.ui.components.GlassModalDragHandle
import com.echo.app.ui.components.PillButton
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    prefs: EchoUserPrefs,
    totalMemoriesCount: Int,
    backupService: LocalEncryptedBackupService,
    onDismiss: () -> Unit,
    onSaveDisplayName: (String) -> Unit,
    onToggleAi: (Boolean) -> Unit,
    onTestAiConnection: suspend () -> Result<String>,
    onToggleReducedGlass: (Boolean) -> Unit,
    onToggleWaterReminders: (Boolean) -> Unit,
    onSelectWaterIntervalHours: (Int) -> Unit,
    onMasterDeleteAllMemories: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var nameDraft by remember(prefs.userName) { mutableStateOf(prefs.userName) }
    val hasApiKey = BuildConfig.GROQ_API_KEY.isNotBlank()

    var backupStatus by remember { mutableStateOf<String?>(null) }
    var waterTestStatus by remember { mutableStateOf<String?>(null) }
    var aiTestStatus by remember { mutableStateOf<String?>(null) }
    var showMasterDeleteConfirm by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingImportPassphrase by remember { mutableStateOf<String?>(null) }
    var showPassphraseMode by remember { mutableStateOf<Boolean?>(null) } // true=export, false=import
    var pendingNotifyAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingNotifyAction?.invoke()
        } else {
            waterTestStatus = "Notification permission denied in system settings."
        }
        pendingNotifyAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingNotifyAction = action
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        val passphrase = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && !passphrase.isNullOrBlank()) {
            scope.launch {
                backupStatus = "Encrypting backup..."
                val res = backupService.exportWithPassphrase(uri.toString(), passphrase)
                backupStatus = res.fold(
                    onSuccess = { "Encrypted backup saved locally." },
                    onFailure = { it.message ?: "Backup export failed." },
                )
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        val passphrase = pendingImportPassphrase
        pendingImportPassphrase = null
        if (uri != null && !passphrase.isNullOrBlank()) {
            scope.launch {
                backupStatus = "Decrypting backup..."
                val res = backupService.importWithPassphrase(uri.toString(), passphrase)
                backupStatus = res.fold(
                    onSuccess = { count -> "Restored $count memories." },
                    onFailure = { "Incorrect passphrase or invalid backup file." },
                )
            }
        }
    }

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = EchoSpacing.Lg, vertical = EchoSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EchoSpacing.Md),
        ) {
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.labelSmall,
                color = EchoColors.TextSecondary,
            )

            // Display name
            GlassCard(shape = EchoShapes.Card) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(EchoSpacing.Md),
                ) {
                    Text(
                        text = "DISPLAY NAME",
                        style = MaterialTheme.typography.labelSmall,
                        color = EchoColors.TextTertiary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            BasicTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it.take(28) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = EchoColors.TextPrimary,
                                ),
                                cursorBrush = SolidColor(EchoColors.TextPrimary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(modifier = Modifier.width(EchoSpacing.Sm))
                        PillButton(
                            label = "Save",
                            onClick = { onSaveDisplayName(nameDraft) },
                            prominent = false,
                        )
                    }
                }
            }

            // Hydration Notifications Card
            GlassCard(shape = EchoShapes.Card) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(EchoSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Water reminders",
                                style = MaterialTheme.typography.titleMedium,
                                color = EchoColors.TextPrimary,
                            )
                            Text(
                                text = "Calm daytime notifications (8 AM – 10 PM) until ${EchoPreferences.MAX_WATER_GLASSES} glasses are logged.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EchoColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(EchoSpacing.Sm))
                        Switch(
                            checked = prefs.waterRemindersEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    runWithNotificationPermission { onToggleWaterReminders(true) }
                                } else {
                                    onToggleWaterReminders(false)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EchoColors.Background,
                                checkedTrackColor = EchoColors.TextPrimary,
                                uncheckedThumbColor = EchoColors.TextSecondary,
                                uncheckedTrackColor = EchoColors.SurfaceElevated,
                                uncheckedBorderColor = EchoColors.Border,
                            ),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(1, 2, 3).forEach { hrs ->
                            val active = prefs.waterReminderIntervalHours == hrs
                            Box(
                                modifier = Modifier
                                    .clip(EchoShapes.Chip)
                                    .background(if (active) EchoColors.PillLight else EchoColors.SurfaceGlass)
                                    .border(1.dp, EchoColors.Border, EchoShapes.Chip)
                                    .clickable(role = Role.Button) { onSelectWaterIntervalHours(hrs) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "Every ${hrs}h",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) EchoColors.PillLightText else EchoColors.TextPrimary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        PillButton(
                            label = "Test",
                            onClick = {
                                runWithNotificationPermission {
                                    WaterReminderScheduler.showHydrationNotification(
                                        context = context,
                                        currentCount = prefs.waterCount,
                                        goal = EchoPreferences.MAX_WATER_GLASSES,
                                        ignoreQuietHours = true,
                                    )
                                    waterTestStatus = if (prefs.waterCount >= EchoPreferences.MAX_WATER_GLASSES) {
                                        "Daily water goal (${EchoPreferences.MAX_WATER_GLASSES}/${EchoPreferences.MAX_WATER_GLASSES}) already reached."
                                    } else {
                                        "Water reminder notification sent."
                                    }
                                }
                            },
                            prominent = false,
                        )
                    }

                    waterTestStatus?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }
                }
            }

            // Grouped Apple-style Preferences Card (AI + Reduced Glass)
            GlassCard(shape = EchoShapes.Card) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                        verticalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "AI categorization & Q&A",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EchoColors.TextPrimary,
                                )
                                Text(
                                    text = if (prefs.aiEnabled) {
                                        "Sends memory text only to Groq (${GroqAiService.AI_MODEL_NAME}). Never audio or photos."
                                    } else {
                                        "Off. Zero network calls; categories are chosen manually."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EchoColors.TextSecondary,
                                )
                            }
                            Spacer(modifier = Modifier.width(EchoSpacing.Sm))
                            Switch(
                                checked = prefs.aiEnabled,
                                onCheckedChange = onToggleAi,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EchoColors.Background,
                                    checkedTrackColor = EchoColors.TextPrimary,
                                    uncheckedThumbColor = EchoColors.TextSecondary,
                                    uncheckedTrackColor = EchoColors.SurfaceElevated,
                                    uncheckedBorderColor = EchoColors.Border,
                                ),
                            )
                        }
                        if (!hasApiKey) {
                            Text(
                                text = "AI is not set up yet (add GROQ_API_KEY in local.properties).",
                                style = MaterialTheme.typography.labelMedium,
                                color = EchoColors.TextSecondary,
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = aiTestStatus ?: "Tap to verify Groq connection",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EchoColors.TextSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(EchoSpacing.Xs))
                                PillButton(
                                    label = "Test AI",
                                    onClick = {
                                        scope.launch {
                                            aiTestStatus = "Testing Groq..."
                                            val res = onTestAiConnection()
                                            aiTestStatus = res.fold(
                                                onSuccess = { it },
                                                onFailure = { it.message ?: "Connection failed." },
                                            )
                                        }
                                    },
                                    prominent = false,
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = EchoColors.BorderSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = EchoSpacing.Md),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Reduced glass blur",
                                style = MaterialTheme.typography.titleMedium,
                                color = EchoColors.TextPrimary,
                            )
                            Text(
                                text = "Use translucent charcoal panels instead of live backdrop blur.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EchoColors.TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(EchoSpacing.Sm))
                        Switch(
                            checked = prefs.reducedGlassOverride,
                            onCheckedChange = onToggleReducedGlass,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = EchoColors.Background,
                                checkedTrackColor = EchoColors.TextPrimary,
                                uncheckedThumbColor = EchoColors.TextSecondary,
                                uncheckedTrackColor = EchoColors.SurfaceElevated,
                                uncheckedBorderColor = EchoColors.Border,
                            ),
                        )
                    }
                }
            }

            // Local Encrypted Backup Card
            GlassCard(shape = EchoShapes.Card) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(EchoSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = EchoIcons.Lock,
                            contentDescription = null,
                            tint = EchoColors.TextSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "LOCAL ENCRYPTED BACKUP",
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextSecondary,
                        )
                    }
                    Text(
                        text = "Export or restore categories, memories, and reminders as an AES-256 encrypted file stored wherever you choose.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoColors.TextSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(EchoSpacing.Xs),
                    ) {
                        PillButton(
                            label = "Export",
                            onClick = { showPassphraseMode = true },
                            prominent = false,
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            label = "Restore",
                            onClick = { showPassphraseMode = false },
                            prominent = false,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    backupStatus?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelMedium,
                            color = EchoColors.TextPrimary,
                        )
                    }
                }
            }

            // Master Delete All Memories Card
            GlassCard(
                shape = EchoShapes.Card,
                fillColor = EchoColors.DangerFill,
                borderColor = EchoColors.DangerBorder,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(EchoSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = EchoIcons.Trash,
                            contentDescription = null,
                            tint = EchoColors.TextPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "MASTER DATA CONTROL",
                            style = MaterialTheme.typography.labelSmall,
                            color = EchoColors.TextPrimary,
                        )
                    }
                    Text(
                        text = "Permanently wipe all $totalMemoriesCount saved ${if (totalMemoriesCount == 1) "memory" else "memories"}, active reminders, and local voice recordings from this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EchoColors.TextSecondary,
                    )
                    PillButton(
                        label = if (totalMemoriesCount == 0) "No memories to delete" else "Delete all memories ($totalMemoriesCount)",
                        leadingIcon = EchoIcons.Trash,
                        onClick = { showMasterDeleteConfirm = true },
                        enabled = totalMemoriesCount > 0,
                        prominent = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(modifier = Modifier.height(EchoSpacing.Md))
        }
    }

    showPassphraseMode?.let { isExport ->
        BackupPassphraseDialog(
            isExport = isExport,
            onDismiss = { showPassphraseMode = null },
            onConfirm = { passphrase ->
                showPassphraseMode = null
                if (isExport) {
                    pendingExportPassphrase = passphrase
                    exportLauncher.launch("echo-backup.echobak")
                } else {
                    pendingImportPassphrase = passphrase
                    importLauncher.launch(arrayOf("*/*"))
                }
            },
        )
    }

    if (showMasterDeleteConfirm) {
        MasterDeleteAllDialog(
            totalCount = totalMemoriesCount,
            onDismiss = { showMasterDeleteConfirm = false },
            onConfirmDeleteAll = {
                showMasterDeleteConfirm = false
                onMasterDeleteAllMemories()
            },
        )
    }
}

@Composable
private fun MasterDeleteAllDialog(
    totalCount: Int,
    onDismiss: () -> Unit,
    onConfirmDeleteAll: () -> Unit,
) {
    var typed by remember { mutableStateOf("") }
    val confirmed = typed.trim().equals("DELETE", ignoreCase = false)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EchoColors.SurfaceElevated,
        titleContentColor = EchoColors.TextPrimary,
        textContentColor = EchoColors.TextSecondary,
        shape = EchoShapes.Card,
        title = {
            Text(
                text = "Delete all $totalCount memories?",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm)) {
                Text(
                    text = "This permanently deletes every note, task, event, photo link, voice note, and scheduled reminder on this device. Categories will stay intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextPrimary,
                )
                Text(
                    text = "Type DELETE to confirm:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextSecondary,
                )
                GlassCard(shape = EchoShapes.Input) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                    ) {
                        if (typed.isEmpty()) {
                            Text(
                                text = "DELETE",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextTertiary,
                            )
                        }
                        BasicTextField(
                            value = typed,
                            onValueChange = { typed = it.take(12) },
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
                label = "Erase all",
                onClick = onConfirmDeleteAll,
                enabled = confirmed,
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
private fun BackupPassphraseDialog(
    isExport: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EchoColors.SurfaceElevated,
        titleContentColor = EchoColors.TextPrimary,
        textContentColor = EchoColors.TextSecondary,
        shape = EchoShapes.Card,
        title = {
            Text(
                text = if (isExport) "Encrypt backup" else "Decrypt backup",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EchoSpacing.Sm)) {
                Text(
                    text = if (isExport) {
                        "Choose a passphrase to lock this backup file."
                    } else {
                        "Enter the passphrase used when this backup was created."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = EchoColors.TextSecondary,
                )
                GlassCard(shape = EchoShapes.Input) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(EchoSpacing.Md),
                    ) {
                        if (passphrase.isEmpty()) {
                            Text(
                                text = "Passphrase (4+ chars)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = EchoColors.TextTertiary,
                            )
                        }
                        BasicTextField(
                            value = passphrase,
                            onValueChange = { passphrase = it },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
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
                label = if (isExport) "Choose location" else "Choose file",
                onClick = { onConfirm(passphrase) },
                enabled = passphrase.length >= 4,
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
