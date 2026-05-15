package io.github.ruamdev.irremote.feature.remote

import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.ViewMode

data class RemoteState(
    val brand: Brand,
    val viewMode: ViewMode = ViewMode.DPAD
)
