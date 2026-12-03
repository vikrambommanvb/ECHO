package com.echo.app

import android.content.Context
import com.echo.app.data.ai.AiService
import com.echo.app.data.ai.GroqAiService
import com.echo.app.data.backup.LocalEncryptedBackupService
import com.echo.app.data.datastore.EchoPreferences
import com.echo.app.data.datastore.EchoUserPrefs
import com.echo.app.data.reminders.ReminderScheduler
import com.echo.app.data.reminders.WaterReminderScheduler
import com.echo.app.data.repositories.EchoRepository
import com.echo.app.data.room.EchoDatabase
import com.echo.app.features.capture.VoiceAudioManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EchoContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: EchoDatabase by lazy { EchoDatabase.getInstance(appContext) }
    val preferences: EchoPreferences by lazy { EchoPreferences(appContext) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(appContext) }

    val repository: EchoRepository by lazy {
        EchoRepository(
            dao = database.echoDao(),
            reminderController = reminderScheduler,
        )
    }

    private val _currentPrefs = MutableStateFlow(EchoUserPrefs())
    val currentPrefs: StateFlow<EchoUserPrefs> = _currentPrefs.asStateFlow()

    val aiService: AiService by lazy {
        GroqAiService(
            apiKeyProvider = { BuildConfig.GROQ_API_KEY },
            aiEnabledProvider = { _currentPrefs.value.aiEnabled },
        )
    }

    val voiceAudioManager: VoiceAudioManager by lazy {
        VoiceAudioManager(appContext)
    }

    val backupService: LocalEncryptedBackupService by lazy {
        LocalEncryptedBackupService(
            context = appContext,
            dao = database.echoDao(),
            reminderController = reminderScheduler,
        )
    }

    init {
        reminderScheduler.ensureNotificationChannel()
        WaterReminderScheduler.ensureChannel(appContext)
        scope.launch {
            repository.ensureSeedDataIfEmpty()
        }
        scope.launch {
            var lastWaterEnabled: Boolean? = null
            var lastWaterInterval: Int? = null
            preferences.preferencesFlow.collect { prefs ->
                _currentPrefs.value = prefs
                if (lastWaterEnabled != prefs.waterRemindersEnabled ||
                    lastWaterInterval != prefs.waterReminderIntervalHours
                ) {
                    lastWaterEnabled = prefs.waterRemindersEnabled
                    lastWaterInterval = prefs.waterReminderIntervalHours
                    WaterReminderScheduler.syncSchedule(
                        context = appContext,
                        enabled = prefs.waterRemindersEnabled,
                        intervalHours = prefs.waterReminderIntervalHours,
                    )
                }
            }
        }
    }
}
