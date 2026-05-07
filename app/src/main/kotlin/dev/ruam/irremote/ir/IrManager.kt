package dev.ruam.irremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.os.Build

/**
 * Wrapper around Android's [ConsumerIrManager] that provides a safe, Result-based API
 * for IR transmission. All public functions are safe to call on devices without an
 * IR blaster — they return false or failure Results instead of throwing exceptions.
 *
 * @param context Application context (not Activity context, to avoid memory leaks).
 */
class IrManager(context: Context) {

    private val consumerIrManager: ConsumerIrManager? =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    /**
     * Returns true if the device has a functional IR blaster.
     * Always returns false on emulators and devices without IR hardware.
     */
    fun hasIrEmitter(): Boolean =
        consumerIrManager?.hasIrEmitter() == true

    /**
     * Transmits an IR signal with the given frequency and on/off pattern.
     *
     * The [pattern] array must contain an even number of elements representing
     * alternating "on" and "off" durations in microseconds.
     *
     * @param frequency Carrier frequency in Hz (typically 38000).
     * @param pattern   Alternating on/off durations in microseconds.
     * @return [Result.success] on transmission, [Result.failure] if IR is unavailable
     *         or an error occurs.
     */
    fun transmit(frequency: Int, pattern: IntArray): Result<Unit> {
        val manager = consumerIrManager
            ?: return Result.failure(IllegalStateException("IR blaster not available on this device"))

        if (!manager.hasIrEmitter()) {
            return Result.failure(IllegalStateException("IR emitter not present"))
        }

        return try {
            manager.transmit(frequency, pattern)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Returns the carrier frequency ranges supported by the device's IR emitter,
     * or null if IR is unavailable.
     *
     * Useful for validating that a given IR code's frequency is supported.
     */
    fun getCarrierFrequencies(): Array<ConsumerIrManager.CarrierFrequencyRange>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return null
        return consumerIrManager?.carrierFrequencies
    }
}
