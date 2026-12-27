package com.muzrc.quranmy.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.muzrc.quranmy.data.QuranPrefs

class DailyReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val prefs = QuranPrefs(context)

        when (action) {
            DailyReminderManager.ACTION_DAILY_REMINDER -> {
                if (prefs.isDailyReminderEnabled) {
                    DailyReminderManager.showReminderNotification(context, isTest = false)
                    DailyReminderManager.scheduleNextReminder(
                        context,
                        prefs.reminderHour,
                        prefs.reminderMinute
                    )
                }
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                DailyReminderManager.syncSchedule(context)
            }
        }
    }
}
