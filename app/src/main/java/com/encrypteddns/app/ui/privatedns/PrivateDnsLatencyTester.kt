package com.encrypteddns.app.ui.privatedns

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Measures how long a real DNS-over-TLS handshake takes for a hostname.
 *
 * This is the same port (853) and the same TLS layer Android's Private DNS and
 * the app's own DoT tunnel use, so the number reflects usable resolver latency
 * rather than a plain ICMP ping.
 */
object PrivateDnsLatencyTester {

    const val PORT = 853
    const val DEFAULT_TIMEOUT_MS = 3_500
    const val MAX_CONCURRENCY = 6

    /** Only one bulk sweep (speed test or AutoFix scan) runs at a time. */
    private val bulkGate = Mutex()

    suspend fun measure(
        host: String,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS
    ): Long? = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        var socket: SSLSocket? = null
        try {
            socket = SSLSocketFactory.getDefault().createSocket() as SSLSocket
            // Keep the probe outside our own VPN tunnel, otherwise a full-tunnel
            // session would loop the test back into itself.
            com.encrypteddns.app.service.AdBlockVpnService.socketProtector?.invoke(socket)
            socket.soTimeout = timeoutMs
            socket.connect(InetSocketAddress(host, PORT), timeoutMs)
            socket.sslParameters = socket.sslParameters.apply {
                serverNames = listOf(SNIHostName(host))
            }
            socket.startHandshake()
            ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { socket?.close() }
        }
    }

    /** Runs [hosts] through a small concurrency window and reports each result. */
    suspend fun measureAll(
        hosts: List<String>,
        timeoutMs: Int = DEFAULT_TIMEOUT_MS,
        concurrency: Int = MAX_CONCURRENCY,
        onResult: suspend (host: String, latencyMs: Long?) -> Unit
    ) = bulkGate.withLock {
        withContext(Dispatchers.IO) {
            val gate = Semaphore(concurrency.coerceAtLeast(1))
            coroutineScope {
                hosts.forEach { host ->
                    launch {
                        val result = gate.withPermit { measure(host, timeoutMs) }
                        onResult(host, result)
                    }
                }
            }
        }
    }
}
