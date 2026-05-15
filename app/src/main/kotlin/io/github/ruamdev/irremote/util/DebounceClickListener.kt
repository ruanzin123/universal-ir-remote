package io.github.ruamdev.irremote.util

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View

/**
 * Touch listener that prevents double-firing of IR commands.
 *
 * Rules (non-negotiable for ADHD-first design):
 * - Fires ONLY on [MotionEvent.ACTION_DOWN], never on ACTION_UP.
 * - Enforces a [debounceMs] cooldown between consecutive triggers.
 * - Blocks concurrent transmissions via [isTransmitting] flag.
 * - Provides visual feedback: button alpha 0.5 → 1.0 over [debounceMs].
 *
 * Usage:
 * ```kotlin
 * btnPower.setOnTouchListener(DebounceClickListener { viewModel.sendPower() })
 * ```
 *
 * @param debounceMs Minimum milliseconds between two consecutive triggers. Default: 200ms.
 * @param action     The action to execute on valid press (runs on main thread).
 */
class DebounceClickListener(
    private val debounceMs: Long = 200L,
    private val action: () -> Unit
) : View.OnTouchListener {

    private var lastTouchTime = 0L
    private var isTransmitting = false

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return false

        val now = SystemClock.elapsedRealtime()
        if (isTransmitting || (now - lastTouchTime) < debounceMs) return true

        lastTouchTime = now
        isTransmitting = true
        v.performClick()

        // Feedback visual: escurece o botão enquanto transmite
        v.alpha = 0.5f

        try {
            action.invoke()
        } finally {
            // Garante reset mesmo se action lançar exceção
            v.postDelayed({
                v.alpha = 1.0f
                isTransmitting = false
            }, debounceMs)
        }

        return true
    }
}
