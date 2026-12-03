package com.echo.app.data.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.echo.app.MainActivity
import com.echo.app.R
import com.echo.app.data.datastore.EchoPreferences
import com.echo.app.data.room.EchoDatabase
import com.echo.app.data.room.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface ReminderAlarmController {
    fun scheduleReminder(reminder: ReminderEntity, title: String)
    fun cancelReminder(reminderId: String)
}

class ReminderScheduler(private val context: Context) : ReminderAlarmController {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun ensureNotificationChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Task & Event Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Local reminders for scheduled tasks and upcoming events"
        }
        manager.createNotificationChannel(channel)
    }

    override fun scheduleReminder(reminder: ReminderEntity, title: String) {
        if (!reminder.isActive) return
        ensureNotificationChannel()

        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_MEMORY_ID, reminder.memoryId)
            putExtra(EXTRA_TITLE, title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val triggerAt = reminder.scheduledAt.coerceAtLeast(System.currentTimeMillis() + 1_000L)
        alarmManager?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent,
        )
    }

    override fun cancelReminder(reminderId: String) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager?.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    companion object {
        const val CHANNEL_ID = "echo_reminders"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_MEMORY_ID = "extra_memory_id"
        const val EXTRA_TITLE = "extra_title"
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val memoryId = intent.getStringExtra(ReminderScheduler.EXTRA_MEMORY_ID) ?: return
        val fallbackTitle = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Echo reminder"

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = EchoDatabase.getInstance(context).echoDao()
                val memory = dao.getMemoryById(memoryId)
                if (memory == null || memory.completedAt != null) {
                    dao.deactivateReminder(reminderId)
                    return@launch
                }

                val scheduler = ReminderScheduler(context)
                scheduler.ensureNotificationChannel()

                val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }

                if (canNotify) {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_OPEN_MEMORY_ID, memoryId)
                    }
                    val contentPending = PendingIntent.getActivity(
                        context,
                        memoryId.hashCode(),
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                    val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_stat_echo)
                        .setContentTitle(memory.title.ifBlank { fallbackTitle })
                        .setContentText(memory.content.ifBlank { "Scheduled reminder from Echo" })
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setAutoCancel(true)
                        .setContentIntent(contentPending)
                        .build()

                    NotificationManagerCompat.from(context).notify(memoryId.hashCode(), notification)
                }

                dao.deactivateReminder(reminderId)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_MEMORY_ID = "extra_open_memory_id"
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = EchoDatabase.getInstance(context).echoDao()
                val scheduler = ReminderScheduler(context)
                val now = System.currentTimeMillis()
                val activeReminders = dao.getAllActiveReminders()
                for (reminder in activeReminders) {
                    val memory = dao.getMemoryById(reminder.memoryId)
                    if (memory == null || memory.completedAt != null) {
                        dao.deactivateReminder(reminder.id)
                    } else if (reminder.scheduledAt > now) {
                        scheduler.scheduleReminder(reminder, memory.title)
                    }
                }

                val prefs = EchoPreferences(context).preferencesFlow.first()
                WaterReminderScheduler.syncSchedule(
                    context = context,
                    enabled = prefs.waterRemindersEnabled,
                    intervalHours = prefs.waterReminderIntervalHours,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
