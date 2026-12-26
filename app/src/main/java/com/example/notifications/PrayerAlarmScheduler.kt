package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.AlertMode
import com.example.domain.PrayerTimeCalculator
import com.example.domain.PrayerType
import com.example.domain.UserSettings
import java.util.Calendar

object PrayerAlarmScheduler {

    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_ALERT_MODE = "extra_alert_mode"
    const val EXTRA_ADHAN_TONE = "extra_adhan_tone"
    const val EXTRA_IS_REMINDER = "extra_is_reminder"
    const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
    const val EXTRA_CITY_NAME = "extra_city_name"

    fun canScheduleExact(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
    }

    fun rescheduleAll(context: Context, settings: UserSettings) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val tz = settings.activeTimeZone

        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
        val todaySchedule = PrayerTimeCalculator.calculateDaySchedule(
            todayCal.get(Calendar.YEAR),
            todayCal.get(Calendar.MONTH),
            todayCal.get(Calendar.DAY_OF_MONTH),
            settings.activeLatitude,
            settings.activeLongitude,
            tz,
            settings.calculationMethod,
            settings.asrMadhab
        )

        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowSchedule = PrayerTimeCalculator.calculateDaySchedule(
            tomorrowCal.get(Calendar.YEAR),
            tomorrowCal.get(Calendar.MONTH),
            tomorrowCal.get(Calendar.DAY_OF_MONTH),
            settings.activeLatitude,
            settings.activeLongitude,
            tz,
            settings.calculationMethod,
            settings.asrMadhab
        )

        val exactAllowed = canScheduleExact(context)

        PrayerType.entries.forEach { type ->
            val mode = settings.alertModeFor(type)
            val mainReqCode = type.requestCodeBase + 1
            val remReqCode = type.requestCodeBase + 2

            // Cancel existing pending intents first
            cancelAlarm(context, alarmManager, mainReqCode)
            cancelAlarm(context, alarmManager, remReqCode)

            if (mode == AlertMode.OFF) return@forEach

            val todayTime = todaySchedule.entryFor(type).timeMillis
            val tomorrowTime = tomorrowSchedule.entryFor(type).timeMillis
            val targetTime = if (todayTime > now + 5_000L) todayTime else tomorrowTime

            scheduleSingle(
                context = context,
                alarmManager = alarmManager,
                requestCode = mainReqCode,
                triggerAtMillis = targetTime,
                exactAllowed = exactAllowed,
                prayerType = type,
                mode = mode,
                settings = settings,
                isReminder = false
            )

            // Pre-Adhan reminder for fard prayers only
            if (type.isFard && settings.reminderMinutesBefore > 0) {
                val reminderOffsetMs = settings.reminderMinutesBefore * 60_000L
                val todayRem = todayTime - reminderOffsetMs
                val tomorrowRem = tomorrowTime - reminderOffsetMs
                val targetRem = when {
                    todayRem > now + 5_000L -> todayRem
                    tomorrowRem > now + 5_000L -> tomorrowRem
                    else -> -1L
                }
                if (targetRem > 0L) {
                    scheduleSingle(
                        context = context,
                        alarmManager = alarmManager,
                        requestCode = remReqCode,
                        triggerAtMillis = targetRem,
                        exactAllowed = exactAllowed,
                        prayerType = type,
                        mode = mode,
                        settings = settings,
                        isReminder = true
                    )
                }
            }
        }
    }

    private fun scheduleSingle(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        exactAllowed: Boolean,
        prayerType: PrayerType,
        mode: AlertMode,
        settings: UserSettings,
        isReminder: Boolean
    ) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java).apply {
            putExtra(EXTRA_PRAYER_NAME, prayerType.name)
            putExtra(EXTRA_ALERT_MODE, mode.name)
            putExtra(EXTRA_ADHAN_TONE, settings.adhanTone.name)
            putExtra(EXTRA_IS_REMINDER, isReminder)
            putExtra(EXTRA_REMINDER_MINUTES, settings.reminderMinutesBefore)
            putExtra(EXTRA_CITY_NAME, settings.activeCityName)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
        val intent = Intent(context, AdhanAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }
}
