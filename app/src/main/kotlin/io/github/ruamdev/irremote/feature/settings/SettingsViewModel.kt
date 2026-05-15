package io.github.ruamdev.irremote.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.ruamdev.irremote.core.model.AppLanguage
import io.github.ruamdev.irremote.core.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel(private val prefs: AppPreferences) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsState(
            currentLanguage = prefs.language,
            touchpadSensitivity = prefs.touchpadSensitivity
        )
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
        // AppCompatDelegate recria Activities automaticamente — sem FLAG_ACTIVITY_CLEAR_TASK
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.code)
        )
        _state.update { it.copy(currentLanguage = language) }
    }

    fun setSensitivity(value: Float) {
        prefs.touchpadSensitivity = value
        _state.update { it.copy(touchpadSensitivity = value) }
    }

    class Factory(private val prefs: AppPreferences) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(prefs) as T
    }
}
