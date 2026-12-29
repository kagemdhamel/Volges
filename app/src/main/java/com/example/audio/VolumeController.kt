package com.example.audio

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.example.data.ScrubTargetStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StreamState(
    val streamType: Int,
    val label: String,
    val current: Int,
    val max: Int,
    val min: Int = 0
) {
    val fraction: Float
        get() = if (max <= min) 0f else ((current - min).toFloat() / (max - min).toFloat()).coerceIn(0f, 1f)
    val percent: Int
        get() = (fraction * 100).toInt()
}

data class AudioSnapshot(
    val media: StreamState,
    val ring: StreamState,
    val notification: StreamState,
    val alarm: StreamState,
    val call: StreamState,
    val ringerMode: Int,
    val isMusicActive: Boolean,
)

class VolumeController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<AudioSnapshot> = _snapshot.asStateFlow()

    private var receiverRegistered = false
    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refresh()
        }
    }

    fun registerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.INTERNAL_RINGER_MODE_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(context, volumeReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
        refresh()
    }

    fun unregisterReceiver() {
        if (!receiverRegistered) return
        runCatching { context.unregisterReceiver(volumeReceiver) }
        receiverRegistered = false
    }

    fun refresh(): AudioSnapshot {
        val next = readSnapshot()
        _snapshot.value = next
        return next
    }

    private fun readSnapshot(): AudioSnapshot {
        return AudioSnapshot(
            media = readStream(AudioManager.STREAM_MUSIC, "Media"),
            ring = readStream(AudioManager.STREAM_RING, "Dering"),
            notification = readStream(AudioManager.STREAM_NOTIFICATION, "Notifikasi"),
            alarm = readStream(AudioManager.STREAM_ALARM, "Alarm"),
            call = readStream(AudioManager.STREAM_VOICE_CALL, "Panggilan"),
            ringerMode = audioManager.ringerMode,
            isMusicActive = audioManager.isMusicActive
        )
    }

    private fun readStream(streamType: Int, label: String): StreamState {
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { audioManager.getStreamMinVolume(streamType) }.getOrDefault(0)
        } else {
            0
        }
        val current = audioManager.getStreamVolume(streamType).coerceIn(min, max)
        return StreamState(
            streamType = streamType,
            label = label,
            current = current,
            max = max,
            min = min
        )
    }

    fun resolveTargetStream(preference: ScrubTargetStream): Int {
        return when (preference) {
            ScrubTargetStream.MEDIA -> AudioManager.STREAM_MUSIC
            ScrubTargetStream.RING -> AudioManager.STREAM_RING
            ScrubTargetStream.AUTO -> when {
                audioManager.mode == AudioManager.MODE_IN_CALL ||
                    audioManager.mode == AudioManager.MODE_IN_COMMUNICATION -> AudioManager.STREAM_VOICE_CALL
                audioManager.isMusicActive -> AudioManager.STREAM_MUSIC
                else -> AudioManager.STREAM_MUSIC
            }
        }
    }

    fun setStreamVolume(streamType: Int, value: Int, showSystemUi: Boolean = false) {
        val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { audioManager.getStreamMinVolume(streamType) }.getOrDefault(0)
        } else 0
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val clamped = value.coerceIn(min, max)
        val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
        runCatching { audioManager.setStreamVolume(streamType, clamped, flags) }
        refresh()
    }

    fun adjustStreamByDelta(streamType: Int, direction: Int, showSystemUi: Boolean = false): StreamState {
        val adj = when {
            direction > 0 -> AudioManager.ADJUST_RAISE
            direction < 0 -> AudioManager.ADJUST_LOWER
            else -> AudioManager.ADJUST_SAME
        }
        val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
        runCatching { audioManager.adjustStreamVolume(streamType, adj, flags) }
        val snap = refresh()
        return when (streamType) {
            AudioManager.STREAM_MUSIC -> snap.media
            AudioManager.STREAM_RING -> snap.ring
            AudioManager.STREAM_NOTIFICATION -> snap.notification
            AudioManager.STREAM_ALARM -> snap.alarm
            AudioManager.STREAM_VOICE_CALL -> snap.call
            else -> snap.media
        }
    }

    fun showSystemVolumePanel(streamType: Int = AudioManager.STREAM_MUSIC) {
        runCatching {
            audioManager.adjustStreamVolume(
                streamType,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }
    }

    fun setRingerMode(mode: Int): Boolean {
        return try {
            if (mode == AudioManager.RINGER_MODE_SILENT &&
                !notificationManager.isNotificationPolicyAccessGranted
            ) {

                audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
                refresh()
                false
            } else {
                audioManager.ringerMode = mode
                refresh()
                true
            }
        } catch (_: SecurityException) {
            false
        }
    }

    fun cycleRingerMode(): Int {
        val next = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> if (notificationManager.isNotificationPolicyAccessGranted) {
                AudioManager.RINGER_MODE_SILENT
            } else {
                AudioManager.RINGER_MODE_NORMAL
            }
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        setRingerMode(next)
        return audioManager.ringerMode
    }

    fun performTickHaptic(strong: Boolean = false) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (vibrator == null || !vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val effectId = if (strong) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK
            runCatching { vibrator.vibrate(VibrationEffect.createPredefined(effectId)) }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ms = if (strong) 22L else 10L
            runCatching { vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
        } else {
            @Suppress("DEPRECATION")
            runCatching { vibrator.vibrate(if (strong) 22L else 10L) }
        }
    }
}
