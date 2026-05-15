package io.github.ruamdev.irremote.feature.touchpad

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.GestureEvent
import io.github.ruamdev.irremote.core.model.RawTouch
import io.github.ruamdev.irremote.core.model.TouchpadMode
import io.github.ruamdev.irremote.core.prefs.AppPreferences
import io.github.ruamdev.irremote.feature.touchpad.dispatcher.IrCommandDispatcher
import io.github.ruamdev.irremote.feature.touchpad.gesture.GestureCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TouchpadViewModel(
    private val dispatcher: IrCommandDispatcher,
    private val prefs:      AppPreferences,
    private val density:    Float   // injetado pelo Fragment — density da tela
) : ViewModel() {

    private val _state = MutableStateFlow(TouchpadState(sensitivity = prefs.touchpadSensitivity))
    val state: StateFlow<TouchpadState> = _state.asStateFlow()

    // GestureCalculator é propriedade interna — nenhum consumidor externo segura referência
    private var calculator = buildCalculator()

    fun onTouch(touch: RawTouch) {
        val event: GestureEvent? = when (touch) {
            is RawTouch.Down -> { calculator.onDown(touch.x, touch.y, touch.timeMs); null }
            is RawTouch.Move -> calculator.onMove(touch.x, touch.y, touch.timeMs)
            is RawTouch.Up   -> calculator.onUp(touch.x, touch.y, touch.timeMs)
        }
        event?.let(::handleGesture)
    }

    fun onButtonTap(key: CommandKey) = dispatcher.sendOnce(key)

    fun setMode(mode: TouchpadMode) {
        _state.update { it.copy(mode = mode) }
        calculator = buildCalculator()  // recria com novo modo
    }

    override fun onCleared() = dispatcher.stop()

    private fun handleGesture(event: GestureEvent) {
        Log.d("TOUCHPAD_DEBUG", "TouchpadViewModel.handleGesture event=${event::class.simpleName} detail=$event")
        when (event) {
            is GestureEvent.Tap  -> {
                dispatcher.sendOnce(CommandKey.OK)
                _state.update { it.copy(isDispatching = false) }
            }
            is GestureEvent.Drag -> {
                dispatcher.start(event.direction, event.intervalMs)
                _state.update { it.copy(isDispatching = true) }
            }
            GestureEvent.Release -> {
                dispatcher.stop()
                _state.update { it.copy(isDispatching = false) }
            }
        }
    }

    private fun buildCalculator() = GestureCalculator(
        sensitivity      = _state.value.sensitivity,
        mode             = _state.value.mode,
        deadZonePx       = GestureCalculator.DEAD_ZONE_DP        * density,
        tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
    )

    class Factory(
        private val dispatcher: IrCommandDispatcher,
        private val prefs:      AppPreferences,
        private val density:    Float
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TouchpadViewModel(dispatcher, prefs, density) as T
    }
}
