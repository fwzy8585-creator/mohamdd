package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import com.example.R
import com.example.domain.AdhanTone
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdhanAudioPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private var ringtone: Ringtone? = null

    private val _playingTone = MutableStateFlow<AdhanTone?>(null)
    val playingTone: StateFlow<AdhanTone?> = _playingTone.asStateFlow()

    fun soundUriForTone(context: Context, tone: AdhanTone): Uri? {
        val pkg = context.packageName
        return when (tone) {
            AdhanTone.HIJAZ -> Uri.parse("android.resource://$pkg/${R.raw.adhan_hijaz}")
            AdhanTone.FAJR_SOFT -> Uri.parse("android.resource://$pkg/${R.raw.adhan_fajr}")
            AdhanTone.REMINDER -> Uri.parse("android.resource://$pkg/${R.raw.reminder_chime}")
            AdhanTone.SYSTEM_ALARM -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        }
    }

    fun togglePreview(context: Context, tone: AdhanTone) {
        if (_playingTone.value == tone) {
            stop()
            return
        }
        stop()
        try {
            if (tone == AdhanTone.SYSTEM_ALARM) {
                val uri = soundUriForTone(context, tone) ?: return
                ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)?.apply {
                    play()
                }
                _playingTone.value = tone
            } else {
                val resId = when (tone) {
                    AdhanTone.HIJAZ -> R.raw.adhan_hijaz
                    AdhanTone.FAJR_SOFT -> R.raw.adhan_fajr
                    AdhanTone.REMINDER -> R.raw.reminder_chime
                    AdhanTone.SYSTEM_ALARM -> R.raw.adhan_hijaz
                }
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    val afd = context.resources.openRawResourceFd(resId)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setOnCompletionListener {
                        stop()
                    }
                    setOnErrorListener { _, _, _ ->
                        stop()
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
                _playingTone.value = tone
            }
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching {
            ringtone?.stop()
        }
        ringtone = null
        _playingTone.value = null
    }
}
