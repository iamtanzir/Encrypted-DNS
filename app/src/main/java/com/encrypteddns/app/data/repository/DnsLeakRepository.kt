package com.encrypteddns.app.data.repository

import com.encrypteddns.app.data.datastore.AppPreferences
import com.encrypteddns.app.data.entities.DnsProtocol
import com.encrypteddns.app.data.remote.dnsleak.DnsLeakAnalyzeResponse
import com.encrypteddns.app.data.remote.dnsleak.DnsLeakClientInfo
import com.encrypteddns.app.data.remote.dnsleak.DnsLeakDetectedResolver
import com.encrypteddns.app.data.remote.dnsleak.DnsLeakResolverItem
import com.encrypteddns.app.service.AdBlockVpnService
import com.encrypteddns.app.service.RootProxyService
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.ByteArrayContent
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import kotlin.random.Random

interface DnsLeakRepository {
    suspend fun runLeakTest(onProgress: (String) -> Unit): Result<DnsLeakAnalyzeResponse>
}

/**
 * Local DNS leak check.
 *
 * The test verifies that (a) the local tunnel / root proxy is actually running and
 * (b) the encrypted resolver the user selected answers queries. When the tunnel is
 * active, all DNS traffic is handled inside it, so the only resolver that can be
 * observed is the configured one. When it is not active, Android falls back to the
 * network-provided resolver, which is a leak by definition.
 *
 * No session server or WebSocket is involved; only a public IP-info lookup is made
 * to display the client network.
 */
class DnsLeakRepositoryImpl(
    private val client: HttpClient,
    private val appPrefs: AppPreferences,
) : DnsLeakRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    companion object {
        private const val CLIENT_INFO_URL = "https://ipinfo.io/json"
        private val DNS_MESSAGE_CONTENT_TYPE = ContentType("application", "dns-message")
        private const val PROBE_DOMAIN = "example.com"
    }

    override suspend fun runLeakTest(onProgress: (String) -> Unit): Result<DnsLeakAnalyzeResponse> =
        runCatching {
            onProgress("init")
            val isTunnelActive = AdBlockVpnService.isRunning || RootProxyService.isRunning
            val dnsProtocol = appPrefs.dnsProtocol.first()
            val dohUrl = appPrefs.dohUrl.first().trim()
            val upstreamDns = appPrefs.upstreamDns.first().trim()

            onProgress("probing")
            val adapter = AdBlockVpnService.activeTunnelAdapter
                ?: RootProxyService.activeTunnelAdapter
            val probeSucceeded = runCatching {
                if (adapter != null) {
                    adapter.lookupIP(PROBE_DOMAIN)
                } else {
                    resolveProbeDomain(
                        domain = PROBE_DOMAIN,
                        isTunnelActive = isTunnelActive,
                        dnsProtocol = dnsProtocol,
                        dohUrl = dohUrl,
                        upstreamDns = upstreamDns
                    )
                }
            }.onFailure {
                Timber.w(it, "DNS leak probe failed")
            }.isSuccess

            onProgress("analyzing")
            val clientInfo = runCatching { fetchClientInfo() }.getOrNull()
            val resolverLabel = describeResolver(dnsProtocol, dohUrl, upstreamDns)
            val probedResolvers = mutableListOf<DnsLeakDetectedResolver>()
            if (resolverLabel.isNotBlank()) {
                probedResolvers += DnsLeakDetectedResolver(
                    ip = resolverLabel,
                    org = describeResolverOrg(dnsProtocol),
                    country = clientInfo?.country,
                    clientSubnet = null
                )
            }

            val leaked = !isTunnelActive
            val message = when {
                !isTunnelActive ->
                    "Protection is off. Android is using the DNS resolver supplied by your " +
                        "network or carrier, so queries are not encrypted."
                !probeSucceeded ->
                    "Protection is on, but the selected encrypted resolver did not answer " +
                        "the probe query. Check the DNS provider settings or your connection."
                else ->
                    "Protection is on. DNS queries are resolved inside the encrypted tunnel " +
                        "via $resolverLabel."
            }

            DnsLeakAnalyzeResponse(
                status = "success",
                verdict = if (leaked) "leaked" else "secure",
                isLeak = leaked,
                hasEcsLeak = false,
                message = message,
                client = clientInfo,
                resolvers = probedResolvers,
                detectedResolverCount = probedResolvers.size,
                testedAt = utcTimestamp()
            )
        }.onFailure {
            Timber.e(it, "DNS leak test execution failed")
        }

    private suspend fun fetchClientInfo(): DnsLeakClientInfo? = withContext(Dispatchers.IO) {
        val body = client.get(CLIENT_INFO_URL) { header(HttpHeaders.Accept, "application/json") }
            .bodyAsText()
        val obj = json.parseToJsonElement(body).jsonObject
        val org = obj["org"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val asn = Regex("""AS(\d+)""").find(org)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val loc = obj["loc"]?.jsonPrimitive?.contentOrNull
        DnsLeakClientInfo(
            ip = obj["ip"]?.jsonPrimitive?.contentOrNull,
            country = obj["country"]?.jsonPrimitive?.contentOrNull,
            city = obj["city"]?.jsonPrimitive?.contentOrNull,
            region = obj["region"]?.jsonPrimitive?.contentOrNull,
            asn = asn,
            asOrg = org.substringAfter(' ').ifBlank { org },
            postalCode = obj["postal"]?.jsonPrimitive?.contentOrNull,
            latitude = loc?.substringBefore(',')?.trim(),
            longitude = loc?.substringAfter(',')?.trim()
        )
    }

    private fun describeResolver(dnsProtocol: DnsProtocol, dohUrl: String, upstreamDns: String): String {
        val host = when (dnsProtocol) {
            DnsProtocol.DOH, DnsProtocol.DOH3, DnsProtocol.ODOH ->
                dohUrl.removePrefix("https://").removePrefix("http://").substringBefore('/')
            DnsProtocol.DOT ->
                upstreamDns.removePrefix("tls://").substringBefore('/')
            DnsProtocol.DOQ ->
                (dohUrl.removePrefix("https://").substringBefore('/'))
                    .ifBlank { upstreamDns.removePrefix("quic://").substringBefore('/') }
            DnsProtocol.PLAIN ->
                upstreamDns.ifBlank { "System DNS" }
        }
        return host.ifBlank { "System DNS" }
    }

    private fun describeResolverOrg(dnsProtocol: DnsProtocol): String = when (dnsProtocol) {
        DnsProtocol.DOH, DnsProtocol.DOH3, DnsProtocol.ODOH -> "DNS-over-HTTPS"
        DnsProtocol.DOT -> "DNS-over-TLS"
        DnsProtocol.DOQ -> "DNS-over-QUIC"
        DnsProtocol.PLAIN -> "Plain DNS"
    }

    private fun utcTimestamp(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())

    private suspend fun resolveProbeDomain(
        domain: String,
        isTunnelActive: Boolean,
        dnsProtocol: DnsProtocol,
        dohUrl: String,
        upstreamDns: String,
    ) {
        if (!isTunnelActive && dnsProtocol == DnsProtocol.PLAIN && upstreamDns.isBlank()) {
            InetAddress.getAllByName(domain)
            return
        }

        when (dnsProtocol) {
            DnsProtocol.DOH, DnsProtocol.DOH3, DnsProtocol.ODOH -> {
                if (dohUrl.isNotBlank()) queryViaDoh(dohUrl, domain) else InetAddress.getAllByName(domain)
            }
            DnsProtocol.DOT -> {
                if (upstreamDns.isNotBlank()) queryViaDot(upstreamDns, domain) else InetAddress.getAllByName(domain)
            }
            DnsProtocol.DOQ -> {
                when {
                    dohUrl.isNotBlank() -> queryViaDoh(dohUrl, domain)
                    upstreamDns.isNotBlank() -> queryViaDot(upstreamDns, domain)
                    else -> InetAddress.getAllByName(domain)
                }
            }
            DnsProtocol.PLAIN -> {
                val isSystemDefault = upstreamDns.isBlank() ||
                    upstreamDns == "0.0.0.0" ||
                    upstreamDns.equals("system", ignoreCase = true)
                if (!isSystemDefault) queryViaUdp(upstreamDns, domain) else InetAddress.getAllByName(domain)
            }
        }
    }

    private suspend fun queryViaDoh(url: String, domain: String) {
        val packet = buildDnsQueryPacket(domain)
        client.post(url) {
            header(HttpHeaders.Accept, DNS_MESSAGE_CONTENT_TYPE.toString())
            setBody(ByteArrayContent(packet, DNS_MESSAGE_CONTENT_TYPE))
        }
    }

    private fun queryViaUdp(server: String, domain: String) {
        val (host, port) = parseHostAndPort(server, defaultPort = 53)
        val packetBytes = buildDnsQueryPacket(domain)
        DatagramSocket().use { socket ->
            socket.soTimeout = 3000
            val address = InetAddress.getByName(host)
            val request = DatagramPacket(packetBytes, packetBytes.size, address, port)
            socket.send(request)
            val buffer = ByteArray(1500)
            val response = DatagramPacket(buffer, buffer.size)
            socket.receive(response)
        }
    }

    private fun queryViaDot(server: String, domain: String) {
        val (host, port) = parseHostAndPort(
            server.removePrefix("tls://").removePrefix("quic://"),
            defaultPort = 853
        )
        val packetBytes = buildDnsQueryPacket(domain)
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        (factory.createSocket() as SSLSocket).use { socket ->
            socket.soTimeout = 3500
            socket.connect(InetSocketAddress(host, port), 3500)
            socket.startHandshake()
            val out = DataOutputStream(socket.outputStream)
            out.writeShort(packetBytes.size)
            out.write(packetBytes)
            out.flush()
            val input = DataInputStream(socket.inputStream)
            val responseLen = input.readUnsignedShort()
            if (responseLen > 0) {
                val buf = ByteArray(responseLen.coerceAtMost(4096))
                input.readFully(buf)
            }
        }
    }

    private fun parseHostAndPort(raw: String, defaultPort: Int): Pair<String, Int> {
        val cleaned = raw.trim().substringBefore('/')
        if (cleaned.startsWith("[")) {
            val endBracket = cleaned.indexOf(']')
            if (endBracket != -1) {
                val host = cleaned.substring(1, endBracket)
                val port = cleaned.substring(endBracket + 1)
                    .removePrefix(":")
                    .toIntOrNull() ?: defaultPort
                return host to port
            }
        }
        val colonCount = cleaned.count { it == ':' }
        return if (colonCount == 1) {
            val host = cleaned.substringBefore(':')
            val port = cleaned.substringAfter(':').toIntOrNull() ?: defaultPort
            host to port
        } else {
            cleaned to defaultPort
        }
    }

    private fun buildDnsQueryPacket(domain: String, qType: Int = 1): ByteArray {
        val out = ByteArrayOutputStream(64)
        val txId = Random.nextInt(0, 0xFFFF)
        out.write((txId shr 8) and 0xFF)
        out.write(txId and 0xFF)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00); out.write(0x01)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)
        out.write(0x00); out.write(0x00)

        for (label in domain.trimEnd('.').split('.')) {
            val bytes = label.toByteArray(Charsets.UTF_8)
            if (bytes.isEmpty() || bytes.size > 63) continue
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)
        out.write((qType shr 8) and 0xFF)
        out.write(qType and 0xFF)
        out.write(0x00)
        out.write(0x01)
        return out.toByteArray()
    }
}
