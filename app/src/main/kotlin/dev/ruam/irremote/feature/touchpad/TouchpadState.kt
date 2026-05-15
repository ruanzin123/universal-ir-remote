package dev.ruam.irremote.feature.touchpad

import dev.ruam.irremote.core.model.TouchpadMode

data class TouchpadState(
    val mode: TouchpadMode     = TouchpadMode.CURSOR,
    val sensitivity: Float     = 1.5f,
    val isDispatching: Boolean = false
)
