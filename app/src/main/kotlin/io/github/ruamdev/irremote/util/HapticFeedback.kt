package io.github.ruamdev.irremote.util

import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Provides haptic feedback for IR button presses.
 *
 * Uses [View.performHapticFeedback] with [HapticFeedbackConstants.KEYBOARD_TAP]
 * — light (~10ms), no Vibrator API needed, respects system haptic settings.
 */
object HapticFeedback {

    fun performClick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}
