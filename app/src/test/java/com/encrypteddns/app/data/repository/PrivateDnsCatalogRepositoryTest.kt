package com.encrypteddns.app.data.repository

import com.encrypteddns.app.data.entities.PrivateDnsProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateDnsCatalogRepositoryTest {

    private val payload = """
        {
          "schema": "dns-servers/v1",
          "updated": "2027-01-02",
          "providers": [
            {
              "id": "example",
              "name": "Example DNS",
              "website": "https://example.com",
              "privacy": "no-log",
              "notes": "test",
              "hosts": [
                {
                  "host": "Dot.Example.com",
                  "label": "Standard",
                  "protocol": "dot+doh",
                  "filters": ["none"],
                  "region": "global",
                  "doh": "https://dot.example.com/dns-query",
                  "ipv4": ["1.2.3.4"],
                  "notes": "ok"
                },
                {
                  "host": "bad host!",
                  "label": "Broken",
                  "protocol": "dot"
                },
                {
                  "host": "doh-only.example.com",
                  "label": "DoH",
                  "protocol": "doh"
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesValidDirectoryAndNormalizesHosts() {
        val directory = PrivateDnsCatalogRepository.parseDirectory(payload)

        assertNotNull(directory)
        directory!!
        assertEquals("2027-01-02", directory.updated)
        val provider = directory.providers.first { it.id == "example" }
        assertEquals("Example DNS", provider.name)
        assertEquals(2, provider.hosts.size)
        assertTrue(provider.hosts.any { it.host == "dot.example.com" && it.supportsDot })
        assertTrue(provider.hosts.any { it.host == "doh-only.example.com" && !it.supportsDot })
        assertTrue(provider.hosts.none { it.host.contains("bad") })
    }

    @Test
    fun rejectsUnusablePayloads() {
        assertNull(PrivateDnsCatalogRepository.parseDirectory("not json"))
        assertNull(PrivateDnsCatalogRepository.parseDirectory("""{"providers":[]}"""))
        assertNull(
            PrivateDnsCatalogRepository.parseDirectory(
                """{"updated":"x","providers":[{"id":"a","name":"A","hosts":[{"host":"no spaces","protocol":"dot"}]}]}"""
            )
        )
    }

    @Test
    fun mergeKeepsBundledExtrasAndRemoteWinsDuplicates() {
        val fallback = listOf(
            PrivateDnsProvider(
                id = "kahfguard",
                name = "Kahf Guard",
                website = "",
                privacy = "minimal-log",
                notes = null,
                hosts = listOf(
                    bundledHost("low.kahfguard.com", "Low"),
                    bundledHost("medium.kahfguard.com", "Bundled medium")
                )
            ),
            PrivateDnsProvider(
                id = "local-only",
                name = "Local Only",
                website = "",
                privacy = "no-log",
                notes = null,
                hosts = listOf(bundledHost("local.example.com", "Local"))
            )
        )

        val remote = """
            {"updated":"2027-02-03","providers":[{"id":"kahfguard","name":"Kahf Guard","hosts":[
              {"host":"medium.kahfguard.com","label":"Remote medium","protocol":"dot"}
            ]}]}
        """.trimIndent()

        val directory = PrivateDnsCatalogRepository.parseDirectory(remote, fallback, "fallback-date")!!
        val kahf = directory.providers.first { it.id == "kahfguard" }
        assertEquals(
            "Remote medium",
            kahf.hosts.first { it.host == "medium.kahfguard.com" }.label
        )
        assertTrue(kahf.hosts.any { it.host == "low.kahfguard.com" })
        assertTrue(directory.providers.any { it.id == "local-only" })
        assertEquals("2027-02-03", directory.updated)
    }

    private fun bundledHost(host: String, label: String) =
        com.encrypteddns.app.data.entities.PrivateDnsHost(
            providerId = "kahfguard",
            providerName = "Kahf Guard",
            providerWebsite = "",
            privacy = "minimal-log",
            host = host,
            label = label,
            protocol = "dot",
            filters = listOf("none"),
            region = "global",
            dohUrl = null,
            ipv4 = emptyList(),
            notes = null
        )
}
