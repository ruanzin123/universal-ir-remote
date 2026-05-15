package io.github.ruamdev.irremote.feature.touchpad.dispatcher

import io.github.ruamdev.irremote.core.model.CommandKey

/**
 * Contrato de disparo periódico de comandos IR.
 * - [start] é idempotente: nova chamada substitui a anterior (cancelAndJoin).
 * - [stop] é seguro sem disparo ativo.
 * Thread-safe obrigatório — implementações devem garantir isso.
 */
interface IrCommandDispatcher {
    fun start(key: CommandKey, intervalMs: Long)
    fun stop()
    fun sendOnce(key: CommandKey)
}
