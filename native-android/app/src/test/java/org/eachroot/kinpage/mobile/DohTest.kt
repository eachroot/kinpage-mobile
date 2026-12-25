package org.eachroot.kinpage.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.net.InetAddress

class DohTest {
    @Test
    fun encodesStandardRfc8484Query() {
        val packet = DohWire.encodeQuery("kinlink.eachroot.com", DohWire.TYPE_A)
        // Header: ID=0, Flags=0x0100, QDCOUNT=1
        assertEquals(0x00, packet[0].toInt() and 0xFF)
        assertEquals(0x00, packet[1].toInt() and 0xFF)
        assertEquals(0x01, packet[2].toInt() and 0xFF)
        assertEquals(0x00, packet[3].toInt() and 0xFF)
        assertEquals(0x01, packet[5].toInt() and 0xFF)
        // First label length = 7 ("kinlink")
        assertEquals(7, packet[12].toInt() and 0xFF)
        // Ends with QTYPE=A (0x0001), QCLASS=IN (0x0001)
        assertEquals(0x00, packet[packet.size - 4].toInt() and 0xFF)
        assertEquals(0x01, packet[packet.size - 3].toInt() and 0xFF)
        assertEquals(0x00, packet[packet.size - 2].toInt() and 0xFF)
        assertEquals(0x01, packet[packet.size - 1].toInt() and 0xFF)
    }

    @Test
    fun decodesARecordWithCompressionPointerAndTtl() {
        val out = ByteArrayOutputStream()
        // Header: ID=0, Flags=0x8180 (response, no error), QDCOUNT=1, ANCOUNT=2
        out.write(byteArrayOf(0x00, 0x00, 0x81.toByte(), 0x80.toByte(), 0x00, 0x01, 0x00, 0x02, 0x00, 0x00, 0x00, 0x00))
        // Question: example.com, TYPE A, CLASS IN
        out.write(byteArrayOf(7))
        out.write("example".toByteArray())
        out.write(byteArrayOf(3))
        out.write("com".toByteArray())
        out.write(byteArrayOf(0x00, 0x00, 0x01, 0x00, 0x01))
        // Answer 1: pointer 0xC00C, TYPE A, CLASS IN, TTL 120, RDLENGTH 4, IP 93.184.216.34
        out.write(byteArrayOf(0xC0.toByte(), 0x0C, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 120, 0x00, 0x04))
        out.write(byteArrayOf(93, 184.toByte(), 216.toByte(), 34))
        // Answer 2: pointer 0xC00C, TYPE AAAA, CLASS IN, TTL 60, RDLENGTH 16, IP ::1
        out.write(byteArrayOf(0xC0.toByte(), 0x0C, 0x00, 28, 0x00, 0x01, 0x00, 0x00, 0x00, 60, 0x00, 16))
        out.write(InetAddress.getByName("::1").address)

        val answer = DohWire.decodeResponse(out.toByteArray())
        assertEquals(2, answer.addresses.size)
        assertEquals("93.184.216.34", answer.addresses[0].hostAddress)
        assertEquals(InetAddress.getByName("::1"), answer.addresses[1])
        assertEquals(60, answer.ttlSeconds)
    }

    @Test
    fun rejectsNxDomainAndValidatesConfig() {
        // RCODE = 3 (NXDOMAIN)
        val nx = byteArrayOf(0x00, 0x00, 0x81.toByte(), 0x83.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00)
        assertTrue(DohWire.decodeResponse(nx).addresses.isEmpty())

        assertFalse(DohConfig(DohProvider.Off).enabled)
        assertEquals("https://dns.alidns.com/dns-query", DohConfig(DohProvider.AliDns).activeEndpoint)
        assertNull(DohConfig(DohProvider.Custom, "http://insecure.example/dns-query").activeEndpoint)
        assertEquals(
            "https://dns.example.org/dns-query",
            DohConfig(DohProvider.Custom, "https://dns.example.org/dns-query").activeEndpoint,
        )
        assertTrue(DohNetwork.isLiteralIpOrLocal("127.0.0.1"))
        assertTrue(DohNetwork.isLiteralIpOrLocal("localhost"))
        assertFalse(DohNetwork.isLiteralIpOrLocal("kinlink.eachroot.com"))
    }
}
