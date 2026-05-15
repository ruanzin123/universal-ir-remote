package io.github.ruamdev.irremote.core.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import io.github.ruamdev.irremote.core.model.IrCommand

class ConsumerIrTransport(context: Context) : IrTransport {

    companion object {
        private const val TAG = "ConsumerIrTransport"
    }

    private val manager =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    override fun isAvailable(): Boolean = manager?.hasIrEmitter() == true

    override fun send(command: IrCommand) {
        if (!isAvailable()) return
        val arr = command.pattern.toIntArray()
        Log.d(TAG, "send key=${command.key} freq=${command.frequency} len=${arr.size}")
        try {
            manager?.transmit(command.frequency, arr)
        } catch (e: Exception) {
            // Erro de hardware — não propaga; UI não deve travar por falha IR
            Log.e(TAG, "transmit error: ${e.message}")
        }
    }

    override fun supports(frequency: Int): Boolean =
        manager?.carrierFrequencies
            ?.any { frequency in it.minFrequency..it.maxFrequency } == true
}
