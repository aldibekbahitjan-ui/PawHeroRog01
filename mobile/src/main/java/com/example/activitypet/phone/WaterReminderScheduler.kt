package com.example.activitypet.phone

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.activitypet.engine.PetGameEngine
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.ceil
import kotlin.math.max

object WaterReminderScheduler {
    const val CHANNEL_ID = "water_reminders"
    const val NOTIFICATION_ID = 2001
    const val ACTION_ADD_WATER = "com.example.activitypet.phone.ACTION_ADD_200ML_WATER"

    private const val UNIQUE_WORK_NAME = "smart_water_reminder_work"
    private const val PORTION_ML = 200
    private const val START_HOUR = 10
    private const val END_HOUR = 20

    fun schedule(context: Context) {
        val appContext = context.applicationContext
        createChannel(appContext)
        val delayMs = computeNextDelayMillis(appContext)
        val request = OneTimeWorkRequestBuilder<WaterReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .addTag(UNIQUE_WORK_NAME)
            .build()
        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val language = PhoneRepository.get(context.applicationContext).state.value.language
            val channel = NotificationChannel(
                CHANNEL_ID,
                uiTranslate(language, "Water reminders"),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = uiTranslate(language, "Hydration reminders for your pet spirit")
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    fun shouldNotifyNow(context: Context): Boolean {
        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        if (hour < START_HOUR || hour >= END_HOUR) return false
        return remainingWaterMl(context) > 0
    }

    fun remainingWaterMl(context: Context): Int {
        val state = PhoneRepository.get(context.applicationContext).state.value
        val target = PetGameEngine.buildTargets(state.profile).waterMl.coerceAtLeast(PORTION_ML)
        return (target - state.stats.waterMl).coerceAtLeast(0)
    }

    fun targetWaterMl(context: Context): Int {
        val state = PhoneRepository.get(context.applicationContext).state.value
        return PetGameEngine.buildTargets(state.profile).waterMl.coerceAtLeast(PORTION_ML)
    }

    private fun computeNextDelayMillis(context: Context): Long {
        val now = Calendar.getInstance()
        val next = now.clone() as Calendar
        val hour = now.get(Calendar.HOUR_OF_DAY)

        if (hour < START_HOUR) {
            next.set(Calendar.HOUR_OF_DAY, START_HOUR)
            next.set(Calendar.MINUTE, 0)
            next.set(Calendar.SECOND, 0)
            next.set(Calendar.MILLISECOND, 0)
            return max(0L, next.timeInMillis - now.timeInMillis)
        }

        if (hour >= END_HOUR || remainingWaterMl(context) <= 0) {
            next.add(Calendar.DAY_OF_YEAR, 1)
            next.set(Calendar.HOUR_OF_DAY, START_HOUR)
            next.set(Calendar.MINUTE, 0)
            next.set(Calendar.SECOND, 0)
            next.set(Calendar.MILLISECOND, 0)
            return max(0L, next.timeInMillis - now.timeInMillis)
        }

        val end = now.clone() as Calendar
        end.set(Calendar.HOUR_OF_DAY, END_HOUR)
        end.set(Calendar.MINUTE, 0)
        end.set(Calendar.SECOND, 0)
        end.set(Calendar.MILLISECOND, 0)

        val portionsLeft = ceil(remainingWaterMl(context) / PORTION_ML.toFloat()).toInt().coerceAtLeast(1)
        val millisUntilEnd = max(30L * 60L * 1000L, end.timeInMillis - now.timeInMillis)
        return (millisUntilEnd / portionsLeft).coerceIn(20L * 60L * 1000L, 2L * 60L * 60L * 1000L)
    }

    fun buildNotification(context: Context): Notification {
        val remaining = remainingWaterMl(context)
        val target = targetWaterMl(context)
        val intent = Intent(context, WaterReminderReceiver::class.java).apply {
            action = ACTION_ADD_WATER
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val actionIntent = PendingIntent.getBroadcast(context, 3102, intent, flags)

        val language = PhoneRepository.get(context.applicationContext).state.value.language
        val title = uiTranslate(language, "Time to hydrate")
        val shortText = uiTranslate(language, "Drink 200 ml. Remaining: $remaining / $target ml")
        val longText = uiTranslate(language, "Drink 200 ml to keep Lumi’s hydration aura stable. Remaining today: $remaining ml of $target ml.")
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_action_water)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(longText)
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_action_water, uiTranslate(language, "+200 ml"), actionIntent)
            .build()
    }

    fun notify(context: Context) {
        if (!canPostNotifications(context)) return
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, buildNotification(context))
    }

    fun cancelCurrentNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
