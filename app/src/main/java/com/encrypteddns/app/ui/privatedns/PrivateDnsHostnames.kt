package com.encrypteddns.app.ui.privatedns

/**
 * Parsing rules for the hostname that the user types into Private DNS.
 *
 * Android's Private DNS (strict mode) expects a real DoT hostname, so bare IP
 * addresses and URLs are normalised or rejected before they reach the tunnel.
 */
object PrivateDnsHostnames {

    private val HOSTNAME_REGEX = Regex(
        "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]([a-z0-9-]{0,61}[a-z0-9])?$"
    )

    fun normalize(raw: String): String {
        var value = raw.trim().lowercase()
        value = value.removePrefix("tls://").removePrefix("https://").removePrefix("http://")
        value = value.substringBefore('/').substringBefore('?')
        if (value.count { it == ':' } == 1) value = value.substringBefore(':')
        return value.trim().trim('.')
    }

    fun isValid(value: String): Boolean = HOSTNAME_REGEX.matches(value)
}
