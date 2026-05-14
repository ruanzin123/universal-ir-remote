package dev.ruam.irremote.feature.remote

import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.ViewMode

data class RemoteState(
    val brand: Brand,
    val viewMode: ViewMode = ViewMode.DPAD
)
