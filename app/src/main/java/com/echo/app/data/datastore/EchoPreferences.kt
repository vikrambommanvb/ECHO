package com.echo.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.echo.app.core.utils.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.echoDataStore: DataStore<Preferences> by preferencesDataStore(name = "echo_prefs")

data class EchoUserPrefs(
    val hasCompletedOnboarding: Boolean = false,
    val userName: String = "Friend",
    val waterCount: Int = 0,
    val waterDateKey: String = "",
    val aiEnabled: Boolean = true,
    val reducedGlassOverride: Boolean = false,
    val waterRemindersEnabled: Boolean = true,
    val waterReminderIntervalHours: Int = 2,
)

class EchoPreferences(private val context: Context) {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val USER_NAME = stringPreferencesKey("user_name")
        val WATER_COUNT = intPreferencesKey("water_count")
        val WATER_DATE_KEY = stringPreferencesKey("water_date_key")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val REDUCED_GLASS_OVERRIDE = booleanPreferencesKey("reduced_glass_override")
        val WATER_REMINDERS_ENABLED = booleanPreferencesKey("water_reminders_enabled")
        val WATER_REMINDER_INTERVAL_HOURS = intPreferencesKey("water_reminder_interval_hours")
    }

    val preferencesFlow: Flow<EchoUserPrefs> = context.echoDataStore.data.map { prefs ->
        val today = DateTimeUtils.todayDateKey()
        val storedDate = prefs[Keys.WATER_DATE_KEY].orEmpty()
        val effectiveWaterCount = if (storedDate == today) {
            (prefs[Keys.WATER_COUNT] ?: 0).coerceIn(0, MAX_WATER_GLASSES)
        } else {
            0
        }
        EchoUserPrefs(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Friend",
            waterCount = effectiveWaterCount,
            waterDateKey = today,
            aiEnabled = prefs[Keys.AI_ENABLED] ?: true,
            reducedGlassOverride = prefs[Keys.REDUCED_GLASS_OVERRIDE] ?: false,
            waterRemindersEnabled = prefs[Keys.WATER_REMINDERS_ENABLED] ?: true,
            waterReminderIntervalHours = (prefs[Keys.WATER_REMINDER_INTERVAL_HOURS] ?: 2).coerceIn(1, 4),
        )
    }

    suspend fun completeOnboarding(name: String) {
        val cleaned = name.trim().ifBlank { "Friend" }
        context.echoDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.USER_NAME] = cleaned
        }
    }

    suspend fun setUserName(name: String) {
        val cleaned = name.trim().ifBlank { "Friend" }
        context.echoDataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = cleaned
        }
    }

    suspend fun incrementWater() {
        val today = DateTimeUtils.todayDateKey()
        context.echoDataStore.edit { prefs ->
            val currentDate = prefs[Keys.WATER_DATE_KEY]
            val currentCount = if (currentDate == today) prefs[Keys.WATER_COUNT] ?: 0 else 0
            prefs[Keys.WATER_DATE_KEY] = today
            prefs[Keys.WATER_COUNT] = (currentCount + 1).coerceAtMost(MAX_WATER_GLASSES)
        }
    }

    suspend fun resetWater() {
        val today = DateTimeUtils.todayDateKey()
        context.echoDataStore.edit { prefs ->
            prefs[Keys.WATER_DATE_KEY] = today
            prefs[Keys.WATER_COUNT] = 0
        }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.echoDataStore.edit { prefs ->
            prefs[Keys.AI_ENABLED] = enabled
        }
    }

    suspend fun setReducedGlassOverride(enabled: Boolean) {
        context.echoDataStore.edit { prefs ->
            prefs[Keys.REDUCED_GLASS_OVERRIDE] = enabled
        }
    }

    suspend fun setWaterRemindersEnabled(enabled: Boolean) {
        context.echoDataStore.edit { prefs ->
            prefs[Keys.WATER_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun setWaterReminderIntervalHours(hours: Int) {
        context.echoDataStore.edit { prefs ->
            prefs[Keys.WATER_REMINDER_INTERVAL_HOURS] = hours.coerceIn(1, 4)
        }
    }

    companion object {
        const val MAX_WATER_GLASSES = 8
    }
}
