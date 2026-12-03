package com.echo.app.data.reminders

import android.Manifest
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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.echo.app.EchoApplication
import com.echo.app.MainActivity
import com.echo.app.R
import com.echo.app.data.datastore.EchoPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

object WaterReminderScheduler {
    const val CHANNEL_ID = "echo_hydration"
    const val NOTIFICATION_ID = 4208
    private const val WORK_NAME = "echo_water_reminder_periodic"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Hydration Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Gentle reminders to drink water throughout the day"
        }
        manager.createNotificationChannel(channel)
    }

    fun syncSchedule(context: Context, enabled: Boolean, intervalHours: Int) {
        ensureChannel(context)
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }
        val hours = intervalHours.coerceIn(1, 4).toLong()
        val request = PeriodicWorkRequestBuilder<WaterReminderWorker>(hours, TimeUnit.HOURS)
            .setInitialDelay(hours, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    fun showHydrationNotification(
        context: Context,
        currentCount: Int,
        goal: Int = EchoPreferences.MAX_WATER_GLASSES,
        ignoreQuietHours: Boolean = false,
    ) {
        if (currentCount >= goal) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }
        if (!ignoreQuietHours) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour < 8 || hour >= 22) return
        }

        val canNotify = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!canNotify) return

        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val logGlassIntent = Intent(context, WaterActionReceiver::class.java).apply {
            action = WaterActionReceiver.ACTION_LOG_GLASS
        }
        val logGlassPending = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID + 1,
            logGlassIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_echo)
            .setContentTitle("Time for a glass of water")
            .setContentText("$currentCount/$goal glasses logged today")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .addAction(0, "Log glass", logGlassPending)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

class WaterReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsStore = EchoPreferences(applicationContext)
        val prefs = prefsStore.preferencesFlow.first()
        if (!prefs.waterRemindersEnabled) return Result.success()

        WaterReminderScheduler.showHydrationNotification(
            context = applicationContext,
            currentCount = prefs.waterCount,
            goal = EchoPreferences.MAX_WATER_GLASSES,
            ignoreQuietHours = false,
        )
        return Result.success()
    }
}

class WaterActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_LOG_GLASS) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? EchoApplication
                val prefsStore = app?.container?.preferences ?: EchoPreferences(context)
                prefsStore.incrementWater()
                NotificationManagerCompat.from(context).cancel(WaterReminderScheduler.NOTIFICATION_ID)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_LOG_GLASS = "com.echo.app.ACTION_LOG_WATER_GLASS"
    }
}
