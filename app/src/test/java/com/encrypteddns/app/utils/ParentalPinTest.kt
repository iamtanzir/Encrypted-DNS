package com.encrypteddns.app.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParentalPinTest {

    @Test
    fun `only 4 to 8 digit pins are accepted`() {
        assertTrue(ParentalPin.isValidFormat("1234"))
        assertTrue(ParentalPin.isValidFormat("12345678"))
        assertFalse(ParentalPin.isValidFormat("123"))
        assertFalse(ParentalPin.isValidFormat("123456789"))
        assertFalse(ParentalPin.isValidFormat("12a4"))
        assertFalse(ParentalPin.isValidFormat(""))
    }

    @Test
    fun `hash is deterministic for the same salt`() {
        val salt = ParentalPin.newSalt()
        assertEquals(ParentalPin.hash("1234", salt), ParentalPin.hash("1234", salt))
    }

    @Test
    fun `different salts produce different hashes`() {
        assertNotEquals(
            ParentalPin.hash("1234", ParentalPin.newSalt()),
            ParentalPin.hash("1234", ParentalPin.newSalt())
        )
    }

    @Test
    fun `verify accepts the matching pin and rejects everything else`() {
        val salt = ParentalPin.newSalt()
        val hash = ParentalPin.hash("4821", salt)
        assertTrue(ParentalPin.verify("4821", salt, hash))
        assertTrue(ParentalPin.verify("4821", salt, hash.uppercase()))
        assertFalse(ParentalPin.verify("4822", salt, hash))
        assertFalse(ParentalPin.verify("4821", ParentalPin.newSalt(), hash))
        assertFalse(ParentalPin.verify("4821", "", hash))
        assertFalse(ParentalPin.verify("4821", salt, ""))
    }
}
