package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.SettingsRepository
import com.example.domain.AdhanTone
import com.example.domain.AlertMode
import com.example.domain.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AdhanAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: return
        val prayerType = runCatching { PrayerType.valueOf(prayerName) }.getOrNull() ?: return
        val mode = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_ALERT_MODE)
            ?.let { runCatching { AlertMode.valueOf(it) }.getOrNull() }
            ?: AlertMode.ADHAN
        val tone = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_ADHAN_TONE)
            ?.let { runCatching { AdhanTone.valueOf(it) }.getOrNull() }
            ?: AdhanTone.HIJAZ
        val isReminder = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_REMINDER, false)
        val reminderMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_REMINDER_MINUTES, 10)
        val cityName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_CITY_NAME).orEmpty()

        NotificationHelper.showPrayerNotification(
            context = context,
            prayerType = prayerType,
            alertMode = mode,
            tone = tone,
            isPreReminder = isReminder,
            reminderMinutes = reminderMinutes,
            cityName = cityName
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository(context.applicationContext)
                val settings = repo.getCurrentSettings()
                PrayerAlarmScheduler.rescheduleAll(context.applicationContext, settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
