package dev.ruam.irremote.util

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View

/**
 * Provides haptic feedback for IR button presses.
 *
 * Stage 0: stub — implementation arrives in Stage 1.
 * Final implementation: 50ms vibration via [VibrationEffect.createOneShot] (API 26+)
 * with [Vibrator.vibrate(long)] fallback for API 21-25.
 */
object HapticFeedback {

    /**
     * Triggers a short haptic click feedback (50ms).
     * Safe to call on any API level >= 21.
     */
    fun performClick(view: View) {
        // TODO Stage 1: implement vibration via Vibrator service
        // val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        // if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        //     vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        // } else {
        //     @Suppress("DEPRECATION")
        //     vibrator.vibrate(50)
        // }
    }
}
