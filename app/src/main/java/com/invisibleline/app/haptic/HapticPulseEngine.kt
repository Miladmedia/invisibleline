package com.invisibleline.app.haptic

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.invisibleline.app.domain.model.HapticPattern

class HapticPulseEngine(private val context: Context) {

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    fun triggerPattern(pattern: HapticPattern, bypassSilent: Boolean) {
        if (!vibrator.hasVibrator()) return

        if (!bypassSilent && isPhoneSilentOrDnd()) {
            return
        }

        val effect = VibrationEffect.createWaveform(pattern.timings, pattern.amplitudes, -1)
        vibrator.vibrate(effect)
    }

    fun triggerRaw(timings: LongArray, amplitudes: IntArray, bypassSilent: Boolean) {
        if (!vibrator.hasVibrator()) return
        if (!bypassSilent && isPhoneSilentOrDnd()) return
        val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
        vibrator.vibrate(effect)
    }

    private fun isPhoneSilentOrDnd(): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        return audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT
    }
}
