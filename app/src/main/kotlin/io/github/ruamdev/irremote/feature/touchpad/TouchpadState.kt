package io.github.ruamdev.irremote.feature.touchpad

import io.github.ruamdev.irremote.core.model.TouchpadMode

data class TouchpadState(
    val mode: TouchpadMode     = TouchpadMode.CURSOR,
    val sensitivity: Float     = 1.5f,
    val isDispatching: Boolean = false
)
