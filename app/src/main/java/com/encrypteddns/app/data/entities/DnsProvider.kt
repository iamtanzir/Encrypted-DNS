package com.encrypteddns.app.data.entities

import androidx.annotation.DrawableRes
import com.encrypteddns.app.R

data class DnsProvider(
    val id: String,
    val name: String,
    val category: DnsCategory,
    val ipAddress: String,
    val dohUrl: String? = null,
    val description: String,
    @DrawableRes val iconRes: Int? = null,
    val odohRelayUrl: String? = null
)

enum class DnsCategory {
    STANDARD,
    PRIVACY,
    FAMILY,
    CUSTOM
}

object DnsProviders {
    val SYSTEM = DnsProvider(
        id = "system",
        name = "System Default",
        category = DnsCategory.STANDARD,
        ipAddress = "0.0.0.0", // Dynamically resolved at runtime
        dohUrl = null,
        description = "Use your network's default DNS servers",
        iconRes = R.drawable.ic_dns_system
    )

    val GOOGLE = DnsProvider(
        id = "google",
        name = "Google DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "8.8.8.8",
        dohUrl = "https://dns.google/dns-query",
        description = "Fast and reliable DNS service by Google",
        iconRes = R.drawable.ic_brand_google
    )

    val CLOUDFLARE = DnsProvider(
        id = "cloudflare",
        name = "Cloudflare DNS",
        category = DnsCategory.PRIVACY,
        ipAddress = "1.1.1.1",
        dohUrl = "https://cloudflare-dns.com/dns-query",
        description = "Privacy-focused, fastest DNS resolver",
        iconRes = R.drawable.ic_dns_cloudflare
    )

    val CLOUDFLARE_ODOH = DnsProvider(
        id = "cloudflare_odoh",
        name = "Cloudflare (ODoH)",
        category = DnsCategory.PRIVACY,
        ipAddress = "1.1.1.1",
        dohUrl = "https://odoh.cloudflare-dns.com/dns-query",
        odohRelayUrl = "https://odoh-relay.edgecompute.app/",
        description = "Oblivious DoH separating IP from DNS queries via Fastly relay",
        iconRes = R.drawable.ic_dns_cloudflare
    )

    val ADGUARD = DnsProvider(
        id = "adguard",
        name = "AdGuard DNS",
        category = DnsCategory.PRIVACY,
        ipAddress = "94.140.14.14",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        description = "Blocks ads and trackers at DNS level",
        iconRes = R.drawable.ic_dns_adguard
    )

    val QUAD9 = DnsProvider(
        id = "quad9",
        name = "Quad9",
        category = DnsCategory.PRIVACY,
        ipAddress = "9.9.9.9",
        dohUrl = "https://dns.quad9.net/dns-query",
        description = "Security and privacy-focused DNS",
        iconRes = R.drawable.ic_dns_quad9
    )

    val QUAD9_DOQ = DnsProvider(
        id = "quad9_doq",
        name = "Quad9 (DoQ)",
        category = DnsCategory.PRIVACY,
        ipAddress = "9.9.9.9",
        dohUrl = "quic://dns.quad9.net",
        description = "Security and privacy-focused DNS over QUIC",
        iconRes = R.drawable.ic_dns_quad9
    )

    val OPENDNS = DnsProvider(
        id = "opendns",
        name = "OpenDNS",
        category = DnsCategory.STANDARD,
        ipAddress = "208.67.222.222",
        dohUrl = "https://doh.opendns.com/dns-query",
        description = "Reliable DNS with optional content filtering",
        iconRes = R.drawable.ic_dns_opendns
    )

    val OPENDNS_FAMILY = DnsProvider(
        id = "opendns_family",
        name = "OpenDNS Family Shield",
        category = DnsCategory.FAMILY,
        ipAddress = "208.67.222.123",
        dohUrl = "https://doh.familyshield.opendns.com/dns-query",
        description = "Family-safe DNS blocking adult content",
        iconRes = R.drawable.ic_dns_opendns
    )

    val CLOUDFLARE_FAMILY = DnsProvider(
        id = "cloudflare_family",
        name = "Cloudflare Family",
        category = DnsCategory.FAMILY,
        ipAddress = "1.1.1.3",
        dohUrl = "https://family.cloudflare-dns.com/dns-query",
        description = "Cloudflare DNS with malware and adult content blocking",
        iconRes = R.drawable.ic_dns_cloudflare
    )

    val COMODO_SECURE = DnsProvider(
        id = "comodo_secure",
        name = "Comodo Secure DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "8.26.56.26",
        dohUrl = null,
        description = "Public resolver from Comodo with malware and phishing filtering"
    )

    val DNS_WATCH = DnsProvider(
        id = "dns_watch",
        name = "DNS.WATCH",
        category = DnsCategory.PRIVACY,
        ipAddress = "84.200.69.80",
        dohUrl = null,
        description = "German privacy resolver that keeps no query logs"
    )

    val UNCENSORED_DNS = DnsProvider(
        id = "uncensored_dns",
        name = "UncensoredDNS",
        category = DnsCategory.PRIVACY,
        ipAddress = "91.239.100.100",
        dohUrl = null,
        description = "Danish non-profit resolver without filtering or logging"
    )

    val FREEDNS = DnsProvider(
        id = "freedns",
        name = "FreeDNS",
        category = DnsCategory.STANDARD,
        ipAddress = "45.33.97.5",
        dohUrl = null,
        description = "Community-run public resolver operated by FreeDNS"
    )

    val GCORE = DnsProvider(
        id = "gcore",
        name = "GCore Public DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "95.85.95.85",
        dohUrl = null,
        description = "Anycast public resolver from G-Core Labs"
    )

    val NEUSTAR = DnsProvider(
        id = "neustar",
        name = "Neustar UltraDNS",
        category = DnsCategory.STANDARD,
        ipAddress = "156.154.70.5",
        dohUrl = null,
        description = "Unfiltered UltraDNS public resolver"
    )

    val NEUSTAR_THREAT = DnsProvider(
        id = "neustar_threat",
        name = "Neustar Threat Protection",
        category = DnsCategory.PRIVACY,
        ipAddress = "156.154.70.2",
        dohUrl = null,
        description = "UltraDNS resolver that blocks malware and phishing domains"
    )

    val NEUSTAR_FAMILY = DnsProvider(
        id = "neustar_family",
        name = "Neustar Family Secure",
        category = DnsCategory.FAMILY,
        ipAddress = "156.154.70.3",
        dohUrl = null,
        description = "UltraDNS resolver that blocks malware and adult content"
    )

    val YANDEX = DnsProvider(
        id = "yandex",
        name = "Yandex DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "77.88.8.8",
        dohUrl = null,
        description = "Public resolver from Yandex with global anycast coverage"
    )

    val VERISIGN = DnsProvider(
        id = "verisign",
        name = "Verisign Public DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "64.6.64.6",
        dohUrl = null,
        description = "Historic no-log resolver focused on long-term stability"
    )

    val CONTROLD = DnsProvider(
        id = "controld",
        name = "Control D (Free DNS)",
        category = DnsCategory.PRIVACY,
        ipAddress = "76.76.2.0",
        dohUrl = "https://freedns.controld.com/p0",
        description = "Free anycast resolver; p1-p3 add malware, ad and social filtering"
    )

    val SAFEDNS = DnsProvider(
        id = "safedns",
        name = "SafeDNS",
        category = DnsCategory.FAMILY,
        ipAddress = "195.46.39.39",
        dohUrl = null,
        description = "Public SafeDNS resolver with malware and adult content filtering"
    )

    val LEVEL3 = DnsProvider(
        id = "level3",
        name = "Level3 (CenturyLink)",
        category = DnsCategory.STANDARD,
        ipAddress = "205.171.3.66",
        dohUrl = null,
        description = "Long-running anycast resolver from CenturyLink/Level3"
    )

    val DYN = DnsProvider(
        id = "dyn",
        name = "Oracle Dyn DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "216.146.35.35",
        dohUrl = null,
        description = "Oracle Dyn public anycast resolver"
    )

    val FLASHSTART = DnsProvider(
        id = "flashstart",
        name = "FlashStart",
        category = DnsCategory.PRIVACY,
        ipAddress = "185.236.104.104",
        dohUrl = null,
        description = "Cloud-based resolver that blocks malware, phishing and botnets"
    )

    val HE = DnsProvider(
        id = "he",
        name = "Hurricane Electric",
        category = DnsCategory.STANDARD,
        ipAddress = "74.82.42.42",
        dohUrl = "https://ordns.he.net/dns-query",
        description = "IPv6-native public resolver from Hurricane Electric"
    )

    val VERIZON = DnsProvider(
        id = "verizon",
        name = "Verizon DNS",
        category = DnsCategory.STANDARD,
        ipAddress = "4.2.2.1",
        dohUrl = null,
        description = "Recursive anycast resolver operated by Verizon"
    )

    val ADGUARD_UNFILTERED = DnsProvider(
        id = "adguard_unfiltered",
        name = "AdGuard DNS (Unfiltered)",
        category = DnsCategory.PRIVACY,
        ipAddress = "94.140.14.140",
        dohUrl = "https://unfiltered.adguard-dns.com/dns-query",
        description = "AdGuard's no-filtering resolver for privacy without blocking",
        iconRes = R.drawable.ic_dns_adguard
    )

    val ADGUARD_DOQ = DnsProvider(
        id = "adguard_doq",
        name = "AdGuard (DoQ)",
        category = DnsCategory.PRIVACY,
        ipAddress = "94.140.14.14",
        dohUrl = "quic://dns.adguard-dns.com",
        description = "AdGuard ad-blocking DNS over QUIC",
        iconRes = R.drawable.ic_dns_adguard
    )

    val QUAD9_UNFILTERED = DnsProvider(
        id = "quad9_unfiltered",
        name = "Quad9 (Unfiltered)",
        category = DnsCategory.PRIVACY,
        ipAddress = "9.9.9.10",
        dohUrl = "https://dns10.quad9.net/dns-query",
        description = "Quad9 without threat blocking, for full DNSSEC resolution",
        iconRes = R.drawable.ic_dns_quad9
    )

    val CLEANBROWSING_SECURITY = DnsProvider(
        id = "cleanbrowsing_security",
        name = "CleanBrowsing Security",
        category = DnsCategory.FAMILY,
        ipAddress = "185.228.168.9",
        dohUrl = "https://doh.cleanbrowsing.org/doh/security-filter/",
        description = "CleanBrowsing tier that blocks phishing, malware and spyware"
    )

    val DNSFORFAMILY = DnsProvider(
        id = "dnsforfamily",
        name = "DNS For Family",
        category = DnsCategory.FAMILY,
        ipAddress = "94.130.180.225",
        dohUrl = "https://dns-doh.dnsforfamily.com/dns-query",
        description = "Volunteer-run resolver that filters adult content for families"
    )

    val DNSBUNKER = DnsProvider(
        id = "dnsbunker",
        name = "DNSBunker",
        category = DnsCategory.PRIVACY,
        ipAddress = "185.250.250.61",
        dohUrl = "https://dnsbunker.org/dns-query",
        description = "Encrypted DNS from Germany with Hagezi ad, tracker & threat blocking",
        iconRes = R.drawable.ic_dns_dnsbunker
    )

    val DNSBUNKER_DOQ = DnsProvider(
        id = "dnsbunker_doq",
        name = "DNSBunker (DoQ)",
        category = DnsCategory.PRIVACY,
        ipAddress = "185.250.250.61",
        dohUrl = "quic://dnsbunker.org",
        description = "DNS over QUIC from Germany with Hagezi ad & threat blocking",
        iconRes = R.drawable.ic_dns_dnsbunker
    )

    val CLOUDFLARE_H3 = DnsProvider(
        id = "cloudflare_h3",
        name = "Cloudflare (HTTP/3)",
        category = DnsCategory.PRIVACY,
        ipAddress = "1.1.1.1",
        dohUrl = "h3://cloudflare-dns.com/dns-query",
        description = "Next-gen DNS over HTTP/3 (QUIC) by Cloudflare",
        iconRes = R.drawable.ic_dns_cloudflare
    )

    val GOOGLE_H3 = DnsProvider(
        id = "google_h3",
        name = "Google (HTTP/3)",
        category = DnsCategory.STANDARD,
        ipAddress = "8.8.8.8",
        dohUrl = "h3://dns.google/dns-query",
        description = "Fast DNS over HTTP/3 by Google",
        iconRes = R.drawable.ic_brand_google
    )

    val ADGUARD_STAMP = DnsProvider(
        id = "adguard_stamp",
        name = "AdGuard (DNS Stamp)",
        category = DnsCategory.PRIVACY,
        ipAddress = "94.140.14.14",
        dohUrl = "sdns://BAEAAAAAAAAADDk0LjE0MC4xNC4xNAATZG5zLmFkZ3VhcmQtZG5zLmNvbQ",
        description = "AdGuard DNS loaded from official DNS Stamp (sdns://)",
        iconRes = R.drawable.ic_dns_adguard
    )

    val CLOUDFLARE_STAMP = DnsProvider(
        id = "cloudflare_stamp",
        name = "Cloudflare (DNS Stamp)",
        category = DnsCategory.PRIVACY,
        ipAddress = "1.1.1.1",
        dohUrl = "sdns://AgMAAAAAAAAABzEuMS4xLjEAEmNsb3VkZmxhcmUtZG5zLmNvbQovZG5zLXF1ZXJ5",
        description = "Cloudflare DNS loaded from official DNS Stamp (sdns://)",
        iconRes = R.drawable.ic_dns_cloudflare
    )

    val ALL_PROVIDERS = listOf(
        SYSTEM,
        ADGUARD,
        ADGUARD_DOQ,
        ADGUARD_STAMP,
        ADGUARD_UNFILTERED,
        CLEANBROWSING_SECURITY,
        CLOUDFLARE,
        CLOUDFLARE_H3,
        CLOUDFLARE_STAMP,
        CLOUDFLARE_ODOH,
        CLOUDFLARE_FAMILY,
        COMODO_SECURE,
        CONTROLD,
        DNS_WATCH,
        DNSBUNKER,
        DNSBUNKER_DOQ,
        DNSFORFAMILY,
        DYN,
        FLASHSTART,
        FREEDNS,
        GCORE,
        GOOGLE,
        GOOGLE_H3,
        HE,
        LEVEL3,
        NEUSTAR,
        NEUSTAR_FAMILY,
        NEUSTAR_THREAT,
        OPENDNS,
        OPENDNS_FAMILY,
        QUAD9,
        QUAD9_DOQ,
        QUAD9_UNFILTERED,
        SAFEDNS,
        UNCENSORED_DNS,
        VERISIGN,
        VERIZON,
        YANDEX
    )

    fun getById(id: String): DnsProvider? = ALL_PROVIDERS.find { it.id == id }

    fun getByIp(ip: String): DnsProvider? = ALL_PROVIDERS.find { it.ipAddress == ip }

    fun getSecondaryIp(provider: DnsProvider): String? = when (provider.id) {
        QUAD9.id, QUAD9_DOQ.id -> "149.112.112.112"
        QUAD9_UNFILTERED.id -> "149.112.112.10"
        CLOUDFLARE.id, CLOUDFLARE_H3.id, CLOUDFLARE_STAMP.id, CLOUDFLARE_ODOH.id -> "1.0.0.1"
        CLOUDFLARE_FAMILY.id -> "1.0.0.3"
        ADGUARD.id, ADGUARD_STAMP.id -> "94.140.14.15"
        ADGUARD_DOQ.id -> "94.140.14.15"
        ADGUARD_UNFILTERED.id -> "94.140.14.141"
        GOOGLE.id, GOOGLE_H3.id -> "8.8.4.4"
        OPENDNS.id -> "208.67.220.220"
        OPENDNS_FAMILY.id -> "208.67.220.123"
        COMODO_SECURE.id -> "8.20.247.20"
        CONTROLD.id -> "76.76.10.0"
        DNS_WATCH.id -> "84.200.70.40"
        UNCENSORED_DNS.id -> "89.233.43.71"
        FREEDNS.id -> "37.235.1.177"
        GCORE.id -> "2.56.220.2"
        NEUSTAR.id -> "156.154.71.5"
        NEUSTAR_THREAT.id -> "156.154.71.2"
        NEUSTAR_FAMILY.id -> "156.154.71.3"
        YANDEX.id -> "77.88.8.2"
        VERISIGN.id -> "64.6.65.6"
        DNSBUNKER.id, DNSBUNKER_DOQ.id -> "185.250.250.62"
        DNSFORFAMILY.id -> "78.47.64.161"
        DYN.id -> "216.146.36.36"
        FLASHSTART.id -> "185.236.105.105"
        LEVEL3.id -> "205.171.202.166"
        SAFEDNS.id -> "195.46.39.40"
        VERIZON.id -> "4.2.2.2"
        CLEANBROWSING_SECURITY.id -> "185.228.169.9"
        else -> null
    }
}
