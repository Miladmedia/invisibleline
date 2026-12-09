package com.invisibleline.app.worker

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.invisibleline.app.InvisibleLineApp
import com.invisibleline.app.MainActivity
import com.invisibleline.app.R
import com.invisibleline.app.data.local.AppDatabase
import com.invisibleline.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WindowScheduler(private val context: Context) {

    fun scheduleDailyWorkers() {
        val request = PeriodicWorkRequestBuilder<TimeWindowWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "invisible_line_window_checker",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun scheduleExactNightlyCapsule(hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WindowAlarmReceiver::class.java).apply {
            action = ACTION_UNLOCK_CAPSULE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CAPSULE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    companion object {
        const val ACTION_UNLOCK_CAPSULE = "com.invisibleline.app.UNLOCK_CAPSULE"
        private const val REQ_CAPSULE = 1002
    }
}

class TimeWindowWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext)
        val settings = prefs.settingsFlow.first()

        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (settings.quietHours.enabled) {
            val start = settings.quietHours.startHour
            val end = settings.quietHours.endHour
            val isQuiet = if (start > end) {
                nowHour >= start || nowHour < end
            } else {
                nowHour in start until end
            }
            if (isQuiet) return Result.success()
        }

        if (settings.windowsPerDay > 0 && (0..100).random() < 20) {
            val durationMs = if (settings.windowDuration.minutes > 0) {
                settings.windowDuration.minutes * 60_000L
            } else {
                Long.MAX_VALUE / 2
            }
            prefs.setActiveWindowExpiresAt(System.currentTimeMillis() + durationMs)
            showWindowNotification()
        }

        return Result.success()
    }

    private fun showWindowNotification() {
        val intent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(
            applicationContext,
            InvisibleLineApp.CHANNEL_TIME_WINDOW
        )
            .setSmallIcon(R.drawable.ic_invisible_line_logo)
            .setContentTitle("خط نامرئی متصل شد!")
            .setContentText("یک دریچه کوتاه همین الان باز شد؛ حس الانت رو بفرست.")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.notify(2001, notification)
    }
}

class WindowAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WindowScheduler.ACTION_UNLOCK_CAPSULE) {
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getInstance(context)
                db.capsuleDao().unlockAllPending()

                val prefs = UserPreferencesRepository(context).settingsFlow.first()
                if (prefs.autoDeleteArchive24h) {
                    val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(24)
                    db.capsuleDao().deleteOlderThan(cutoff)
                }

                val notification = NotificationCompat.Builder(
                    context,
                    InvisibleLineApp.CHANNEL_CAPSULE
                )
                    .setSmallIcon(R.drawable.ic_invisible_line_logo)
                    .setContentTitle("کپسول زمان شبانه باز شد!")
                    .setContentText("لحظه‌های امروزتون آماده مروره.")
                    .setAutoCancel(true)
                    .build()

                context.getSystemService(NotificationManager::class.java).notify(2002, notification)
            }
        }
    }
}
