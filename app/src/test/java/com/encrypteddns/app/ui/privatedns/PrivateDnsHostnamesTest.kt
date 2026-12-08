package com.encrypteddns.app.ui.privatedns

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateDnsHostnamesTest {

    @Test
    fun normalize_stripsSchemePathAndPort() {
        assertEquals(
            "dns.adguard-dns.com",
            PrivateDnsHostnames.normalize("tls://DNS.AdGuard-DNS.com:853/dns-query")
        )
        assertEquals(
            "dns.google",
            PrivateDnsHostnames.normalize("  https://dns.google/dns-query  ")
        )
    }

    @Test
    fun normalize_keepsPlainHostname() {
        assertEquals("dns.quad9.net", PrivateDnsHostnames.normalize("dns.quad9.net"))
    }

    @Test
    fun validHostnames_areAccepted() {
        val hosts = listOf(
            "dns.adguard-dns.com",
            "1dot1dot1dot1.cloudflare-dns.com",
            "one.one.one.one",
            "dns.nextdns.io",
            "dot.sb",
            "xn--dns-example.example"
        )
        hosts.forEach { host ->
            assertTrue("$host should be valid", PrivateDnsHostnames.isValid(host))
        }
    }

    @Test
    fun invalidHostnames_areRejected() {
        val hosts = listOf(
            "",
            "localhost",
            "1.1.1.1",
            "dns..google",
            "-dns.google",
            "dns.google.",
            "dns google.com",
            "https://dns.google"
        )
        hosts.forEach { host ->
            assertFalse("$host should be invalid", PrivateDnsHostnames.isValid(host))
        }
    }
}
