package com.encrypteddns.app.data.entities

/**
 * Snapshot of the live-verified resolver directory published upstream.
 *
 * Every endpoint in the upstream list answered a real DNS query when it was
 * verified, which is why this catalogue is safe to offer as one-tap choices.
 */
data class PrivateDnsHost(
    val providerId: String,
    val providerName: String,
    val providerWebsite: String,
    val privacy: String,
    val host: String,
    val label: String,
    val protocol: String,
    val filters: List<String>,
    val region: String,
    val dohUrl: String?,
    val ipv4: List<String>,
    val notes: String?
) {
    /** Android Private DNS needs a DoT hostname, so DoH-only rows are not selectable. */
    val supportsDot: Boolean get() = protocol == "dot" || protocol == "dot+doh"
    val supportsDoh: Boolean get() = protocol == "doh" || protocol == "dot+doh"
}

data class PrivateDnsProvider(
    val id: String,
    val name: String,
    val website: String,
    val privacy: String,
    val notes: String?,
    val hosts: List<PrivateDnsHost>
)

enum class PrivateDnsMode { OFF, AUTOMATIC, HOSTNAME, CUSTOM }

object PrivateDnsCatalog {
    const val UPDATED = "2026-12-10"
    const val SOURCE_JSON_URL = "https://iamtanzir.github.io/DNS-Server-List/data/dns-servers.json"
    const val SOURCE_JSON_FALLBACK_URL =
        "https://raw.githubusercontent.com/iamtanzir/DNS-Server-List/main/data/dns-servers.json"

    /** Resolver used by the Android-style "Automatic" mode. */
    const val AUTOMATIC_HOST = "1dot1dot1dot1.cloudflare-dns.com"
    const val AUTOMATIC_DOH_URL = "https://1dot1dot1dot1.cloudflare-dns.com/dns-query"

    val providers: List<PrivateDnsProvider> = listOf(
        PrivateDnsProvider(
            id = "cloudflare",
            name = "Cloudflare",
            website = "https://1.1.1.1/dns",
            privacy = "minimal-log",
            notes = "Anycast, one of the fastest public resolvers. Logs are anonymised and kept for 24h.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "cloudflare",
                    providerName = "Cloudflare",
                    providerWebsite = "https://1.1.1.1/dns",
                    privacy = "minimal-log",
                    host = "1dot1dot1dot1.cloudflare-dns.com",
                    label = "Standard (unfiltered)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://1dot1dot1dot1.cloudflare-dns.com/dns-query",
                    ipv4 = listOf("1.1.1.1", "1.0.0.1"),
                    notes = "Android Private DNS favourite"
                ),
                PrivateDnsHost(
                    providerId = "cloudflare",
                    providerName = "Cloudflare",
                    providerWebsite = "https://1.1.1.1/dns",
                    privacy = "minimal-log",
                    host = "one.one.one.one",
                    label = "1.1.1.1 alias",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://one.one.one.one/dns-query",
                    ipv4 = listOf("1.1.1.1", "1.0.0.1"),
                    notes = "Same service as 1dot1dot1dot1"
                ),
                PrivateDnsHost(
                    providerId = "cloudflare",
                    providerName = "Cloudflare",
                    providerWebsite = "https://1.1.1.1/dns",
                    privacy = "minimal-log",
                    host = "family.cloudflare-dns.com",
                    label = "Malware + Adult blocking",
                    protocol = "dot+doh",
                    filters = listOf("malware", "adult"),
                    region = "global",
                    dohUrl = "https://family.cloudflare-dns.com/dns-query",
                    ipv4 = listOf("1.1.1.3", "1.0.0.3"),
                    notes = "Blocks malware + adult content"
                ),
                PrivateDnsHost(
                    providerId = "cloudflare",
                    providerName = "Cloudflare",
                    providerWebsite = "https://1.1.1.1/dns",
                    privacy = "minimal-log",
                    host = "security.cloudflare-dns.com",
                    label = "Malware blocking only",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://security.cloudflare-dns.com/dns-query",
                    ipv4 = listOf("1.1.1.2", "1.0.0.2"),
                    notes = "Blocks malware + phishing"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "google",
            name = "Google Public DNS",
            website = "https://developers.google.com/speed/public-dns",
            privacy = "minimal-log",
            notes = "Anycast; the 8.8.8.8 / 8.8.4.4 service. Logs are temporary and anonymised.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "google",
                    providerName = "Google Public DNS",
                    providerWebsite = "https://developers.google.com/speed/public-dns",
                    privacy = "minimal-log",
                    host = "dns.google",
                    label = "Standard (unfiltered)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns.google/dns-query",
                    ipv4 = listOf("8.8.8.8", "8.8.4.4"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "quad9",
            name = "Quad9",
            website = "https://www.quad9.net",
            privacy = "no-log",
            notes = "Swiss non-profit; blocks known-malicious domains by default. No personal data logged.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "quad9",
                    providerName = "Quad9",
                    providerWebsite = "https://www.quad9.net",
                    privacy = "no-log",
                    host = "dns.quad9.net",
                    label = "Standard (blocks malware)",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://dns.quad9.net/dns-query",
                    ipv4 = listOf("9.9.9.9", "149.112.112.112"),
                    notes = "DoH needs HTTP/2 — fine in browsers"
                ),
                PrivateDnsHost(
                    providerId = "quad9",
                    providerName = "Quad9",
                    providerWebsite = "https://www.quad9.net",
                    privacy = "no-log",
                    host = "dns9.quad9.net",
                    label = "Unfiltered + ECS",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns9.quad9.net/dns-query",
                    ipv4 = listOf("9.9.9.9", "149.112.112.9"),
                    notes = "No blocking; sends EDNS Client Subnet for better CDN routing"
                ),
                PrivateDnsHost(
                    providerId = "quad9",
                    providerName = "Quad9",
                    providerWebsite = "https://www.quad9.net",
                    privacy = "no-log",
                    host = "dns10.quad9.net",
                    label = "Unfiltered (no blocking)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns10.quad9.net/dns-query",
                    ipv4 = listOf("9.9.9.10", "149.112.112.10"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "quad9",
                    providerName = "Quad9",
                    providerWebsite = "https://www.quad9.net",
                    privacy = "no-log",
                    host = "dns11.quad9.net",
                    label = "Blocks malware + ECS",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://dns11.quad9.net/dns-query",
                    ipv4 = listOf("9.9.9.11", "149.112.112.11"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "adguard",
            name = "AdGuard DNS",
            website = "https://adguard-dns.com",
            privacy = "no-log",
            notes = "Blocks ads and trackers at the DNS level. Free, no account.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "dns.adguard-dns.com",
                    label = "Default (ad-blocking)",
                    protocol = "dot+doh",
                    filters = listOf("ads"),
                    region = "global",
                    dohUrl = "https://dns.adguard-dns.com/dns-query",
                    ipv4 = listOf("94.140.14.14", "94.140.15.15"),
                    notes = "Most popular ad-blocking resolver"
                ),
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "dns-family.adguard.com",
                    label = "Family Protection",
                    protocol = "dot+doh",
                    filters = listOf("ads", "adult"),
                    region = "global",
                    dohUrl = "https://dns-family.adguard.com/dns-query",
                    ipv4 = listOf("94.140.14.15", "94.140.15.16"),
                    notes = "Ads + adult; SafeSearch enforced"
                ),
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "dns-unfiltered.adguard.com",
                    label = "Non-filtering",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns-unfiltered.adguard.com/dns-query",
                    ipv4 = listOf("94.140.14.140", "94.140.14.141"),
                    notes = "No blocking"
                ),
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "family.adguard-dns.com",
                    label = "Family Protection (new hostname)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "adult"),
                    region = "global",
                    dohUrl = "https://family.adguard-dns.com/dns-query",
                    ipv4 = listOf("94.140.14.15", "94.140.15.16"),
                    notes = "Ads + adult; SafeSearch enforced"
                ),
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "unfiltered.adguard-dns.com",
                    label = "Non-filtering (new hostname)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://unfiltered.adguard-dns.com/dns-query",
                    ipv4 = listOf("94.140.14.140", "94.140.14.141"),
                    notes = "No blocking"
                ),
                PrivateDnsHost(
                    providerId = "adguard",
                    providerName = "AdGuard DNS",
                    providerWebsite = "https://adguard-dns.com",
                    privacy = "no-log",
                    host = "dns.adguard.com",
                    label = "Legacy hostname (ad-blocking)",
                    protocol = "dot+doh",
                    filters = listOf("ads"),
                    region = "global",
                    dohUrl = "https://dns.adguard.com/dns-query",
                    ipv4 = listOf("94.140.14.14", "94.140.15.15"),
                    notes = "Old alias — still works"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "kahfguard",
            name = "Kahf Guard (KahfDNS)",
            website = "https://kahfguard.com/",
            privacy = "minimal-log",
            notes = "Family/halal filter: ads, trackers, malware, adult and gambling blocked, SafeSearch enforced. Query logs auto-delete within 48h. No account needed.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "kahfguard",
                    providerName = "Kahf Guard (KahfDNS)",
                    providerWebsite = "https://kahfguard.com/",
                    privacy = "minimal-log",
                    host = "low.kahfguard.com",
                    label = "Low — blocks harmful & inappropriate sites",
                    protocol = "dot+doh",
                    filters = listOf("malware", "adult"),
                    region = "global",
                    dohUrl = "https://low.kahfguard.com/dns-query",
                    ipv4 = listOf("203.190.10.120"),
                    notes = "Lightest level: known harmful, dangerous and explicitly inappropriate websites. DoT, DoH and DoH3 available."
                ),
                PrivateDnsHost(
                    providerId = "kahfguard",
                    providerName = "Kahf Guard (KahfDNS)",
                    providerWebsite = "https://kahfguard.com/",
                    privacy = "minimal-log",
                    host = "medium.kahfguard.com",
                    label = "Medium — family filter (ads, malware, adult, gambling)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware", "adult"),
                    region = "global",
                    dohUrl = "https://medium.kahfguard.com/dns-query",
                    ipv4 = listOf("203.190.10.120"),
                    notes = "Recommended. Everything in Low plus enforced SafeSearch on Google & Bing. DoQ and DoH3 also available."
                ),
                PrivateDnsHost(
                    providerId = "kahfguard",
                    providerName = "Kahf Guard (KahfDNS)",
                    providerWebsite = "https://kahfguard.com/",
                    privacy = "minimal-log",
                    host = "high.kahfguard.com",
                    label = "High — strongest filter (YouTube Restricted Mode)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware", "adult"),
                    region = "global",
                    dohUrl = "https://high.kahfguard.com/dns-query",
                    ipv4 = listOf("203.190.10.120"),
                    notes = "Everything in Medium plus YouTube Restricted Mode and comments disabled. Best for children's devices."
                ),
            )
        ),
        PrivateDnsProvider(
            id = "controld",
            name = "ControlD (Free DNS)",
            website = "https://controld.com",
            privacy = "minimal-log",
            notes = "Free managed DNS tiers; no account required. p3 is the only free resolver that also blocks social media.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "p0.freedns.controld.com",
                    label = "Non-filtering",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/p0",
                    ipv4 = listOf("76.76.2.0", "76.76.10.0"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "p1.freedns.controld.com",
                    label = "Block malware",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/p1",
                    ipv4 = listOf("76.76.2.1", "76.76.10.1"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "p2.freedns.controld.com",
                    label = "Block malware + ads",
                    protocol = "dot+doh",
                    filters = listOf("malware", "ads"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/p2",
                    ipv4 = listOf("76.76.2.2", "76.76.10.2"),
                    notes = "Strongest free tier for blocking in-app ads"
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "p3.freedns.controld.com",
                    label = "Block malware + ads + social",
                    protocol = "dot+doh",
                    filters = listOf("malware", "ads", "social"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/p3",
                    ipv4 = listOf("76.76.2.3", "76.76.10.3"),
                    notes = "Also blocks TikTok/Instagram/Facebook entirely — use ShortsGuard if you need those apps"
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "family.freedns.controld.com",
                    label = "Family Friendly",
                    protocol = "dot+doh",
                    filters = listOf("malware", "ads", "adult"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/family",
                    ipv4 = listOf("76.76.2.4", "76.76.10.4"),
                    notes = "Malware, ads and adult content blocked"
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "uncensored.freedns.controld.com",
                    label = "Uncensored",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/uncensored",
                    ipv4 = listOf("76.76.2.5", "76.76.10.5"),
                    notes = "No filtering"
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "x-oisd.freedns.controld.com",
                    label = "OISD Full blocklist",
                    protocol = "dot+doh",
                    filters = listOf("malware", "ads"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/x-oisd",
                    ipv4 = listOf("76.76.2.32", "76.76.10.32"),
                    notes = "OISD full list: ads, trackers, phishing with few false positives"
                ),
                PrivateDnsHost(
                    providerId = "controld",
                    providerName = "ControlD (Free DNS)",
                    providerWebsite = "https://controld.com",
                    privacy = "minimal-log",
                    host = "x-oisd-basic.freedns.controld.com",
                    label = "OISD Basic blocklist",
                    protocol = "dot+doh",
                    filters = listOf("malware", "ads"),
                    region = "global",
                    dohUrl = "https://freedns.controld.com/x-oisd-basic",
                    ipv4 = listOf("76.76.2.33", "76.76.10.33"),
                    notes = "Smaller OISD variant focused on ads and mobile app ads"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "mullvad",
            name = "Mullvad DNS",
            website = "https://mullvad.net/en/help/dns",
            privacy = "no-log",
            notes = "From the Mullvad VPN team. No-log, no account required.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "doh.mullvad.net",
                    label = "Non-filtering",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://doh.mullvad.net/dns-query",
                    ipv4 = listOf("194.242.2.2", "194.242.2.3"),
                    notes = "Also answers DoT on port 853"
                ),
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "adblock.doh.mullvad.net",
                    label = "Ad-blocking",
                    protocol = "dot+doh",
                    filters = listOf("ads"),
                    region = "global",
                    dohUrl = "https://adblock.doh.mullvad.net/dns-query",
                    ipv4 = listOf("194.242.2.4", "194.242.2.5"),
                    notes = "Blocks ads & trackers"
                ),
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "base.dns.mullvad.net",
                    label = "Base — ads, trackers & malware",
                    protocol = "dot",
                    filters = listOf("ads", "malware"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf("194.242.2.4"),
                    notes = "Blocks ads, trackers and malware"
                ),
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "extended.dns.mullvad.net",
                    label = "Extended — base + adult, gambling, social",
                    protocol = "dot",
                    filters = listOf("ads", "malware", "adult", "social"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf("194.242.2.5"),
                    notes = "Adds adult, gambling and social media blocking"
                ),
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "family.dns.mullvad.net",
                    label = "Family — extended + SafeSearch",
                    protocol = "dot",
                    filters = listOf("ads", "malware", "adult", "social"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf("194.242.2.6"),
                    notes = "Extended filtering plus SafeSearch enforcement"
                ),
                PrivateDnsHost(
                    providerId = "mullvad",
                    providerName = "Mullvad DNS",
                    providerWebsite = "https://mullvad.net/en/help/dns",
                    privacy = "no-log",
                    host = "all.dns.mullvad.net",
                    label = "All — every category blocked",
                    protocol = "dot",
                    filters = listOf("ads", "malware", "adult", "social"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf("194.242.2.9"),
                    notes = "Blocks ads, trackers, malware, adult, gambling and social media"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "nextdns",
            name = "NextDNS",
            website = "https://nextdns.io",
            privacy = "minimal-log",
            notes = "Freemium, configurable blocklists. Public endpoints work without an account; create one for custom filters.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "nextdns",
                    providerName = "NextDNS",
                    providerWebsite = "https://nextdns.io",
                    privacy = "minimal-log",
                    host = "dns.nextdns.io",
                    label = "Ultra-low latency",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns.nextdns.io",
                    ipv4 = listOf(),
                    notes = "Add your profile ID: https://dns.nextdns.io/<id>"
                ),
                PrivateDnsHost(
                    providerId = "nextdns",
                    providerName = "NextDNS",
                    providerWebsite = "https://nextdns.io",
                    privacy = "minimal-log",
                    host = "anycast.dns.nextdns.io",
                    label = "Anycast",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://anycast.dns.nextdns.io",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "cleanbrowsing",
            name = "CleanBrowsing",
            website = "https://cleanbrowsing.org",
            privacy = "minimal-log",
            notes = "US-based family/security filters. The DoH endpoint needs its filter path — the bare doh.cleanbrowsing.org host does not work.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "cleanbrowsing",
                    providerName = "CleanBrowsing",
                    providerWebsite = "https://cleanbrowsing.org",
                    privacy = "minimal-log",
                    host = "family-filter-dns.cleanbrowsing.org",
                    label = "Family Filter",
                    protocol = "dot+doh",
                    filters = listOf("adult", "malware"),
                    region = "global",
                    dohUrl = "https://doh.cleanbrowsing.org/doh/family-filter/",
                    ipv4 = listOf("185.228.168.168", "185.228.169.168"),
                    notes = "Blocks adult content, mixed-content sites and proxies"
                ),
                PrivateDnsHost(
                    providerId = "cleanbrowsing",
                    providerName = "CleanBrowsing",
                    providerWebsite = "https://cleanbrowsing.org",
                    privacy = "minimal-log",
                    host = "adult-filter-dns.cleanbrowsing.org",
                    label = "Adult Filter",
                    protocol = "dot+doh",
                    filters = listOf("adult"),
                    region = "global",
                    dohUrl = "https://doh.cleanbrowsing.org/doh/adult-filter/",
                    ipv4 = listOf("185.228.168.10", "185.228.169.11"),
                    notes = "Blocks adult content only"
                ),
                PrivateDnsHost(
                    providerId = "cleanbrowsing",
                    providerName = "CleanBrowsing",
                    providerWebsite = "https://cleanbrowsing.org",
                    privacy = "minimal-log",
                    host = "security-filter-dns.cleanbrowsing.org",
                    label = "Security Filter",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://doh.cleanbrowsing.org/doh/security-filter/",
                    ipv4 = listOf("185.228.168.9", "185.228.169.9"),
                    notes = "Blocks phishing, malware and C2 domains"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "opendns",
            name = "OpenDNS (Cisco Umbrella)",
            website = "https://www.opendns.com",
            privacy = "minimal-log",
            notes = "Cisco-owned free service. Standard tier blocks known phishing/malware domains.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "opendns",
                    providerName = "OpenDNS (Cisco Umbrella)",
                    providerWebsite = "https://www.opendns.com",
                    privacy = "minimal-log",
                    host = "dns.opendns.com",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "global",
                    dohUrl = "https://doh.opendns.com/dns-query",
                    ipv4 = listOf("208.67.222.222", "208.67.220.220"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "opendns",
                    providerName = "OpenDNS (Cisco Umbrella)",
                    providerWebsite = "https://www.opendns.com",
                    privacy = "minimal-log",
                    host = "familyshield.opendns.com",
                    label = "FamilyShield (adult blocking)",
                    protocol = "dot+doh",
                    filters = listOf("malware", "adult"),
                    region = "global",
                    dohUrl = "https://doh.familyshield.opendns.com/dns-query",
                    ipv4 = listOf("208.67.222.123", "208.67.220.123"),
                    notes = "Family-safe OpenDNS tier"
                ),
                PrivateDnsHost(
                    providerId = "opendns",
                    providerName = "OpenDNS (Cisco Umbrella)",
                    providerWebsite = "https://www.opendns.com",
                    privacy = "minimal-log",
                    host = "sandbox.opendns.com",
                    label = "Sandbox (unfiltered)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://doh.sandbox.opendns.com/dns-query",
                    ipv4 = listOf("208.67.222.2", "208.67.220.2"),
                    notes = "No filtering, useful as a baseline"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dnssb",
            name = "DNS.SB",
            website = "https://dns.sb",
            privacy = "no-log",
            notes = "Privacy-first anycast resolver from Hong Kong. No logging, no filtering.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dnssb",
                    providerName = "DNS.SB",
                    providerWebsite = "https://dns.sb",
                    privacy = "no-log",
                    host = "dot.sb",
                    label = "DoT",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "hong-kong",
                    dohUrl = null,
                    ipv4 = listOf("185.222.222.222", "45.11.45.11"),
                    notes = "Also answers DoH at https://doh.sb/dns-query"
                ),
                PrivateDnsHost(
                    providerId = "dnssb",
                    providerName = "DNS.SB",
                    providerWebsite = "https://dns.sb",
                    privacy = "no-log",
                    host = "doh.sb",
                    label = "DoH",
                    protocol = "doh",
                    filters = listOf("none"),
                    region = "hong-kong",
                    dohUrl = "https://doh.sb/dns-query",
                    ipv4 = listOf("185.222.222.222", "45.11.45.11"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "wikimedia",
            name = "Wikimedia DNS",
            website = "https://wikimedia-dns.org",
            privacy = "no-log",
            notes = "Run by the Wikimedia Foundation. No logging, DNSSEC-validating, anycast.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "wikimedia",
                    providerName = "Wikimedia DNS",
                    providerWebsite = "https://wikimedia-dns.org",
                    privacy = "no-log",
                    host = "wikimedia-dns.org",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://wikimedia-dns.org/dns-query",
                    ipv4 = listOf("185.71.138.138"),
                    notes = "Non-profit infrastructure"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "he",
            name = "Hurricane Electric",
            website = "https://dns.he.net",
            privacy = "minimal-log",
            notes = "Long-running free anycast resolver from Hurricane Electric (AS6939).",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "he",
                    providerName = "Hurricane Electric",
                    providerWebsite = "https://dns.he.net",
                    privacy = "minimal-log",
                    host = "ordns.he.net",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://ordns.he.net/dns-query",
                    ipv4 = listOf("74.82.42.42"),
                    notes = "DoH needs HTTP/2"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "yandex",
            name = "Yandex DNS",
            website = "https://dns.yandex.com",
            privacy = "minimal-log",
            notes = "Yandex public resolver; popular in Russia and Central Asia.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "yandex",
                    providerName = "Yandex DNS",
                    providerWebsite = "https://dns.yandex.com",
                    privacy = "minimal-log",
                    host = "common.dot.dns.yandex.net",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "russia",
                    dohUrl = null,
                    ipv4 = listOf("77.88.8.8", "77.88.8.1"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "twnic",
            name = "TWNIC Public DNS",
            website = "https://www.twnic.tw",
            privacy = "unknown",
            notes = "Taiwan Network Information Center public resolver (101.101.101.101).",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "twnic",
                    providerName = "TWNIC Public DNS",
                    providerWebsite = "https://www.twnic.tw",
                    privacy = "unknown",
                    host = "dns.twnic.tw",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "taiwan",
                    dohUrl = "https://dns.twnic.tw/dns-query",
                    ipv4 = listOf("101.101.101.101"),
                    notes = "Best latency in Taiwan / East Asia"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "bebasid",
            name = "BebasDNS (BebasID)",
            website = "https://bebasid.com",
            privacy = "unknown",
            notes = "Indonesian community resolver. Unfiltered, useful for regional latency.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "bebasid",
                    providerName = "BebasDNS (BebasID)",
                    providerWebsite = "https://bebasid.com",
                    privacy = "unknown",
                    host = "dns.bebasid.com",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "indonesia",
                    dohUrl = "https://dns.bebasid.com/dns-query",
                    ipv4 = listOf("103.155.191.184", "51.79.168.220"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "bebasid",
                    providerName = "BebasDNS (BebasID)",
                    providerWebsite = "https://bebasid.com",
                    privacy = "unknown",
                    host = "unfiltered.dns.bebasid.com",
                    label = "Unfiltered",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "indonesia",
                    dohUrl = "https://dns.bebasid.com/dns-query",
                    ipv4 = listOf("103.155.191.184", "51.79.168.220"),
                    notes = "No blocking"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dismail",
            name = "dismail.de DNS",
            website = "https://dismail.de",
            privacy = "no-log",
            notes = "German privacy mail provider's no-log resolver. Two independent servers.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dismail",
                    providerName = "dismail.de DNS",
                    providerWebsite = "https://dismail.de",
                    privacy = "no-log",
                    host = "fdns1.dismail.de",
                    label = "Server 1",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = "https://fdns1.dismail.de/dns-query",
                    ipv4 = listOf("116.203.32.217"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dismail",
                    providerName = "dismail.de DNS",
                    providerWebsite = "https://dismail.de",
                    privacy = "no-log",
                    host = "fdns2.dismail.de",
                    label = "Server 2",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = "https://fdns2.dismail.de/dns-query",
                    ipv4 = listOf("159.69.114.157"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "cira",
            name = "CIRA Canadian Shield",
            website = "https://cira.ca/cira-canadian-shield",
            privacy = "no-log",
            notes = "Run by the Canadian Internet Registration Authority. Three tiers, no logging of personal data.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "cira",
                    providerName = "CIRA Canadian Shield",
                    providerWebsite = "https://cira.ca/cira-canadian-shield",
                    privacy = "no-log",
                    host = "private.canadianshield.cira.ca",
                    label = "Private (privacy-only, no blocking)",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "canada",
                    dohUrl = null,
                    ipv4 = listOf("149.112.121.10", "149.112.122.10"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "cira",
                    providerName = "CIRA Canadian Shield",
                    providerWebsite = "https://cira.ca/cira-canadian-shield",
                    privacy = "no-log",
                    host = "protected.canadianshield.cira.ca",
                    label = "Protected (blocks malware & phishing)",
                    protocol = "dot",
                    filters = listOf("malware"),
                    region = "canada",
                    dohUrl = null,
                    ipv4 = listOf("149.112.121.20", "149.112.122.20"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "cira",
                    providerName = "CIRA Canadian Shield",
                    providerWebsite = "https://cira.ca/cira-canadian-shield",
                    privacy = "no-log",
                    host = "family.canadianshield.cira.ca",
                    label = "Family (Protected + adult blocking)",
                    protocol = "dot",
                    filters = listOf("malware", "adult"),
                    region = "canada",
                    dohUrl = null,
                    ipv4 = listOf("149.112.121.30", "149.112.122.30"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "switch",
            name = "SWITCH DNS",
            website = "https://www.switch.ch",
            privacy = "minimal-log",
            notes = "Operated by SWITCH (Swiss education/research network). DNSSEC-validating.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "switch",
                    providerName = "SWITCH DNS",
                    providerWebsite = "https://www.switch.ch",
                    privacy = "minimal-log",
                    host = "dns.switch.ch",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "switzerland",
                    dohUrl = "https://dns.switch.ch/dns-query",
                    ipv4 = listOf("130.59.31.248", "130.59.31.251"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "nic-cz",
            name = "CZ.NIC ODVR",
            website = "https://odvr.nic.cz",
            privacy = "no-log",
            notes = "Run by CZ.NIC (Czech top-level domain registry). ODVR = Open DNS-over-TLS Resolver.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "nic-cz",
                    providerName = "CZ.NIC ODVR",
                    providerWebsite = "https://odvr.nic.cz",
                    privacy = "no-log",
                    host = "odvr.nic.cz",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "czechia",
                    dohUrl = null,
                    ipv4 = listOf("193.17.47.1", "185.43.135.1"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "iij",
            name = "IIJ Public DNS",
            website = "https://public.dns.iij.jp",
            privacy = "unknown",
            notes = "Internet Initiative Japan public resolver; DNSSEC-validating. Low latency in Japan.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "iij",
                    providerName = "IIJ Public DNS",
                    providerWebsite = "https://public.dns.iij.jp",
                    privacy = "unknown",
                    host = "public.dns.iij.jp",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "japan",
                    dohUrl = null,
                    ipv4 = listOf("103.2.57.5", "103.2.57.6"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "alidns",
            name = "AliDNS (Alibaba)",
            website = "https://www.alidns.com",
            privacy = "minimal-log",
            notes = "Alibaba Cloud public resolver; popular in China.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "alidns",
                    providerName = "AliDNS (Alibaba)",
                    providerWebsite = "https://www.alidns.com",
                    privacy = "minimal-log",
                    host = "dns.alidns.com",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "china",
                    dohUrl = "https://dns.alidns.com/dns-query",
                    ipv4 = listOf("223.5.5.5", "223.6.6.6"),
                    notes = "Subject to Chinese law"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dnspod",
            name = "DNSPod Public DNS+",
            website = "https://www.dnspod.cn",
            privacy = "minimal-log",
            notes = "Tencent-owned public resolver (dot.pub / 119.29.29.29).",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dnspod",
                    providerName = "DNSPod Public DNS+",
                    providerWebsite = "https://www.dnspod.cn",
                    privacy = "minimal-log",
                    host = "dot.pub",
                    label = "DoT",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "china",
                    dohUrl = null,
                    ipv4 = listOf("119.29.29.29", "182.254.116.116"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dnspod",
                    providerName = "DNSPod Public DNS+",
                    providerWebsite = "https://www.dnspod.cn",
                    privacy = "minimal-log",
                    host = "doh.pub",
                    label = "DoH",
                    protocol = "doh",
                    filters = listOf("none"),
                    region = "china",
                    dohUrl = "https://doh.pub/dns-query",
                    ipv4 = listOf("119.29.29.29", "182.254.116.116"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "360",
            name = "360 Secure DNS",
            website = "https://www.360.cn",
            privacy = "minimal-log",
            notes = "Qihoo 360 public resolver; security-focused (blocks known-bad domains).",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "360",
                    providerName = "360 Secure DNS",
                    providerWebsite = "https://www.360.cn",
                    privacy = "minimal-log",
                    host = "dot.360.cn",
                    label = "DoT",
                    protocol = "dot",
                    filters = listOf("malware"),
                    region = "china",
                    dohUrl = null,
                    ipv4 = listOf("180.76.76.76"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "360",
                    providerName = "360 Secure DNS",
                    providerWebsite = "https://www.360.cn",
                    privacy = "minimal-log",
                    host = "doh.360.cn",
                    label = "DoH",
                    protocol = "doh",
                    filters = listOf("malware"),
                    region = "china",
                    dohUrl = "https://doh.360.cn/dns-query",
                    ipv4 = listOf("180.76.76.76"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "comss",
            name = "Comss One DNS",
            website = "https://comss.one",
            privacy = "unknown",
            notes = "Operated in Russia; nearest region gives best latency.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "comss",
                    providerName = "Comss One DNS",
                    providerWebsite = "https://comss.one",
                    privacy = "unknown",
                    host = "dns.comss.one",
                    label = "Main server (west)",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "russia",
                    dohUrl = "https://dns.comss.one/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dnsforfamily",
            name = "DNS For Family",
            website = "https://dnsforfamily.com",
            privacy = "unknown",
            notes = "Volunteer-run, family-safe resolver that filters adult content.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dnsforfamily",
                    providerName = "DNS For Family",
                    providerWebsite = "https://dnsforfamily.com",
                    privacy = "unknown",
                    host = "dns-dot.dnsforfamily.com",
                    label = "Family Filter",
                    protocol = "dot",
                    filters = listOf("adult"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dnsforfamily",
                    providerName = "DNS For Family",
                    providerWebsite = "https://dnsforfamily.com",
                    privacy = "unknown",
                    host = "dns-doh.dnsforfamily.com",
                    label = "Family Filter (DoH)",
                    protocol = "doh",
                    filters = listOf("adult"),
                    region = "global",
                    dohUrl = "https://dns-doh.dnsforfamily.com/dns-query",
                    ipv4 = listOf("94.130.180.225", "78.47.64.161"),
                    notes = "DoH-only endpoint for apps that cannot use Android Private DNS"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "blahdns",
            name = "BlahDNS",
            website = "https://blahdns.com",
            privacy = "no-log",
            notes = "Community-run, privacy-focused DoT/DoH. Germany node is live; the old FI/JP nodes are gone.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "blahdns",
                    providerName = "BlahDNS",
                    providerWebsite = "https://blahdns.com",
                    privacy = "no-log",
                    host = "dot-de.blahdns.com",
                    label = "Germany — DoT",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "blahdns",
                    providerName = "BlahDNS",
                    providerWebsite = "https://blahdns.com",
                    privacy = "no-log",
                    host = "doh-de.blahdns.com",
                    label = "Germany — DoH",
                    protocol = "doh",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = "https://doh-de.blahdns.com/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dnsforge",
            name = "DNS Forge",
            website = "https://dnsforge.de",
            privacy = "no-log",
            notes = "Community-run German resolver; blocks advertising and malware.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dnsforge",
                    providerName = "DNS Forge",
                    providerWebsite = "https://dnsforge.de",
                    privacy = "no-log",
                    host = "dnsforge.de",
                    label = "Standard (ad & malware blocking)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "germany",
                    dohUrl = "https://dnsforge.de/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "ffmuc",
            name = "FFMUC DNS",
            website = "https://ffmuc.net",
            privacy = "no-log",
            notes = "Freifunk München community network resolver. No logging.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "ffmuc",
                    providerName = "FFMUC DNS",
                    providerWebsite = "https://ffmuc.net",
                    privacy = "no-log",
                    host = "dot.ffmuc.net",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = "https://doh.ffmuc.net/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "digitale-gesellschaft",
            name = "Digitale Gesellschaft DNS",
            website = "https://digitale-gesellschaft.ch",
            privacy = "no-log",
            notes = "Swiss digital-rights non-profit resolver. No logging.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "digitale-gesellschaft",
                    providerName = "Digitale Gesellschaft DNS",
                    providerWebsite = "https://digitale-gesellschaft.ch",
                    privacy = "no-log",
                    host = "dns.digitale-gesellschaft.ch",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "switzerland",
                    dohUrl = "https://dns.digitale-gesellschaft.ch/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "libredns",
            name = "LibreDNS",
            website = "https://libredns.gr",
            privacy = "no-log",
            notes = "Community-run resolver in Greece. No logs, no filtering.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "libredns",
                    providerName = "LibreDNS",
                    providerWebsite = "https://libredns.gr",
                    privacy = "no-log",
                    host = "dot.libredns.gr",
                    label = "DoT",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "greece",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "libredns",
                    providerName = "LibreDNS",
                    providerWebsite = "https://libredns.gr",
                    privacy = "no-log",
                    host = "doh.libredns.gr",
                    label = "DoH",
                    protocol = "doh",
                    filters = listOf("none"),
                    region = "greece",
                    dohUrl = "https://doh.libredns.gr/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "decloudus",
            name = "DeCloudUs DNS",
            website = "https://decloudus.com",
            privacy = "no-log",
            notes = "US-based decentralized-cloud resolver.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "decloudus",
                    providerName = "DeCloudUs DNS",
                    providerWebsite = "https://decloudus.com",
                    privacy = "no-log",
                    host = "dns.decloudus.com",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "usa",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "ibksturm",
            name = "ibksturm DNS",
            website = "https://ibksturm.at",
            privacy = "unknown",
            notes = "Self-hosted resolver running on a Synology NAS in Germany.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "ibksturm",
                    providerName = "ibksturm DNS",
                    providerWebsite = "https://ibksturm.at",
                    privacy = "unknown",
                    host = "ibksturm.synology.me",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "germany",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = "Personal/self-hosted — may go offline"
                ),
            )
        ),
        PrivateDnsProvider(
            id = "dns-privacy",
            name = "DNS Privacy (Stubby / no-log projects)",
            website = "https://dnsprivacy.org",
            privacy = "no-log",
            notes = "Hosts run by the Unbound/Stubby developers and other no-logging projects. Dead hosts from older versions of this list were removed.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "dns-privacy",
                    providerName = "DNS Privacy (Stubby / no-log projects)",
                    providerWebsite = "https://dnsprivacy.org",
                    privacy = "no-log",
                    host = "getdnsapi.net",
                    label = "Stubby developers — no logging",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dns-privacy",
                    providerName = "DNS Privacy (Stubby / no-log projects)",
                    providerWebsite = "https://dnsprivacy.org",
                    privacy = "no-log",
                    host = "dns.cmrg.net",
                    label = "No logging",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dns-privacy",
                    providerName = "DNS Privacy (Stubby / no-log projects)",
                    providerWebsite = "https://dnsprivacy.org",
                    privacy = "no-log",
                    host = "unicast.censurfridns.dk",
                    label = "No logging",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "denmark",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "dns-privacy",
                    providerName = "DNS Privacy (Stubby / no-log projects)",
                    providerWebsite = "https://dnsprivacy.org",
                    privacy = "no-log",
                    host = "anycast.censurfridns.dk",
                    label = "No logging (anycast)",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "denmark",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "seby",
            name = "Seby DNS",
            website = "https://seby.io",
            privacy = "unknown",
            notes = "Independent public resolver.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "seby",
                    providerName = "Seby DNS",
                    providerWebsite = "https://seby.io",
                    privacy = "unknown",
                    host = "dot.seby.io",
                    label = "Standard",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "rethinkdns",
            name = "Rethink DNS",
            website = "https://www.rethinkdns.com",
            privacy = "no-log",
            notes = "Open-source firewall/DNS. This is the non-filtering public endpoint; the app adds custom blocklists.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "rethinkdns",
                    providerName = "Rethink DNS",
                    providerWebsite = "https://www.rethinkdns.com",
                    privacy = "no-log",
                    host = "max.rethinkdns.com",
                    label = "Non-filtering",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://max.rethinkdns.com/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "tiar",
            name = "Privacy-First DNS (tiar.app)",
            website = "https://tiar.app",
            privacy = "no-log",
            notes = "No logging, no filtering. Operated by tiar.app from Singapore.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "tiar",
                    providerName = "Privacy-First DNS (tiar.app)",
                    providerWebsite = "https://tiar.app",
                    privacy = "no-log",
                    host = "dot.tiar.app",
                    label = "Singapore — DoT",
                    protocol = "dot",
                    filters = listOf("none"),
                    region = "singapore",
                    dohUrl = null,
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "tiar",
                    providerName = "Privacy-First DNS (tiar.app)",
                    providerWebsite = "https://tiar.app",
                    privacy = "no-log",
                    host = "doh.tiar.app",
                    label = "Singapore — DoH",
                    protocol = "doh",
                    filters = listOf("none"),
                    region = "singapore",
                    dohUrl = "https://doh.tiar.app/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "njalla",
            name = "Njalla DNS",
            website = "https://njal.la",
            privacy = "no-log",
            notes = "Privacy-focused registrar's public resolver. No logging, no filtering.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "njalla",
                    providerName = "Njalla DNS",
                    providerWebsite = "https://njal.la",
                    privacy = "no-log",
                    host = "dns.njal.la",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "sweden",
                    dohUrl = "https://dns.njal.la/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "andrews-arnold",
            name = "Andrews & Arnold",
            website = "https://www.aa.net.uk/dns/",
            privacy = "no-log",
            notes = "Independent UK ISP resolver with DNSSEC validation and a published no-logging policy.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "andrews-arnold",
                    providerName = "Andrews & Arnold",
                    providerWebsite = "https://www.aa.net.uk/dns/",
                    privacy = "no-log",
                    host = "dns.aa.net.uk",
                    label = "Standard",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "global",
                    dohUrl = "https://dns.aa.net.uk/dns-query",
                    ipv4 = listOf("217.169.20.22"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "adfilter",
            name = "AdFilter",
            website = "https://adfilter.com/",
            privacy = "no-log",
            notes = "Australian community resolver that blocks ads, trackers and malware with no persistent logs.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "adfilter",
                    providerName = "AdFilter",
                    providerWebsite = "https://adfilter.com/",
                    privacy = "no-log",
                    host = "adl.adfilter.net",
                    label = "Adelaide",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "australia",
                    dohUrl = "https://adl.adfilter.net/dns-query",
                    ipv4 = listOf("103.249.238.124"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "adfilter",
                    providerName = "AdFilter",
                    providerWebsite = "https://adfilter.com/",
                    privacy = "no-log",
                    host = "per.adfilter.net",
                    label = "Perth",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "australia",
                    dohUrl = "https://per.adfilter.net/dns-query",
                    ipv4 = listOf("203.29.241.7"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "adfilter",
                    providerName = "AdFilter",
                    providerWebsite = "https://adfilter.com/",
                    privacy = "no-log",
                    host = "syd.adfilter.net",
                    label = "Sydney",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "australia",
                    dohUrl = "https://syd.adfilter.net/dns-query",
                    ipv4 = listOf("112.213.32.219"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "openbld",
            name = "OpenBLD.net",
            website = "https://openbld.net/",
            privacy = "minimal-log",
            notes = "Anycast DoH/DoT resolvers with ~1M ad, tracker and malware domains blocked. Logs are kept briefly for DDoS mitigation only.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "openbld",
                    providerName = "OpenBLD.net",
                    providerWebsite = "https://openbld.net/",
                    privacy = "minimal-log",
                    host = "ada.openbld.net",
                    label = "ADA (ads, trackers, malware)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "global",
                    dohUrl = "https://ada.openbld.net/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "openbld",
                    providerName = "OpenBLD.net",
                    providerWebsite = "https://openbld.net/",
                    privacy = "minimal-log",
                    host = "ric.openbld.net",
                    label = "RIC (relaxed filtering)",
                    protocol = "dot+doh",
                    filters = listOf("ads"),
                    region = "global",
                    dohUrl = "https://ric.openbld.net/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "joindns4",
            name = "JoinDNS4.eu",
            website = "https://joindns4.eu/",
            privacy = "no-log",
            notes = "European non-profit DNS4EU service with protective, ad-blocking, child-safe and unfiltered tiers.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "joindns4",
                    providerName = "JoinDNS4.eu",
                    providerWebsite = "https://joindns4.eu/",
                    privacy = "no-log",
                    host = "protective.joindns4.eu",
                    label = "Protective (malware & phishing)",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "europe",
                    dohUrl = "https://protective.joindns4.eu/dns-query",
                    ipv4 = listOf("86.54.11.1", "86.54.11.201"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "joindns4",
                    providerName = "JoinDNS4.eu",
                    providerWebsite = "https://joindns4.eu/",
                    privacy = "no-log",
                    host = "child.joindns4.eu",
                    label = "Child (malware & adult)",
                    protocol = "dot+doh",
                    filters = listOf("malware", "adult"),
                    region = "europe",
                    dohUrl = "https://child.joindns4.eu/dns-query",
                    ipv4 = listOf("86.54.11.12", "86.54.11.212"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "joindns4",
                    providerName = "JoinDNS4.eu",
                    providerWebsite = "https://joindns4.eu/",
                    privacy = "no-log",
                    host = "noads.joindns4.eu",
                    label = "No ads (malware & ads)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "europe",
                    dohUrl = "https://noads.joindns4.eu/dns-query",
                    ipv4 = listOf("86.54.11.13", "86.54.11.213"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "joindns4",
                    providerName = "JoinDNS4.eu",
                    providerWebsite = "https://joindns4.eu/",
                    privacy = "no-log",
                    host = "child-noads.joindns4.eu",
                    label = "Child + no ads",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware", "adult"),
                    region = "europe",
                    dohUrl = "https://child-noads.joindns4.eu/dns-query",
                    ipv4 = listOf("86.54.11.11", "86.54.11.211"),
                    notes = ""
                ),
                PrivateDnsHost(
                    providerId = "joindns4",
                    providerName = "JoinDNS4.eu",
                    providerWebsite = "https://joindns4.eu/",
                    privacy = "no-log",
                    host = "unfiltered.joindns4.eu",
                    label = "Unfiltered",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "europe",
                    dohUrl = "https://unfiltered.joindns4.eu/dns-query",
                    ipv4 = listOf("86.54.11.100", "86.54.11.200"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "applied-privacy",
            name = "Applied Privacy",
            website = "https://www.applied-privacy.net/",
            privacy = "no-log",
            notes = "Austrian privacy project offering a no-log DoH and DoT resolver.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "applied-privacy",
                    providerName = "Applied Privacy",
                    providerWebsite = "https://www.applied-privacy.net/",
                    privacy = "no-log",
                    host = "dot1.applied-privacy.net",
                    label = "DoT / DoH",
                    protocol = "dot+doh",
                    filters = listOf("none"),
                    region = "europe",
                    dohUrl = "https://doh.applied-privacy.net/query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "cert-ee",
            name = "CERT-EE DNS",
            website = "https://www.cert.ee/",
            privacy = "no-log",
            notes = "Estonian CERT public resolver that blocks malware and phishing domains.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "cert-ee",
                    providerName = "CERT-EE DNS",
                    providerWebsite = "https://www.cert.ee/",
                    privacy = "no-log",
                    host = "dns.cert.ee",
                    label = "Malware & phishing blocking",
                    protocol = "dot+doh",
                    filters = listOf("malware"),
                    region = "europe",
                    dohUrl = "https://dns.cert.ee/dns-query",
                    ipv4 = listOf(),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "onedns",
            name = "OneDNS",
            website = "https://www.onedns.net/",
            privacy = "unknown",
            notes = "Chinese public resolver with ad and malware filtering. DoH is served on 443.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "onedns",
                    providerName = "OneDNS",
                    providerWebsite = "https://www.onedns.net/",
                    privacy = "unknown",
                    host = "dot.onedns.net",
                    label = "Filtered (ads & malware)",
                    protocol = "dot+doh",
                    filters = listOf("ads", "malware"),
                    region = "china",
                    dohUrl = "https://doh.onedns.net/dns-query",
                    ipv4 = listOf("52.80.66.66", "117.50.22.22"),
                    notes = ""
                ),
            )
        ),
        PrivateDnsProvider(
            id = "caliph",
            name = "Caliph DNS",
            website = "https://dns.caliph.dev/",
            privacy = "unknown",
            notes = "Indonesian public resolver that enforces SafeSearch and blocks adult content.",
            hosts = listOf(
                PrivateDnsHost(
                    providerId = "caliph",
                    providerName = "Caliph DNS",
                    providerWebsite = "https://dns.caliph.dev/",
                    privacy = "unknown",
                    host = "dns.caliph.dev",
                    label = "SafeSearch (adult blocking)",
                    protocol = "dot+doh",
                    filters = listOf("adult"),
                    region = "indonesia",
                    dohUrl = "https://dns.caliph.dev/dns-query",
                    ipv4 = listOf("160.19.167.150"),
                    notes = ""
                ),
            )
        ),
    )

    val allHosts: List<PrivateDnsHost> = providers.flatMap { it.hosts }

    /** Hosts that can be pasted into Android Private DNS / used as DoT upstreams. */
    val dotHosts: List<PrivateDnsHost> = allHosts.filter { it.supportsDot }

    fun findHost(host: String): PrivateDnsHost? =
        allHosts.firstOrNull { it.host.equals(host.trim(), ignoreCase = true) }

    fun modeOf(protocol: DnsProtocol, upstream: String): PrivateDnsMode = when {
        protocol == DnsProtocol.PLAIN -> PrivateDnsMode.OFF
        protocol == DnsProtocol.DOT && upstream.equals(AUTOMATIC_HOST, ignoreCase = true) ->
            PrivateDnsMode.AUTOMATIC
        protocol == DnsProtocol.DOT -> PrivateDnsMode.HOSTNAME
        else -> PrivateDnsMode.CUSTOM
    }
}
