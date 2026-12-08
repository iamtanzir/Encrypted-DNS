package com.encrypteddns.app.data.entities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateDnsCatalogTest {

    @Test
    fun modeOf_plainDnsIsOff() {
        assertEquals(
            PrivateDnsMode.OFF,
            PrivateDnsCatalog.modeOf(DnsProtocol.PLAIN, "8.8.8.8")
        )
    }

    @Test
    fun modeOf_cloudflareHostIsAutomatic() {
        assertEquals(
            PrivateDnsMode.AUTOMATIC,
            PrivateDnsCatalog.modeOf(DnsProtocol.DOT, PrivateDnsCatalog.AUTOMATIC_HOST)
        )
        assertEquals(
            PrivateDnsMode.AUTOMATIC,
            PrivateDnsCatalog.modeOf(DnsProtocol.DOT, PrivateDnsCatalog.AUTOMATIC_HOST.uppercase())
        )
    }

    @Test
    fun modeOf_otherDotHostIsHostname() {
        assertEquals(
            PrivateDnsMode.HOSTNAME,
            PrivateDnsCatalog.modeOf(DnsProtocol.DOT, "dns.adguard-dns.com")
        )
    }

    @Test
    fun modeOf_otherEncryptedProtocolsAreCustom() {
        listOf(DnsProtocol.DOH, DnsProtocol.DOH3, DnsProtocol.DOQ, DnsProtocol.ODOH).forEach {
            assertEquals(
                "unexpected mode for $it",
                PrivateDnsMode.CUSTOM,
                PrivateDnsCatalog.modeOf(it, "dns.example.com")
            )
        }
    }

    @Test
    fun catalogHasUniqueHostsAndProviders() {
        assertEquals(
            PrivateDnsCatalog.allHosts.size,
            PrivateDnsCatalog.allHosts.map { it.host.lowercase() }.distinct().size
        )
        assertEquals(
            PrivateDnsCatalog.providers.size,
            PrivateDnsCatalog.providers.map { it.id }.distinct().size
        )
    }

    @Test
    fun everyProviderHasHosts() {
        PrivateDnsCatalog.providers.forEach { provider ->
            assertTrue("${provider.name} has no hosts", provider.hosts.isNotEmpty())
        }
    }

    @Test
    fun dotHostsMatchHostProtocols() {
        assertEquals(
            PrivateDnsCatalog.allHosts.count { it.supportsDot },
            PrivateDnsCatalog.dotHosts.size
        )
        assertTrue(PrivateDnsCatalog.dotHosts.isNotEmpty())
    }

    @Test
    fun everyCatalogHostIsValidPrivateDnsHostname() {
        val regex = Regex(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]([a-z0-9-]{0,61}[a-z0-9])?$"
        )
        PrivateDnsCatalog.dotHosts.forEach { host ->
            assertTrue("${host.host} should be a valid DoT hostname", regex.matches(host.host.lowercase()))
        }
    }

    @Test
    fun findHostIsCaseInsensitive() {
        val host = PrivateDnsCatalog.dotHosts.first().host
        assertEquals(host, PrivateDnsCatalog.findHost(host.uppercase())?.host)
    }
}
