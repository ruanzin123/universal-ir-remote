package dev.ruam.irremote.core.ir

import dev.ruam.irremote.core.model.IrCommand

interface IrTransport {
    fun isAvailable(): Boolean
    fun send(command: IrCommand)

    /**
     * Verifica se o hardware suporta a frequência dada.
     * Retorna false também quando [isAvailable] é false — sempre cheque
     * disponibilidade primeiro se precisar diferenciar "sem IR" de "frequência inválida".
     */
    fun supports(frequency: Int): Boolean
}
