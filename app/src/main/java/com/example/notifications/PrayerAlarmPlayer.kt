package com.example.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object PrayerAlarmPlayer {

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    @Volatile
    private var activeVibrator: Vibrator? = null

    fun resolveAlarmUri(context: Context, toneUriString: String): Uri? {
        if (toneUriString.isNotBlank()) {
            runCatching { return Uri.parse(toneUriString) }
        }
        return RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun resolveToneTitle(context: Context, toneUriString: String, fallbackTitle: String): String {
        if (toneUriString.isBlank()) return fallbackTitle
        return runCatching {
            val uri = Uri.parse(toneUriString)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            val title = ringtone?.getTitle(context)
            ringtone?.stop()
            title?.takeIf { it.isNotBlank() } ?: fallbackTitle
        }.getOrDefault(fallbackTitle)
    }

    @Synchronized
    fun startAlarm(context: Context, toneUriString: String, vibrate: Boolean = true) {
        stopAlarm(context)
        val appContext = context.applicationContext ?: context
        val uri = resolveAlarmUri(appContext, toneUriString)
        if (uri != null) {
            runCatching {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appContext, uri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
            }
        }
        if (vibrate) {
            startVibration(appContext)
        }
    }

    @Synchronized
    fun stopAlarm(context: Context? = null) {
        runCatching {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        }
        mediaPlayer = null

        runCatching {
            activeVibrator?.cancel()
            val ctx = context?.applicationContext ?: context
            if (ctx != null) {
                getVibrator(ctx)?.cancel()
            }
        }
        activeVibrator = null
    }

    private fun startVibration(context: Context) {
        runCatching {
            val vibrator = getVibrator(context) ?: return
            activeVibrator = vibrator
            val timings = longArrayOf(0L, 650L, 450L, 650L, 900L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, 0)
            }
        }
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
