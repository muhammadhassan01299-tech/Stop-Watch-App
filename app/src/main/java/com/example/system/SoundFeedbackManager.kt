package com.example.system

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class SoundFeedbackManager(private val context: Context) {

    enum class Effect {
        START,
        PAUSE,
        LAP,
        RESET,
        TIMER_COMPLETE
    }

    private var toneGenerator: ToneGenerator? = null

    private fun getOrCreateToneGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 55)
            }.getOrNull()
        }
        return toneGenerator
    }

    fun playSound(effect: Effect, enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val gen = getOrCreateToneGenerator() ?: return
            when (effect) {
                Effect.START -> gen.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                Effect.PAUSE -> gen.startTone(ToneGenerator.TONE_PROP_ACK, 70)
                Effect.LAP -> gen.startTone(ToneGenerator.TONE_PROP_BEEP2, 85)
                Effect.RESET -> gen.startTone(ToneGenerator.TONE_PROP_NACK, 65)
                Effect.TIMER_COMPLETE -> gen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 650)
            }
        }
    }

    fun vibrateAlarm(enabled: Boolean) {
        if (!enabled) return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                mgr?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0L, 280L, 140L, 280L, 140L, 420L)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0L, 280L, 140L, 280L), -1)
                }
            }
        }
    }
}
