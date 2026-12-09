package com.encrypteddns.app.ui.privatedns

import android.content.Context
import android.provider.Settings

enum class SystemPrivateDnsMode { OFF, AUTOMATIC, HOSTNAME, UNKNOWN }

data class SystemPrivateDnsState(
    val mode: SystemPrivateDnsMode = SystemPrivateDnsMode.UNKNOWN,
    val hostname: String? = null
)

/**
 * Reads Android's own Private DNS setting. Some OEM builds hide these global
 * keys from third-party apps, so every failure is treated as "not detected"
 * instead of breaking the screen.
 */
object PrivateDnsSystem {

    private const val KEY_MODE = "private_dns_mode"
    private const val KEY_SPECIFIER = "private_dns_specifier"

    fun read(context: Context): SystemPrivateDnsState = runCatching {
        val resolver = context.contentResolver
        val mode = Settings.Global.getString(resolver, KEY_MODE)?.trim()?.lowercase()
        val hostname = Settings.Global.getString(resolver, KEY_SPECIFIER)
            ?.trim()
            ?.trim('.')
            ?.takeIf { it.isNotEmpty() }

        when (mode) {
            "off" -> SystemPrivateDnsState(SystemPrivateDnsMode.OFF)
            "opportunistic" -> SystemPrivateDnsState(SystemPrivateDnsMode.AUTOMATIC)
            "hostname" -> SystemPrivateDnsState(SystemPrivateDnsMode.HOSTNAME, hostname)
            else -> SystemPrivateDnsState()
        }
    }.getOrDefault(SystemPrivateDnsState())
}
