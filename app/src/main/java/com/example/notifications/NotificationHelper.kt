package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.AdhanTone
import com.example.domain.AlertMode
import com.example.domain.PrayerType

object NotificationHelper {

    const val CHANNEL_ADHAN_HIJAZ = "miqat_adhan_hijaz_v1"
    const val CHANNEL_ADHAN_FAJR = "miqat_adhan_fajr_v1"
    const val CHANNEL_ADHAN_REMINDER = "miqat_adhan_chime_v1"
    const val CHANNEL_ADHAN_SYSTEM = "miqat_adhan_system_v1"
    const val CHANNEL_SILENT = "miqat_prayer_silent_v1"
    const val CHANNEL_PRE_REMINDER = "miqat_pre_reminder_v1"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val pkg = context.packageName

        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(
                CHANNEL_ADHAN_HIJAZ,
                context.getString(R.string.channel_adhan_name) + " (الحجاز)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhan_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 350, 200, 350)
                setSound(Uri.parse("android.resource://$pkg/${R.raw.adhan_hijaz}"), alarmAttrs)
            },
            NotificationChannel(
                CHANNEL_ADHAN_FAJR,
                context.getString(R.string.channel_adhan_fajr_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhan_fajr_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 250, 300)
                setSound(Uri.parse("android.resource://$pkg/${R.raw.adhan_fajr}"), alarmAttrs)
            },
            NotificationChannel(
                CHANNEL_ADHAN_REMINDER,
                "أذان بنغمة لطيفة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhan_desc)
                enableVibration(true)
                setSound(Uri.parse("android.resource://$pkg/${R.raw.reminder_chime}"), alarmAttrs)
            },
            NotificationChannel(
                CHANNEL_ADHAN_SYSTEM,
                context.getString(R.string.channel_adhan_name) + " (نغمة النظام)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_adhan_desc)
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_SILENT,
                context.getString(R.string.channel_silent_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_silent_desc)
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            },
            NotificationChannel(
                CHANNEL_PRE_REMINDER,
                context.getString(R.string.channel_reminder_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_reminder_desc)
                setSound(Uri.parse("android.resource://$pkg/${R.raw.reminder_chime}"), alarmAttrs)
                enableVibration(true)
            }
        )
        manager.createNotificationChannels(channels)
    }

    private fun channelFor(prayerType: PrayerType, alertMode: AlertMode, tone: AdhanTone): String {
        if (alertMode == AlertMode.SILENT) return CHANNEL_SILENT
        return when (tone) {
            AdhanTone.HIJAZ -> if (prayerType == PrayerType.FAJR) CHANNEL_ADHAN_FAJR else CHANNEL_ADHAN_HIJAZ
            AdhanTone.FAJR_SOFT -> CHANNEL_ADHAN_FAJR
            AdhanTone.REMINDER -> CHANNEL_ADHAN_REMINDER
            AdhanTone.SYSTEM_ALARM -> CHANNEL_ADHAN_SYSTEM
        }
    }

    fun showPrayerNotification(
        context: Context,
        prayerType: PrayerType,
        alertMode: AlertMode,
        tone: AdhanTone,
        isPreReminder: Boolean,
        reminderMinutes: Int,
        cityName: String
    ) {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            prayerType.requestCodeBase + if (isPreReminder) 55 else 5,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPreReminder) {
            "اقتربت صلاة ${prayerType.arabicName}"
        } else if (prayerType == PrayerType.SUNRISE) {
            "وقت الشروق الآن"
        } else {
            "حان الآن وقت صلاة ${prayerType.arabicName}"
        }

        val body = if (isPreReminder) {
            "متبقي $reminderMinutes دقائق على أذان ${prayerType.arabicName} في $cityName"
        } else if (prayerType == PrayerType.SUNRISE) {
            "أشرقت الشمس في $cityName"
        } else {
            "الله أكبر، الله أكبر — حسب التوقيت المحلي لمدينة $cityName"
        }

        val channelId = if (isPreReminder) CHANNEL_PRE_REMINDER else channelFor(prayerType, alertMode, tone)
        val priority = if (isPreReminder || alertMode == AlertMode.SILENT) {
            NotificationCompat.PRIORITY_DEFAULT
        } else {
            NotificationCompat.PRIORITY_HIGH
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_miqat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(
                prayerType.requestCodeBase + if (isPreReminder) 50 else 0,
                notification
            )
        }
    }
}
