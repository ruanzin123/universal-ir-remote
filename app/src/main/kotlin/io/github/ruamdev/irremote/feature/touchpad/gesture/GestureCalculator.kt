package io.github.ruamdev.irremote.feature.touchpad.gesture

import android.util.Log
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.GestureEvent
import io.github.ruamdev.irremote.core.model.TouchpadMode

/**
 * Lógica pura de interpretação de gestos — zero dependências Android.
 * Totalmente testável em unit tests sem device ou Robolectric.
 *
 * Dead zones e tap distance injetados em px pelo Fragment (dp * density),
 * preservando testabilidade sem depender de Resources.
 *
 * Usa event.eventTime (monotônico) — nunca System.currentTimeMillis().
 */
class GestureCalculator(
    private val sensitivity: Float,
    private val mode: TouchpadMode,
    private val deadZonePx: Float,
    private val tapMaxDistancePx: Float
) {
    companion object {
        const val DEAD_ZONE_DP        = 4f
        const val TAP_MAX_DISTANCE_DP = 6f
        const val TAP_MAX_DURATION_MS = 250L
    }

    private var startX       = 0f; private var startY       = 0f; private var startTime    = 0L
    private var lastX        = 0f; private var lastY        = 0f; private var lastMoveTime = 0L

    fun onDown(x: Float, y: Float, timeMs: Long) {
        startX = x; startY = y; startTime = timeMs
        lastX  = x; lastY  = y; lastMoveTime = timeMs
    }

    fun onMove(x: Float, y: Float, timeMs: Long): GestureEvent.Drag? {
        val dx = x - lastX
        val dy = y - lastY
        val dt = (timeMs - lastMoveTime).coerceAtLeast(1L)
        lastX = x; lastY = y; lastMoveTime = timeMs

        val dist = distance(dx, dy)
        Log.d("TOUCHPAD_DEBUG", "GestureCalculator.onMove dist=$dist deadZonePx=$deadZonePx dx=$dx dy=$dy")
        if (dist < deadZonePx) {
            Log.d("TOUCHPAD_DEBUG", "GestureCalculator.onMove -> null (inside dead zone)")
            return null
        }

        val velocityPxPerMs = dist / dt
        Log.d("TOUCHPAD_DEBUG", "GestureCalculator.onMove -> Drag(${dominantDirection(dx,dy)}, interval=${calculateInterval(velocityPxPerMs)}ms)")
        return GestureEvent.Drag(
            direction  = dominantDirection(dx, dy),
            velocity   = velocityPxPerMs,
            intervalMs = calculateInterval(velocityPxPerMs)
        )
    }

    fun onUp(x: Float, y: Float, timeMs: Long): GestureEvent {
        val dist     = distance(x - startX, y - startY)
        val duration = timeMs - startTime
        return if (dist < tapMaxDistancePx && duration < TAP_MAX_DURATION_MS)
            GestureEvent.Tap else GestureEvent.Release
    }

    private fun distance(dx: Float, dy: Float): Float = kotlin.math.hypot(dx, dy)

    private fun dominantDirection(dx: Float, dy: Float): CommandKey =
        if (kotlin.math.abs(dx) >= kotlin.math.abs(dy))
            if (dx > 0) CommandKey.NAV_RIGHT else CommandKey.NAV_LEFT
        else
            if (dy > 0) CommandKey.NAV_DOWN  else CommandKey.NAV_UP

    private fun calculateInterval(velocityPxPerMs: Float): Long {
        val (base, min, factor) = when (mode) {
            TouchpadMode.CURSOR -> Triple(180L, 80L, 4f)
            TouchpadMode.SCROLL -> Triple(100L, 40L, 6f)
        }
        return maxOf(min, (base - velocityPxPerMs * sensitivity * factor).toLong())
    }
}
