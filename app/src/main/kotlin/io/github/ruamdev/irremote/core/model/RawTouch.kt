package io.github.ruamdev.irremote.core.model

/** Emitido pela TouchpadView. Nenhuma lógica de negócio — dados brutos de toque. */
sealed class RawTouch {
    data class Down(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Move(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Up(val x: Float, val y: Float, val timeMs: Long)   : RawTouch()
}
