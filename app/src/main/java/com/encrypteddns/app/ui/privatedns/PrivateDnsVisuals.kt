package com.encrypteddns.app.ui.privatedns

import androidx.compose.ui.graphics.Color

/**
 * Lightweight, offline branding for the resolver cards: a brand colour plus a
 * short monogram instead of shipping third-party logo assets.
 */
object PrivateDnsVisuals {

    private val FALLBACK_COLORS = listOf(
        Color(0xFF2563EB),
        Color(0xFF7C3AED),
        Color(0xFF059669),
        Color(0xFFDB2777),
        Color(0xFFEA580C),
        Color(0xFF0891B2)
    )

    fun brandColor(providerId: String): Color = when (providerId) {
        "cloudflare" -> Color(0xFFF6821F)
        "google" -> Color(0xFF4285F4)
        "quad9" -> Color(0xFFE4003A)
        "adguard" -> Color(0xFF68BC71)
        "kahfguard" -> Color(0xFF0F766E)
        "controld" -> Color(0xFF7C3AED)
        "mullvad" -> Color(0xFF4A90E2)
        "nextdns" -> Color(0xFF0070F3)
        "cleanbrowsing" -> Color(0xFF14B8A6)
        "opendns" -> Color(0xFFF59E0B)
        "dnssb" -> Color(0xFF0EA5E9)
        "wikimedia" -> Color(0xFF64748B)
        "he" -> Color(0xFFEF4444)
        "yandex" -> Color(0xFFE11D48)
        "twnic" -> Color(0xFF0D9488)
        "bebasid" -> Color(0xFFDC2626)
        "dismail" -> Color(0xFF6366F1)
        "cira" -> Color(0xFF1D4ED8)
        "switch" -> Color(0xFF0891B2)
        "nic-cz" -> Color(0xFF059669)
        "iij" -> Color(0xFF8B5CF6)
        "alidns" -> Color(0xFFFF6A00)
        "dnspod" -> Color(0xFF2F6BFF)
        "360" -> Color(0xFF16A34A)
        "comss" -> Color(0xFF0EA5E9)
        "dnsforfamily" -> Color(0xFFDB2777)
        "blahdns" -> Color(0xFF475569)
        "dnsforge" -> Color(0xFF1E40AF)
        "ffmuc" -> Color(0xFF0284C7)
        "digitale-gesellschaft" -> Color(0xFF0F766E)
        "libredns" -> Color(0xFF9333EA)
        "decloudus" -> Color(0xFF0EA5E9)
        "ibksturm" -> Color(0xFF64748B)
        "dns-privacy" -> Color(0xFF475569)
        "seby" -> Color(0xFF7C3AED)
        "rethinkdns" -> Color(0xFF0EA5E9)
        "tiar" -> Color(0xFF10B981)
        "njalla" -> Color(0xFF111827)
        "andrews-arnold" -> Color(0xFF1E3A8A)
        "adfilter" -> Color(0xFFD97706)
        "openbld" -> Color(0xFF0E7490)
        "joindns4" -> Color(0xFF1D4ED8)
        "applied-privacy" -> Color(0xFF047857)
        "cert-ee" -> Color(0xFF0F766E)
        "onedns" -> Color(0xFFEA580C)
        "caliph" -> Color(0xFF16A34A)
        else -> FALLBACK_COLORS[(providerId.hashCode() and Int.MAX_VALUE) % FALLBACK_COLORS.size]
    }

    fun monogram(providerName: String): String {
        val words = providerName.substringBefore('(')
            .split(' ', '.', '-', '_')
            .filter { it.isNotBlank() }
        return when {
            words.isEmpty() -> "?"
            words.size == 1 -> words.first().take(2).uppercase()
            else -> words.take(2).joinToString("") { it.take(1) }.uppercase()
        }
    }

    fun filterColor(filter: String): Color = when (filter) {
        "adult" -> Color(0xFFEC4899)
        "ads" -> Color(0xFFF59E0B)
        "malware" -> Color(0xFFEF4444)
        "social" -> Color(0xFF8B5CF6)
        "gambling" -> Color(0xFFF97316)
        else -> Color(0xFF64748B)
    }

    fun latencyColor(latencyMs: Long?): Color = when {
        latencyMs == null -> Color(0xFF64748B)
        latencyMs <= 60 -> Color(0xFF22C55E)
        latencyMs <= 150 -> Color(0xFF3B82F6)
        else -> Color(0xFFF59E0B)
    }
}
