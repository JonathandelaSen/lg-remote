package com.jonathandelasen.lgremote.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Emisor de infrarrojos del móvil. Si no tiene, [available] es `false` y no envía nada.
 * Emite en [executor], porque bloquea ~70 ms: por defecto, un hilo propio que se para con [close].
 */
class IrRemote(
    context: Context,
    private val executor: Executor = Executors.newSingleThreadExecutor(),
) {
    private val ir: ConsumerIrManager? = context.getSystemService(ConsumerIrManager::class.java)

    val available: Boolean = ir?.hasIrEmitter() == true

    private val sender = KeySender(
        transmit = { pattern -> ir?.transmit(Nec.CARRIER_HZ, pattern) },
        executor = executor,
        onError = { Log.w(TAG, "No se pudo emitir", it) },
    )

    fun send(key: LgKey, isRepeat: Boolean = false) {
        if (available) sender.send(key, isRepeat)
    }

    fun close() {
        (executor as? ExecutorService)?.shutdown()
    }

    private companion object {
        const val TAG = "IrRemote"
    }
}
