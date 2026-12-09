package com.encrypteddns.app.ui.privatedns

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/** Small reachability probes behind the Private DNS connection overview. */
object PrivateDnsHealthChecker {

    suspend fun tcpConnect(
        host: String,
        port: Int,
        timeoutMs: Int = 3_500
    ): Long? = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        var socket: Socket? = null
        try {
            socket = Socket()
            com.encrypteddns.app.service.AdBlockVpnService.socketProtector?.invoke(socket)
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    /** System resolution can block without honouring coroutine cancellation, so run it on a thread with a deadline. */
    suspend fun resolve(host: String, timeoutMs: Long = 3_500): Long? = withContext(Dispatchers.IO) {
        val executor = Executors.newSingleThreadExecutor()
        val started = System.nanoTime()
        try {
            val future = executor.submit(Callable { InetAddress.getAllByName(host) })
            future.get(timeoutMs, TimeUnit.MILLISECONDS)
            ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
        } catch (_: Throwable) {
            null
        } finally {
            executor.shutdownNow()
        }
    }
}
