package com.qiongge.callassistant.ui.components

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants as Haptic
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf

/** Keep feedback tied to gestures or completed work, never recomposition or timer ticks. */
internal enum class Pulse { Tick, Select, Confirm, Warning }

internal class PulseGate {
    private var last: Long? = null
    private var lastWarning: Long? = null

    fun accept(pulse: Pulse, now: Long): Boolean {
        val interval = if (pulse == Pulse.Tick) 65L else 42L
        // A fast local duplicate lookup may finish just after the dial tap.
        if (pulse == Pulse.Warning) {
            if (lastWarning?.let { now - it < 250L } == true) return false
            lastWarning = now
        } else if (last?.let { now - it < interval } == true) return false
        last = now
        return true
    }
}

internal class AppHaptics(private val view: View? = null) {
    var enabled = false
    private val gate = PulseGate()

    fun play(pulse: Pulse = Pulse.Select) {
        val host = view ?: return
        if (!enabled || !host.isAttachedToWindow || !host.isHapticFeedbackEnabled) return
        if (!gate.accept(pulse, SystemClock.uptimeMillis())) return
        val effect = when (pulse) {
            Pulse.Tick -> if (Build.VERSION.SDK_INT >= 34) Haptic.SEGMENT_TICK else Haptic.CLOCK_TICK
            Pulse.Select -> Haptic.KEYBOARD_TAP
            Pulse.Confirm -> if (Build.VERSION.SDK_INT >= 30) Haptic.CONFIRM else Haptic.VIRTUAL_KEY
            Pulse.Warning -> if (Build.VERSION.SDK_INT >= 30) Haptic.REJECT else Haptic.LONG_PRESS
        }
        // No override flags: Android still owns the global touch-feedback preference.
        host.performHapticFeedback(effect)
    }
}

internal val LocalAppHaptics = staticCompositionLocalOf { AppHaptics() }
