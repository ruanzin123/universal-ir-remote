package io.github.ruamdev.irremote.core.prefs

import io.github.ruamdev.irremote.core.model.AppLanguage
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.ViewMode

interface AppPreferences {
    var selectedBrand: Brand?
    var language: AppLanguage
    /**
     * Configurável na SettingsActivity (Stage 9).
     * Consumido pelo TouchpadFragment (Stage 10).
     */
    var touchpadSensitivity: Float
    var lastViewMode: ViewMode

    /** Índice do conjunto de códigos IR que o usuário confirmou no IrTestActivity. */
    fun getCodeSetIndex(brand: Brand): Int
    fun setCodeSetIndex(brand: Brand, index: Int)

    /** True se o usuário já confirmou que este conjunto de códigos funciona para a marca. */
    fun isConfirmed(brand: Brand): Boolean
    fun setConfirmed(brand: Brand)
}
