package dev.ruam.irremote.feature.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.ViewMode
import dev.ruam.irremote.core.prefs.AppPreferences
import dev.ruam.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RemoteViewModel(
    private val transport: IrTransport,
    private val repository: IrCodeRepository,
    private val prefs: AppPreferences,
    brand: Brand
) : ViewModel() {

    private val _state = MutableStateFlow(RemoteState(brand = brand, viewMode = prefs.lastViewMode))
    val state: StateFlow<RemoteState> = _state.asStateFlow()

    fun sendCommand(key: CommandKey) {
        val brand = _state.value.brand
        val setIndex = prefs.getCodeSetIndex(brand)
        val command = repository.getCommand(brand, key, setIndex) ?: return
        if (!transport.supports(command.frequency)) return
        transport.send(command)
    }

    fun toggleViewMode() {
        val next = if (_state.value.viewMode == ViewMode.DPAD) ViewMode.TOUCHPAD else ViewMode.DPAD
        prefs.lastViewMode = next
        _state.update { it.copy(viewMode = next) }
    }

    class Factory(
        private val transport: IrTransport,
        private val repository: IrCodeRepository,
        private val prefs: AppPreferences,
        private val brand: Brand
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RemoteViewModel(transport, repository, prefs, brand) as T
    }
}
