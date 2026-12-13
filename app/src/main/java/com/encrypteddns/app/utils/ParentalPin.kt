package com.encrypteddns.app.utils

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

/**
 * Salted SHA-256 hashing for the Kahf Guard parental PIN. The PIN never leaves
 * the device and is only used to guard local settings changes.
 */
object ParentalPin {

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 8

    fun isValidFormat(pin: String): Boolean =
        pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it.isDigit() }

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }

    fun hash(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray(Charsets.UTF_8))
        digest.update(':'.code.toByte())
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest().toHex()
    }

    /** Constant-time comparison so a wrong PIN reveals nothing through timing. */
    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isBlank() || expectedHash.isBlank()) return false
        val actual = hash(pin, salt)
        return MessageDigest.isEqual(
            actual.lowercase(Locale.US).toByteArray(Charsets.UTF_8),
            expectedHash.lowercase(Locale.US).toByteArray(Charsets.UTF_8)
        )
    }

    private fun ByteArray.toHex(): String = joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xFF)
    }
}
