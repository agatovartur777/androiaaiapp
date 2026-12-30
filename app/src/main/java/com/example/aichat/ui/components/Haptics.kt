package com.example.aichat.ui.components

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.runtime.compositionLocalOf

/**
 * Vibration for taps and for the typing effect. Callers check their own setting first
 * (tapHaptics / typeHaptics). No vibrator on the device means silent no-op.
 */
class AppHaptics(context: Context) {
    private val vibrator: Vibrator? =
        context.getSystemService(Vibrator::class.java)?.takeIf { it.hasVibrator() }
    private var lastTapMs = 0L
    private var lastTypeMs = 0L

    /** Short click for a tap. Taps closer than TAP_MIN_GAP_MS count as one (no double buzz). */
    fun tap() {
        val now = SystemClock.uptimeMillis()
        if (now - lastTapMs < TAP_MIN_GAP_MS) return
        lastTapMs = now
        pulse(TAP_MS)
    }

    /** One weak tick while the answer is typed. At most one tick per TYPE_MIN_GAP_MS. */
    fun typeTick() {
        val now = SystemClock.uptimeMillis()
        if (now - lastTypeMs < TYPE_MIN_GAP_MS) return
        lastTypeMs = now
        pulse(TYPE_MS)
    }

    private fun pulse(ms: Long) {
        val v = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(ms)
        }
    }

    companion object {
        const val TAP_MS = 12L
        const val TAP_MIN_GAP_MS = 80L
        const val TYPE_MS = 8L
        const val TYPE_MIN_GAP_MS = 50L
    }
}

/** Tap feedback used by springClickable. MainActivity provides it: a no-op when the setting is off. */
val LocalTapHaptic = compositionLocalOf<() -> Unit> { {} }
