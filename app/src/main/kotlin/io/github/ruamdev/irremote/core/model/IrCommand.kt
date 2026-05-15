package io.github.ruamdev.irremote.core.model

/**
 * List<Int> (não IntArray) garante equals/hashCode estrutural correto em data class.
 * Converter com toIntArray() apenas no momento de transmitir via ConsumerIrManager.
 */
data class IrCommand(
    val key: CommandKey,
    val frequency: Int,
    val pattern: List<Int>
)
