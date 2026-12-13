package com.encrypteddns.app.data.entities

/**
 * Content categories that mirror the Kahf Guard router feature set but run
 * inside this app's own DNS filter engine. Each entry points at a built-in
 * filter list by name, so enabling a category is just enabling that list.
 */
enum class KahfContentFilter(
    val listName: String,
    val title: String,
    val description: String,
    val group: Group
) {
    ADULT(
        listName = "HaGeZi NSFW Adult",
        title = "Adult content",
        description = "Blocks pornography and adult sites.",
        group = Group.CONTENT
    ),
    GAMBLING(
        listName = "HaGeZi Gambling",
        title = "Gambling",
        description = "Blocks betting and casino sites.",
        group = Group.CONTENT
    ),
    FAKE_SCAM(
        listName = "HaGeZi Fake & Scam",
        title = "Fake news & scams",
        description = "Blocks fake shops, fake news traps and scam pages.",
        group = Group.CONTENT
    ),
    PIRACY(
        listName = "HaGeZi Anti-Piracy",
        title = "Piracy",
        description = "Blocks sites that distribute pirated content.",
        group = Group.CONTENT
    ),
    SOCIAL(
        listName = "HaGeZi Social Networks",
        title = "Social networks",
        description = "Blocks Facebook, Instagram, TikTok and X.",
        group = Group.CONTENT
    ),
    ADS_TRACKERS(
        listName = "HaGeZi Multi PRO mini",
        title = "Ads & trackers",
        description = "Blocks ads, trackers and telemetry.",
        group = Group.PROTECTION
    ),
    THREATS(
        listName = "HaGeZi Threat Intelligence mini",
        title = "Threats & malware",
        description = "Blocks malware, phishing and scam infrastructure.",
        group = Group.PROTECTION
    ),
    BYPASS(
        listName = "HaGeZi DoH VPN Tor Bypass",
        title = "Block VPN / Tor / DoH bypass",
        description = "Stops apps and browsers from skipping this filter.",
        group = Group.PROTECTION
    );

    enum class Group { CONTENT, PROTECTION }

    companion object {
        val CONTENT_FILTERS: List<KahfContentFilter> =
            entries.filter { it.group == Group.CONTENT }

        val PROTECTION_FILTERS: List<KahfContentFilter> =
            entries.filter { it.group == Group.PROTECTION }

        /** Defaults suggested when a parent first opens the family screen. */
        val RECOMMENDED: Set<KahfContentFilter> = setOf(ADULT, GAMBLING, FAKE_SCAM, THREATS)

        fun fromListName(name: String): KahfContentFilter? =
            entries.firstOrNull { it.listName.equals(name, ignoreCase = true) }
    }
}
