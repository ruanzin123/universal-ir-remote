package io.github.ruamdev.irremote.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View

/**
 * Provides haptic feedback for IR button presses.
 *
 * Triggers a 50ms vibration on every IR button touch.
 * Uses [VibrationEffect.createOneShot] on API 26+ and falls back to
 * the deprecated [Vibrator.vibrate] on API 21-25.
 *
 * Requires android.permission.VIBRATE in AndroidManifest.xml.
 */
object HapticFeedback {

    /**
     * Triggers a short 50ms haptic click. Safe to call on any API level >= 21.
     * Fails silently if the Vibrator service is unavailable.
     */
    fun performClick(view: View) {
        val vibrator = view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(
                VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(50)
        }
    }
}
