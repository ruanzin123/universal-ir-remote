package dev.ruam.irremote.ir

/**
 * Represents a single IR command to be transmitted via the device's IR blaster.
 *
 * Note: [IntArray] does not generate structural equals/hashCode in Kotlin data classes.
 * We override them manually to ensure two IrCode instances with identical patterns
 * are considered equal (important for deduplication and testing).
 *
 * @property function  Human-readable function name (e.g., "power", "vol_up", "netflix").
 * @property frequency Carrier frequency in Hz (e.g., 38000 for NEC/RC5).
 * @property pattern   Alternating on/off durations in microseconds.
 * @property protocol  IR protocol name (e.g., "NEC", "RC5", "RC6", "Sony SIRC").
 */
data class IrCode(
    val function: String,
    val frequency: Int,
    val pattern: IntArray,
    val protocol: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is IrCode) return false
        return function == other.function &&
            frequency == other.frequency &&
            pattern.contentEquals(other.pattern) &&
            protocol == other.protocol
    }

    override fun hashCode(): Int {
        var result = function.hashCode()
        result = 31 * result + frequency
        result = 31 * result + pattern.contentHashCode()
        result = 31 * result + protocol.hashCode()
        return result
    }
}
