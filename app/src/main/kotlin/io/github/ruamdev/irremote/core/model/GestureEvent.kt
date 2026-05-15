package io.github.ruamdev.irremote.core.model

sealed class GestureEvent {
    /**
     * Toque curto sem deslocamento — mapeado para CommandKey.OK.
     */
    object Tap : GestureEvent()

    /**
     * @param velocity px/ms — reservado para intensidade do indicador visual.
     */
    data class Drag(
        val direction: CommandKey,
        val velocity: Float,
        val intervalMs: Long
    ) : GestureEvent()

    object Release : GestureEvent()
}
