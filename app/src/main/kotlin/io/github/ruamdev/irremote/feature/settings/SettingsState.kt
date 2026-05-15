package io.github.ruamdev.irremote.feature.settings

import io.github.ruamdev.irremote.core.model.AppLanguage

data class SettingsState(
    val currentLanguage: AppLanguage,
    val touchpadSensitivity: Float,
    val availableLanguages: List<AppLanguage> = AppLanguage.entries
)
