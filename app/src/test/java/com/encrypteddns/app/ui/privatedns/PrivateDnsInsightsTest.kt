package com.encrypteddns.app.ui.privatedns

import com.encrypteddns.app.data.entities.DnsLogEntry
import com.encrypteddns.app.data.repository.PrivateDnsDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateDnsInsightsTest {

    private fun entry(
        domain: String = "example.com",
        blocked: Boolean = false,
        blockedBy: String = ""
    ) = DnsLogEntry(
        domain = domain,
        isBlocked = blocked,
        blockedBy = blockedBy
    )

    @Test
    fun interferenceScoreIsZeroWhenEverythingPasses() {
        val checks = defaultDiagnosticChecks().map { it.copy(status = CheckStatus.OK) }
        assertEquals(0, DnsInterferenceScore.compute(checks))
    }

    @Test
    fun interferenceScoreAddsFailingChecksAndCapsAt100() {
        val allFailed = defaultDiagnosticChecks().map { it.copy(status = CheckStatus.FAIL) }
        assertEquals(100, DnsInterferenceScore.compute(allFailed))

        val dnsFailed = defaultDiagnosticChecks().map {
            if (it.id == "dns") it.copy(status = CheckStatus.FAIL) else it.copy(status = CheckStatus.OK)
        }
        assertEquals(30, DnsInterferenceScore.compute(dnsFailed))

        val internetSlow = defaultDiagnosticChecks().map {
            if (it.id == "internet") it.copy(status = CheckStatus.WARN) else it.copy(status = CheckStatus.OK)
        }
        assertEquals(10, DnsInterferenceScore.compute(internetSlow))
    }

    @Test
    fun interferenceVerdictsStepUpWithScore() {
        assertEquals("clean", DnsInterferenceScore.verdictKey(0))
        assertEquals("clean", DnsInterferenceScore.verdictKey(15))
        assertEquals("minor", DnsInterferenceScore.verdictKey(16))
        assertEquals("minor", DnsInterferenceScore.verdictKey(45))
        assertEquals("high", DnsInterferenceScore.verdictKey(46))
    }

    @Test
    fun activityFiltersSplitBlockedAllowedAndSecurity() {
        val allowed = entry(blocked = false)
        val adBlocked = entry(blocked = true, blockedBy = "FILTER_LIST")
        val security = entry(blocked = true, blockedBy = "SECURITY")

        assertTrue(matchesActivityFilter(allowed, ActivityFilter.ALL))
        assertTrue(matchesActivityFilter(allowed, ActivityFilter.ALLOWED))
        assertFalse(matchesActivityFilter(allowed, ActivityFilter.BLOCKED))

        assertTrue(matchesActivityFilter(adBlocked, ActivityFilter.BLOCKED))
        assertFalse(matchesActivityFilter(adBlocked, ActivityFilter.SECURITY))

        assertTrue(matchesActivityFilter(security, ActivityFilter.SECURITY))
        assertTrue(isSecurityBlock(security))
        assertFalse(isSecurityBlock(adBlocked))
    }

    @Test
    fun protectionGroupMappingCoversKnownCategories() {
        assertEquals("security", protectionGroupId("SECURITY"))
        assertEquals("ads", protectionGroupId("ads"))
        assertEquals("privacy", protectionGroupId("privacy"))
        assertEquals("social", protectionGroupId("social"))
        assertEquals("regional", protectionGroupId("regional"))
        assertEquals("annoyances", protectionGroupId("annoyances"))
        assertEquals("other", protectionGroupId("something-new"))
    }

    @Test
    fun autoFixCandidatesPreferSavedHostThenPriorityProviders() {
        val directory = PrivateDnsDirectory()
        val saved = directory.dotHosts.first { it.providerId == "adguard" }.host
        val picked = autoFixCandidates(directory, saved, limit = 6)

        assertEquals(6, picked.size)
        assertEquals(saved, picked.first().host.host)
        assertTrue(picked.all { it.host.supportsDot })
        assertEquals(
            picked.map { it.host.host.lowercase() }.distinct().size,
            picked.size
        )
    }

    @Test
    fun autoFixCandidatesRespectLimitAndNeverDuplicate() {
        val directory = PrivateDnsDirectory()
        val picked = autoFixCandidates(directory, currentHost = null, limit = 4)
        assertEquals(4, picked.size)
        assertEquals(picked.map { it.host.host.lowercase() }.distinct().size, picked.size)
    }
}
