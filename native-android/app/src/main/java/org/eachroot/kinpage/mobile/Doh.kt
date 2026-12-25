package org.eachroot.kinpage.mobile

import androidx.compose.runtime.Immutable
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocketFactory

internal enum class DohProvider(
    val endpointUrl: String?,
    val bootstrapIps: List<String>,
) {
    Off(null, emptyList()),
    AliDns("https://dns.alidns.com/dns-query", listOf("223.5.5.5", "223.6.6.6")),
    Dnspod("https://doh.pub/dns-query", listOf("1.12.12.12", "120.53.53.53")),
    Cloudflare("https://cloudflare-dns.com/dns-query", listOf("1.1.1.1", "1.0.0.1")),
    Google("https://dns.google/dns-query", listOf("8.8.8.8", "8.8.4.4")),
    Custom(null, emptyList()),
}

@Immutable
internal data class DohConfig(
    val provider: DohProvider = DohProvider.Off,
    val customUrl: String = "",
) {
    val activeEndpoint: String?
        get() = when (provider) {
            DohProvider.Off -> null
            DohProvider.Custom -> httpsUri(customUrl.trim())?.toASCIIString()
            else -> provider.endpointUrl
        }

    val bootstrapIps: List<String>
        get() = provider.bootstrapIps

    val enabled: Boolean
        get() = activeEndpoint != null
}

internal data class DnsAnswer(
    val addresses: List<InetAddress>,
    val ttlSeconds: Int,
)

internal object DohWire {
    const val TYPE_A = 1
    const val TYPE_AAAA = 28

    fun encodeQuery(host: String, type: Int): ByteArray {
        val normalized = host.trim().trimEnd('.').lowercase(Locale.ROOT)
        val out = ByteArrayOutputStream(64)
        // Header: ID=0 (RFC 8484 recommends 0 for HTTP caching), Flags=0x0100 (RD=1), QDCOUNT=1
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        out.write(0x00)
        // QNAME
        for (label in normalized.split('.')) {
            if (label.isEmpty() || label.length > 63) continue
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size)
            out.write(bytes)
        }
        out.write(0x00)
        // QTYPE
        out.write((type ushr 8) and 0xFF)
        out.write(type and 0xFF)
        // QCLASS = IN (1)
        out.write(0x00)
        out.write(0x01)
        return out.toByteArray()
    }

    fun decodeResponse(packet: ByteArray): DnsAnswer {
        if (packet.size < 12) return DnsAnswer(emptyList(), 0)
        val flags = u16(packet, 2)
        val rcode = flags and 0x0F
        if (rcode != 0) return DnsAnswer(emptyList(), 0)
        val qdCount = u16(packet, 4)
        val anCount = u16(packet, 6)
        if (anCount == 0) return DnsAnswer(emptyList(), 0)

        var offset = 12
        repeat(qdCount) {
            offset = skipName(packet, offset)
            if (offset < 0 || offset + 4 > packet.size) return DnsAnswer(emptyList(), 0)
            offset += 4
        }

        val addresses = mutableListOf<InetAddress>()
        var minTtl = Int.MAX_VALUE
        repeat(anCount) {
            offset = skipName(packet, offset)
            if (offset < 0 || offset + 10 > packet.size) return@repeat
            val type = u16(packet, offset)
            val clazz = u16(packet, offset + 2)
            val ttl = u32(packet, offset + 4).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            val rdLength = u16(packet, offset + 8)
            offset += 10
            if (offset + rdLength > packet.size) return@repeat
            if (clazz == 1) {
                if (type == TYPE_A && rdLength == 4) {
                    val raw = packet.copyOfRange(offset, offset + 4)
                    runCatching { InetAddress.getByAddress(raw) }.getOrNull()?.let {
                        addresses.add(it)
                        if (ttl < minTtl) minTtl = ttl
                    }
                } else if (type == TYPE_AAAA && rdLength == 16) {
                    val raw = packet.copyOfRange(offset, offset + 16)
                    runCatching { InetAddress.getByAddress(raw) }.getOrNull()?.let {
                        addresses.add(it)
                        if (ttl < minTtl) minTtl = ttl
                    }
                }
            }
            offset += rdLength
        }
        val effectiveTtl = if (addresses.isEmpty() || minTtl == Int.MAX_VALUE) 0 else minTtl.coerceIn(30, 3600)
        return DnsAnswer(addresses, effectiveTtl)
    }

    private fun skipName(packet: ByteArray, start: Int): Int {
        var idx = start
        var steps = 0
        while (idx < packet.size && steps < 128) {
            val len = packet[idx].toInt() and 0xFF
            if (len == 0) return idx + 1
            if ((len and 0xC0) == 0xC0) {
                return if (idx + 2 <= packet.size) idx + 2 else -1
            }
            idx += 1 + len
            steps++
        }
        return -1
    }

    private fun u16(b: ByteArray, i: Int): Int =
        ((b[i].toInt() and 0xFF) shl 8) or (b[i + 1].toInt() and 0xFF)

    private fun u32(b: ByteArray, i: Int): Long =
        ((b[i].toLong() and 0xFF) shl 24) or
            ((b[i + 1].toLong() and 0xFF) shl 16) or
            ((b[i + 2].toLong() and 0xFF) shl 8) or
            (b[i + 3].toLong() and 0xFF)
}

internal object DohNetwork {
    private data class CacheEntry(val addresses: List<InetAddress>, val expiresAtMs: Long)
    private class PendingLookup {
        val latch = CountDownLatch(1)
        @Volatile
        var result: List<InetAddress>? = null
    }

    @Volatile
    private var config: DohConfig = DohConfig()

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val inFlight = ConcurrentHashMap<String, PendingLookup>()

    fun currentConfig(): DohConfig = config

    fun configure(next: DohConfig) {
        if (config != next) {
            config = next
            cache.clear()
        }
    }

    fun clearCache() {
        cache.clear()
    }

    /**
     * Returns an SSLSocketFactory that routes DNS resolution through the active DoH endpoint
     * while preserving full TLS SNI and certificate hostname verification.
     * Falls back to the system default factory when DoH is disabled.
     */
    fun sslSocketFactory(base: SSLSocketFactory = HttpsURLConnection.getDefaultSSLSocketFactory()): SSLSocketFactory {
        val active = config
        if (!active.enabled) return base
        return DohSSLSocketFactory(base, active)
    }

    fun applyTo(connection: HttpsURLConnection) {
        val active = config
        if (active.enabled) {
            connection.sslSocketFactory = DohSSLSocketFactory(connection.sslSocketFactory, active)
        }
    }

    internal fun resolve(host: String, active: DohConfig = config): List<InetAddress>? {
        val endpoint = active.activeEndpoint ?: return null
        val normalized = host.trim().lowercase(Locale.ROOT)
        if (normalized.isEmpty() || isLiteralIpOrLocal(normalized)) return null
        val endpointHost = runCatching { URI(endpoint).host?.lowercase(Locale.ROOT) }.getOrNull()
        if (normalized == endpointHost) {
            return active.bootstrapIps.mapNotNull { ip -> runCatching { InetAddress.getByName(ip) }.getOrNull() }
                .takeIf { it.isNotEmpty() }
        }

        val now = System.currentTimeMillis()
        cache[normalized]?.takeIf { it.expiresAtMs > now }?.let { return it.addresses }

        val created = PendingLookup()
        val existing = inFlight.putIfAbsent(normalized, created)
        if (existing != null) {
            existing.latch.await()
            return existing.result
        }

        return try {
            val resolved = queryEndpoint(endpoint, active.bootstrapIps, normalized)
            if (resolved != null && resolved.addresses.isNotEmpty()) {
                val ttlMs = resolved.ttlSeconds.coerceIn(30, 3600) * 1000L
                cache[normalized] = CacheEntry(resolved.addresses, System.currentTimeMillis() + ttlMs)
                created.result = resolved.addresses
                resolved.addresses
            } else {
                null
            }
        } finally {
            created.latch.countDown()
            inFlight.remove(normalized, created)
        }
    }

    private fun queryEndpoint(endpoint: String, bootstrapIps: List<String>, host: String): DnsAnswer? {
        val ipv4 = runCatching { sendDnsQuery(endpoint, bootstrapIps, host, DohWire.TYPE_A) }.getOrNull()
        if (ipv4 != null && ipv4.addresses.isNotEmpty()) return ipv4
        return runCatching { sendDnsQuery(endpoint, bootstrapIps, host, DohWire.TYPE_AAAA) }.getOrNull()
    }

    private fun sendDnsQuery(endpoint: String, bootstrapIps: List<String>, host: String, type: Int): DnsAnswer? {
        val payload = DohWire.encodeQuery(host, type)
        val conn = (URL(endpoint).openConnection() as HttpsURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            useCaches = false
            instanceFollowRedirects = false
            connectTimeout = 5_000
            readTimeout = 5_000
            setFixedLengthStreamingMode(payload.size)
            setRequestProperty("Content-Type", "application/dns-message")
            setRequestProperty("Accept", "application/dns-message")
            if (bootstrapIps.isNotEmpty()) {
                sslSocketFactory = BootstrapSSLSocketFactory(
                    HttpsURLConnection.getDefaultSSLSocketFactory(),
                    bootstrapIps,
                )
            }
        }
        return try {
            conn.outputStream.use { it.write(payload) }
            if (conn.responseCode !in 200..299) return null
            val bytes = conn.inputStream.use { stream ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(1024)
                var total = 0
                while (true) {
                    val n = stream.read(buf)
                    if (n <= 0) break
                    total += n
                    if (total > 16 * 1024) return null
                    out.write(buf, 0, n)
                }
                out.toByteArray()
            }
            DohWire.decodeResponse(bytes)
        } finally {
            conn.disconnect()
        }
    }

    internal fun isLiteralIpOrLocal(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".localhost")) return true
        if (host.contains(':')) return true // IPv6 literal
        val parts = host.split('.')
        return parts.size == 4 && parts.all { part ->
            val n = part.toIntOrNull()
            n != null && n in 0..255
        }
    }
}

private class DohSSLSocketFactory(
    private val delegate: SSLSocketFactory,
    private val config: DohConfig,
) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket =
        delegate.createSocket(s, host, port, autoClose)

    override fun createSocket(host: String, port: Int): Socket =
        connectViaDoh(host, port, null, 0)

    override fun createSocket(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket =
        connectViaDoh(host, port, localHost, localPort)

    override fun createSocket(host: InetAddress, port: Int): Socket =
        delegate.createSocket(host, port)

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
        delegate.createSocket(address, port, localAddress, localPort)

    private fun connectViaDoh(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket {
        val addresses = DohNetwork.resolve(host, config)
        if (addresses.isNullOrEmpty()) {
            return if (localHost != null) delegate.createSocket(host, port, localHost, localPort)
            else delegate.createSocket(host, port)
        }
        var lastError: IOException? = null
        for (addr in addresses) {
            val raw = Socket()
            try {
                if (localHost != null) raw.bind(InetSocketAddress(localHost, localPort))
                raw.connect(InetSocketAddress(addr, port), 10_000)
                return delegate.createSocket(raw, host, port, true)
            } catch (e: IOException) {
                lastError = e
                runCatching { raw.close() }
            }
        }
        throw lastError ?: IOException("Unable to connect to $host via DoH")
    }
}

private class BootstrapSSLSocketFactory(
    private val delegate: SSLSocketFactory,
    private val bootstrapIps: List<String>,
) : SSLSocketFactory() {
    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket =
        delegate.createSocket(s, host, port, autoClose)

    override fun createSocket(host: String, port: Int): Socket =
        connectBootstrap(host, port, null, 0)

    override fun createSocket(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket =
        connectBootstrap(host, port, localHost, localPort)

    override fun createSocket(host: InetAddress, port: Int): Socket =
        delegate.createSocket(host, port)

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
        delegate.createSocket(address, port, localAddress, localPort)

    private fun connectBootstrap(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket {
        var lastError: IOException? = null
        for (ip in bootstrapIps) {
            val addr = runCatching { InetAddress.getByName(ip) }.getOrNull() ?: continue
            val raw = Socket()
            try {
                if (localHost != null) raw.bind(InetSocketAddress(localHost, localPort))
                raw.connect(InetSocketAddress(addr, port), 5_000)
                return delegate.createSocket(raw, host, port, true)
            } catch (e: IOException) {
                lastError = e
                runCatching { raw.close() }
            }
        }
        // Fallback to system DNS for DoH endpoint if bootstrap IPs are unreachable
        return if (localHost != null) delegate.createSocket(host, port, localHost, localPort)
        else delegate.createSocket(host, port)
    }
}
