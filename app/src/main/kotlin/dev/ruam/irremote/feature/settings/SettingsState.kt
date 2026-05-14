package dev.ruam.irremote.feature.settings

import dev.ruam.irremote.core.model.AppLanguage

data class SettingsState(
    val currentLanguage: AppLanguage,
    val touchpadSensitivity: Float,
    val availableLanguages: List<AppLanguage> = AppLanguage.entries
)
