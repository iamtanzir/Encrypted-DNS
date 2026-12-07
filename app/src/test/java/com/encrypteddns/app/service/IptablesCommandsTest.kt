package com.encrypteddns.app.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Test

class IptablesCommandsTest {

    @Test
    fun `ipv4 rules exempt own and whitelisted uids before redirecting DNS`() {
        val cmds = IptablesManager.buildIpv4Commands(uid = 10123, blockDoT = true, whitelistUids = listOf(10200))
        assertEquals(
            listOf(
                "iptables -w -t nat -N ENCRYPTED_DNS_DNS 2>/dev/null || true",
                "iptables -w -t nat -A ENCRYPTED_DNS_DNS -m owner --uid-owner 10123 -j RETURN",
                "iptables -w -t nat -A ENCRYPTED_DNS_DNS -m owner --uid-owner 10200 -j RETURN",
                "iptables -w -t nat -A ENCRYPTED_DNS_DNS -p udp --dport 53 -j REDIRECT --to-ports 15353",
                "iptables -w -t nat -A ENCRYPTED_DNS_DNS -p tcp --dport 53 -j REDIRECT --to-ports 15353",
                "iptables -w -t nat -A OUTPUT -j ENCRYPTED_DNS_DNS",
                "iptables -w -t filter -N ENCRYPTED_DNS_DOT 2>/dev/null || true",
                "iptables -w -t filter -A ENCRYPTED_DNS_DOT -m owner --uid-owner 10123 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_DOT -m owner --uid-owner 10200 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_DOT -p tcp --dport 853 -j REJECT",
                "iptables -w -t filter -A OUTPUT -j ENCRYPTED_DNS_DOT",
            ),
            cmds
        )
    }

    @Test
    fun `ipv6 rules mirror ipv4 and skip DoT blocking when disabled`() {
        val v4 = IptablesManager.buildIpv4Commands(10123, blockDoT = false, whitelistUids = emptyList())
        val v6 = IptablesManager.buildIpv6Commands(10123, blockDoT = false, whitelistUids = emptyList())
        assertEquals(v4.map { it.replaceFirst("iptables", "ip6tables") }, v6)
        assertTrue(v6.none { "853" in it })
    }

    @Test
    fun `teardown removes every chain it created`() {
        val cmds = IptablesManager.teardownCommands()
        for (bin in listOf("iptables", "ip6tables")) {
            assertTrue(cmds.contains("$bin -w -t nat -X ENCRYPTED_DNS_DNS 2>/dev/null"))
            assertTrue(cmds.contains("$bin -w -t filter -X ENCRYPTED_DNS_DOT 2>/dev/null"))
            assertTrue(cmds.contains("while $bin -w -t filter -D OUTPUT -j ENCRYPTED_DNS_FIREWALL 2>/dev/null; do :; done"))
            assertTrue(cmds.contains("$bin -w -t filter -F ENCRYPTED_DNS_FIREWALL 2>/dev/null"))
            assertTrue(cmds.contains("$bin -w -t filter -X ENCRYPTED_DNS_FIREWALL 2>/dev/null"))
        }
        assertTrue(cmds.contains("iptables -w -t nat -X ENCRYPTED_DNS_HTTP 2>/dev/null"))
        assertTrue(cmds.contains("iptables -w -t filter -X ENCRYPTED_DNS_HTTP_FILTER 2>/dev/null"))
        assertTrue(cmds.contains("ip6tables -w -t filter -X ENCRYPTED_DNS_HTTP6 2>/dev/null"))
        assertEquals("settings put global private_dns_mode opportunistic", cmds.last())
    }

    @Test
    fun `https filtering redirects browser HTTP and isolates QUIC reject rules in dedicated chain`() {
        val cmds = IptablesManager.buildIpv4Commands(
            uid = 10123,
            blockDoT = false,
            whitelistUids = listOf(10200),
            httpsFiltering = true,
            browserUids = listOf(10300),
        )
        assertTrue(cmds.contains("iptables -w -t nat -A ENCRYPTED_DNS_HTTP -m owner --uid-owner 10300 -p tcp --dport 443 -j REDIRECT --to-ports 15354"))
        assertTrue(cmds.contains("iptables -w -t filter -A ENCRYPTED_DNS_HTTP_FILTER -m owner --uid-owner 10300 -p udp --dport 443 -j REJECT"))
        assertTrue(cmds.contains("iptables -w -t filter -A OUTPUT -j ENCRYPTED_DNS_HTTP_FILTER"))
        assertFalse(cmds.any { it.startsWith("iptables -w -t filter -A OUTPUT -m owner") })
    }

    @Test
    fun `firewall rules place safeguards in order and reject filtered sorted uids`() {
        val cmds = IptablesManager.buildFirewallIpv4Commands(
            uid = 10123,
            blockedUids = listOf(10308, 10200, 10308, 0, -5, 1000, 1073, 10123)
        )
        assertEquals(
            listOf(
                "iptables -w -t filter -N ENCRYPTED_DNS_FIREWALL 2>/dev/null || true",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -o lo -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10123 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 0 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 1000 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 1073 -j RETURN",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10200 -j REJECT",
                "iptables -w -t filter -A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10308 -j REJECT",
                "iptables -w -t filter -A OUTPUT -j ENCRYPTED_DNS_FIREWALL",
            ),
            cmds
        )
    }

    @Test
    fun `ipv6 firewall rules mirror ipv4 and return empty when no eligible blocked uids remain`() {
        val v4 = IptablesManager.buildFirewallIpv4Commands(10123, listOf(10308, 10200))
        val v6 = IptablesManager.buildFirewallIpv6Commands(10123, listOf(10308, 10200))
        assertEquals(v4.map { it.replaceFirst("iptables", "ip6tables") }, v6)

        assertEquals(emptyList<String>(), IptablesManager.buildFirewallIpv4Commands(10123, emptyList()))
        assertEquals(
            emptyList<String>(),
            IptablesManager.buildFirewallIpv6Commands(10123, listOf(0, -1, 1000, 1073, 10123))
        )
    }

    @Test
    fun `build commands append firewall chain only when eligible blocked uids are provided`() {
        val baseV4 = IptablesManager.buildIpv4Commands(10123, blockDoT = true, whitelistUids = listOf(10200))
        val protectedOnlyV4 = IptablesManager.buildIpv4Commands(
            10123,
            blockDoT = true,
            whitelistUids = listOf(10200),
            blockedUids = listOf(0, 1000, 1073, 10123)
        )
        assertEquals(baseV4, protectedOnlyV4)

        val withFwV4 = IptablesManager.buildIpv4Commands(
            10123,
            blockDoT = true,
            whitelistUids = listOf(10200),
            blockedUids = listOf(10308)
        )
        assertEquals(baseV4 + IptablesManager.buildFirewallIpv4Commands(10123, listOf(10308)), withFwV4)

        val baseV6 = IptablesManager.buildIpv6Commands(10123, blockDoT = true, whitelistUids = listOf(10200))
        val withFwV6 = IptablesManager.buildIpv6Commands(
            10123,
            blockDoT = true,
            whitelistUids = listOf(10200),
            blockedUids = listOf(10308)
        )
        assertEquals(baseV6 + IptablesManager.buildFirewallIpv6Commands(10123, listOf(10308)), withFwV6)
    }

    @Test
    fun `firewall restore rules place safeguards in order and toggle OUTPUT jump`() {
        val withJump = IptablesManager.buildFirewallRestoreRules(
            uid = 10123,
            blockedUids = listOf(10308, 10200, 10308, 0, -5, 1000, 1073, 10123),
            includeOutputJump = true
        )
        assertEquals(
            listOf(
                "*filter",
                ":ENCRYPTED_DNS_FIREWALL - [0:0]",
                "-A ENCRYPTED_DNS_FIREWALL -o lo -j RETURN",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10123 -j RETURN",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 0 -j RETURN",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 1000 -j RETURN",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 1073 -j RETURN",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10200 -j REJECT",
                "-A ENCRYPTED_DNS_FIREWALL -m owner --uid-owner 10308 -j REJECT",
                "-A OUTPUT -j ENCRYPTED_DNS_FIREWALL",
                "COMMIT",
            ),
            withJump
        )

        val withoutJump = IptablesManager.buildFirewallRestoreRules(
            uid = 10123,
            blockedUids = listOf(10308, 10200),
            includeOutputJump = false
        )
        assertEquals(withJump.filterNot { it == "-A OUTPUT -j ENCRYPTED_DNS_FIREWALL" }, withoutJump)
    }

    @Test
    fun `firewall restore rules and shell command return empty or null when no eligible uids remain`() {
        assertEquals(emptyList<String>(), IptablesManager.buildFirewallRestoreRules(10123, emptyList(), true))
        assertEquals(
            emptyList<String>(),
            IptablesManager.buildFirewallRestoreRules(10123, listOf(0, -1, 1000, 1073, 10123), false)
        )
        assertNull(IptablesManager.buildFirewallRestoreShellCommand("iptables", "iptables-restore", 10123, emptyList()))
        assertNull(
            IptablesManager.buildFirewallRestoreShellCommand(
                "ip6tables",
                "ip6tables-restore",
                10123,
                listOf(0, 1000, 1073, 10123)
            )
        )
    }

    @Test
    fun `firewall restore shell command checks OUTPUT jump and toggles -w flag`() {
        val withWait = IptablesManager.buildFirewallRestoreShellCommand(
            bin = "iptables",
            restoreBin = "iptables-restore",
            uid = 10123,
            blockedUids = listOf(10308),
            waitFlag = true
        )!!
        assertTrue(withWait.contains("if iptables -w -t filter -C OUTPUT -j ENCRYPTED_DNS_FIREWALL 2>/dev/null; then"))
        assertTrue(withWait.contains("iptables-restore --noflush -w <<'ENCRYPTED_DNS_EOF'"))
        assertTrue(withWait.contains("-A OUTPUT -j ENCRYPTED_DNS_FIREWALL"))
        assertTrue(withWait.contains("COMMIT"))
        assertFalse(withWait.contains("-X ENCRYPTED_DNS_FIREWALL"))

        val withoutWait = IptablesManager.buildFirewallRestoreShellCommand(
            bin = "ip6tables",
            restoreBin = "ip6tables-restore",
            uid = 10123,
            blockedUids = listOf(10308),
            waitFlag = false
        )!!
        assertTrue(withoutWait.contains("if ip6tables -w -t filter -C OUTPUT -j ENCRYPTED_DNS_FIREWALL 2>/dev/null; then"))
        assertTrue(withoutWait.contains("ip6tables-restore --noflush <<'ENCRYPTED_DNS_EOF'"))
        assertFalse(withoutWait.contains("ip6tables-restore --noflush -w"))
    }

    @Ignore("which Private DNS mode to restore (saved value vs system default) needs a decision")
    @Test
    fun `teardown does not overwrite the user's Private DNS mode`() {
        val forced = IptablesManager.teardownCommands().filter { it.startsWith("settings put global private_dns_mode") }
        assertFalse(
            "teardown forces a Private DNS mode regardless of what the user had set: $forced",
            forced.any { it.endsWith(" opportunistic") }
        )
    }
}
