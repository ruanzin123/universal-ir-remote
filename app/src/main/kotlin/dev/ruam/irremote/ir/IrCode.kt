package dev.ruam.irremote.ir

/**
 * Representa um único comando IR a ser transmitido pelo IR blaster do dispositivo.
 *
 * Nota: [IntArray] não gera equals/hashCode estrutural em data classes Kotlin.
 * Sobrescrevemos manualmente para garantir que dois IrCode com padrões idênticos
 * sejam considerados iguais (importante para deduplicação e cache).
 *
 * @property brand     Identificador da marca (ex: "samsung", "lg"). Corresponde ao nome do arquivo JSON.
 * @property function  Nome legível da função (ex: "power", "vol_up", "netflix").
 * @property frequency Frequência portadora em Hz (ex: 38000 para NEC/RC5).
 * @property pattern   Durações alternadas ligado/desligado em microssegundos.
 */
data class IrCode(
    val brand: String,
    val function: String,
    val frequency: Int,
    val pattern: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is IrCode) return false
        return brand == other.brand &&
            function == other.function &&
            frequency == other.frequency &&
            pattern.contentEquals(other.pattern)
    }

    override fun hashCode(): Int {
        var result = brand.hashCode()
        result = 31 * result + function.hashCode()
        result = 31 * result + frequency
        result = 31 * result + pattern.contentHashCode()
        return result
    }
}
