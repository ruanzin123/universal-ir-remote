package io.github.ruamdev.irremote.feature.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.ruamdev.irremote.core.ir.IrTransport
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.ViewMode
import io.github.ruamdev.irremote.core.prefs.AppPreferences
import io.github.ruamdev.irremote.core.repository.IrCodeRepository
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
