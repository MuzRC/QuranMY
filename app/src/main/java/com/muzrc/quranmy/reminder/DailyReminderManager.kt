package com.muzrc.quranmy.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.muzrc.quranmy.MainActivity
import com.muzrc.quranmy.R
import com.muzrc.quranmy.data.QuranPrefs
import com.muzrc.quranmy.data.ReadingProgressManager
import com.muzrc.quranmy.data.SurahCatalog
import java.util.Calendar
import java.util.Locale

/**
 * Penjadual Peringatan Bacaan Harian ringan berasaskan AlarmManager (sifar servis latar belakang).
 * Berfungsi merentasi mod Doze dan dijadual semula automatik selepas restart peranti.
 */
object DailyReminderManager {

    const val ACTION_DAILY_REMINDER = "com.muzrc.quranmy.ACTION_DAILY_REMINDER"
    private const val CHANNEL_ID = "quranmy_daily_reminder"
    private const val REQUEST_CODE_ALARM = 5001
    private const val NOTIFICATION_ID = 5002

    fun formatTime(hour: Int, minute: Int): String {
        return String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun syncSchedule(context: Context) {
        val prefs = QuranPrefs(context)
        if (prefs.isDailyReminderEnabled) {
            scheduleNextReminder(context, prefs.reminderHour, prefs.reminderMinute)
        } else {
            cancelReminder(context)
        }
    }

    fun scheduleNextReminder(context: Context, hour: Int, minute: Int) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildAlarmPendingIntent(appCtx)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis() + 10_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val triggerAt = cal.timeInMillis
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancelReminder(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildAlarmPendingIntent(appCtx))
    }

    fun showReminderNotification(context: Context, isTest: Boolean = false): Boolean {
        val appCtx = context.applicationContext
        if (!hasNotificationPermission(appCtx)) return false

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannel(appCtx, nm)

        val prefs = QuranPrefs(appCtx)
        val progress = ReadingProgressManager(appCtx)
        val isKids = prefs.isKidsMode
        val lastSurah = SurahCatalog.getSurahByNumber(prefs.getLastReadSurah())
        val lastAyah = prefs.getLastReadAyah()
        val streak = progress.getCurrentStreak(isKids)

        val title = if (isTest) {
            appCtx.getString(R.string.reminder_notif_test_title)
        } else {
            appCtx.getString(R.string.reminder_notif_title)
        }

        val body = if (streak > 0) {
            appCtx.getString(
                R.string.reminder_notif_body_streak,
                lastSurah.rumiName,
                lastAyah,
                streak
            )
        } else {
            appCtx.getString(
                R.string.reminder_notif_body_default,
                lastSurah.rumiName,
                lastAyah
            )
        }

        val openIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            appCtx,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
        return true
    }

    private fun ensureNotificationChannel(context: Context, nm: NotificationManager) {
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.reminder_channel_desc)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyReminderReceiver::class.java).apply {
            action = ACTION_DAILY_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
