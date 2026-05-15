package io.github.ruamdev.irremote.feature.touchpad.dispatcher

import android.util.Log
import io.github.ruamdev.irremote.core.ir.IrTransport
import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mutex + cancelAndJoin previne race condition quando o usuário muda
 * de direção rapidamente: o job anterior sempre termina antes do novo iniciar.
 */
class ThrottledIrDispatcher(
    private val transport:  IrTransport,
    private val repository: IrCodeRepository,
    private val brand:      Brand,
    private val scope:      CoroutineScope
) : IrCommandDispatcher {

    private val mutex = Mutex()
    private var job: Job? = null

    override fun start(key: CommandKey, intervalMs: Long) {
        scope.launch {
            mutex.withLock {
                job?.cancelAndJoin()
                job = scope.launch {
                    while (isActive) {
                        dispatch(key)
                        delay(intervalMs)
                    }
                }
            }
        }
    }

    override fun stop() {
        scope.launch {
            mutex.withLock {
                job?.cancelAndJoin()
                job = null
            }
        }
    }

    override fun sendOnce(key: CommandKey) {
        scope.launch { dispatch(key) }
    }

    private fun dispatch(key: CommandKey) {
        val command = repository.getCommand(brand, key)
        Log.d("TOUCHPAD_DEBUG", "ThrottledIrDispatcher.dispatch key=$key brand=$brand command=${if (command != null) "FOUND(freq=${command.frequency})" else "NULL — not in repository"}")
        if (command == null) return
        val supported = transport.supports(command.frequency)
        Log.d("TOUCHPAD_DEBUG", "ThrottledIrDispatcher.dispatch transport.supports=${supported}")
        if (!supported) return
        transport.send(command)
    }
}
