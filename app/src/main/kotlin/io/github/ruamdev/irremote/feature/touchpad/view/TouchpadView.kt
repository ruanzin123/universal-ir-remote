package io.github.ruamdev.irremote.feature.touchpad.view

import android.content.Context
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import io.github.ruamdev.irremote.core.model.RawTouch

/**
 * View que captura toque e emite [RawTouch] — zero lógica de negócio.
 * Usa event.eventTime (monotônico) — nunca System.currentTimeMillis().
 * Nenhuma importação de feature/ ou core/model/GestureEvent.
 */
class TouchpadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onTouchRaw: ((RawTouch) -> Unit)? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val t = event.eventTime  // monotônico — correto para gestos
        val actionName = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN   -> "DOWN"
            MotionEvent.ACTION_MOVE   -> "MOVE"
            MotionEvent.ACTION_UP     -> "UP"
            MotionEvent.ACTION_CANCEL -> "CANCEL"
            else                      -> "OTHER(${event.actionMasked})"
        }
        Log.d("TOUCHPAD_DEBUG", "TouchpadView.onTouchEvent action=$actionName x=${event.x} y=${event.y}")
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onTouchRaw?.invoke(RawTouch.Down(event.x, event.y, t))
                performClick()
            }
            MotionEvent.ACTION_MOVE   -> onTouchRaw?.invoke(RawTouch.Move(event.x, event.y, t))
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> onTouchRaw?.invoke(RawTouch.Up(event.x, event.y, t))
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
