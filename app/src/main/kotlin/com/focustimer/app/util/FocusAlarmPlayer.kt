package com.focustimer.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plays a looping alarm sound using USAGE_ALARM so it rings even when Do Not Disturb is active.
 */
object FocusAlarmPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private var toneJob: Job? = null
    private var toneGenerator: ToneGenerator? = null

    fun start(context: Context) {
        if (mediaPlayer?.isPlaying == true || toneJob?.isActive == true) return

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        if (alarmUri != null) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    setDataSource(context.applicationContext, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (_: Exception) {
                // Fall back to ToneGenerator below
            }
        }

        startToneFallback()
    }

    private fun startToneFallback() {
        toneJob?.cancel()
        val generator = try {
            ToneGenerator(AudioManager.STREAM_ALARM, 90)
        } catch (_: Exception) {
            null
        } ?: return
        toneGenerator = generator
        toneJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                generator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 450)
                delay(900L)
            }
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            mediaPlayer = null
        }

        toneJob?.cancel()
        toneJob = null
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            toneGenerator = null
        }
    }
}
