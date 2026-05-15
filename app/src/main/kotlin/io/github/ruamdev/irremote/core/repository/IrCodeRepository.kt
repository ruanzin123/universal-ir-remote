package io.github.ruamdev.irremote.core.repository

import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.IrCommand

/**
 * Implementações devem ser thread-safe.
 * [JsonIrCodeRepository] usa [ConcurrentHashMap] para garantir isso.
 *
 * Suporte a multi-set: cada marca pode ter múltiplos conjuntos de códigos
 * (samsung.json = set 0, samsung_1.json = set 1, …).
 * O usuário confirma qual set funciona no IrTestActivity; o índice confirmado
 * é salvo em [io.github.ruamdev.irremote.core.prefs.AppPreferences.setCodeSetIndex].
 */
interface IrCodeRepository {
    fun getCommands(brand: Brand, setIndex: Int = 0): Map<CommandKey, IrCommand>
    fun getCommand(brand: Brand, key: CommandKey, setIndex: Int = 0): IrCommand?
    fun getSupportedBrands(): List<Brand>

    /**
     * Retorna quantos conjuntos existem para a marca.
     * brand.json = set 0; brand_1.json = set 1, etc.
     * Retorna 0 se nenhum arquivo existir para a marca.
     */
    fun getCodeSetCount(brand: Brand): Int
}
