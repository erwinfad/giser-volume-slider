package io.github.giser

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager

object Haptics {
    private const val LENGTH_MS = 25L

    fun play(c: Context, pct: Int) {
        if (pct <= 0) return
        val v = c.getSystemService(VibratorManager::class.java).defaultVibrator
        v.vibrate(
            if (v.hasAmplitudeControl()) VibrationEffect.createOneShot(LENGTH_MS, vibrationAmplitude(pct))
            // Motor tanpa pengatur kekuatan: lebih kuat berarti lebih lama.
            else VibrationEffect.createOneShot(10L + 40L * pct / 100, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }
}
