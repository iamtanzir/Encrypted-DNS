package com.encrypteddns.app.data.entities

/**
 * Kahf Guard DNS tiers. The tier is enforced by the resolver itself, so the app
 * only has to point its upstream at the matching hostname.
 */
enum class KahfGuardLevel(
    val id: String,
    val host: String,
    /** Medium and High enforce SafeSearch on Google/Bing at the resolver. */
    val enforcesSafeSearch: Boolean,
    /** Only High enforces YouTube Restricted Mode. */
    val enforcesYouTubeRestricted: Boolean
) {
    LOW(
        id = "low",
        host = "low.kahfguard.com",
        enforcesSafeSearch = false,
        enforcesYouTubeRestricted = false
    ),
    MEDIUM(
        id = "medium",
        host = "medium.kahfguard.com",
        enforcesSafeSearch = true,
        enforcesYouTubeRestricted = false
    ),
    HIGH(
        id = "high",
        host = "high.kahfguard.com",
        enforcesSafeSearch = true,
        enforcesYouTubeRestricted = true
    );

    val dohUrl: String get() = "https://$host/dns-query"

    companion object {
        val DEFAULT = MEDIUM

        fun fromId(id: String?): KahfGuardLevel =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT

        fun fromHost(host: String?): KahfGuardLevel? {
            val normalized = host?.trim()?.trimEnd('.')?.lowercase() ?: return null
            return entries.firstOrNull { it.host == normalized }
        }

        val HOSTS: Set<String> = entries.mapTo(linkedSetOf()) { it.host }
    }
}

/**
 * Nightly internet pause ("automatic off-time"). Minutes are minutes after
 * midnight, so an overnight window such as 22:00–06:00 is 1320–360.
 */
data class BedtimeWindow(
    val enabled: Boolean = false,
    val startMinute: Int = DEFAULT_START,
    val endMinute: Int = DEFAULT_END
) {
    val startHour: Int get() = (startMinute / 60).coerceIn(0, 23)
    val startMinuteOfHour: Int get() = (startMinute % 60).coerceIn(0, 59)
    val endHour: Int get() = (endMinute / 60).coerceIn(0, 23)
    val endMinuteOfHour: Int get() = (endMinute % 60).coerceIn(0, 59)

    /** True when [nowMinute] (0..1439) falls inside the pause window. */
    fun isActive(nowMinute: Int): Boolean {
        if (!enabled) return false
        val now = nowMinute.coerceIn(0, MINUTES_PER_DAY - 1)
        val start = startMinute.coerceIn(0, MINUTES_PER_DAY - 1)
        val end = endMinute.coerceIn(0, MINUTES_PER_DAY - 1)
        if (start == end) return false
        return if (start < end) {
            now >= start && now < end
        } else {
            // Overnight: 22:00–06:00 means >= 22:00 OR < 06:00.
            now >= start || now < end
        }
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
        const val DEFAULT_START = 22 * 60
        const val DEFAULT_END = 6 * 60

        fun format(minuteOfDay: Int): String {
            val safe = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
            return "%02d:%02d".format(safe / 60, safe % 60)
        }
    }
}
