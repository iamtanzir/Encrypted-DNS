package com.encrypteddns.app.data.entities

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KahfGuardLevelTest {

    @Test
    fun `every level exposes a kahfguard resolver host`() {
        assertEquals(
            setOf("low.kahfguard.com", "medium.kahfguard.com", "high.kahfguard.com"),
            KahfGuardLevel.HOSTS
        )
    }

    @Test
    fun `hosts map back to their level regardless of case or trailing dot`() {
        assertEquals(KahfGuardLevel.LOW, KahfGuardLevel.fromHost("LOW.kahfguard.com"))
        assertEquals(KahfGuardLevel.MEDIUM, KahfGuardLevel.fromHost(" medium.kahfguard.com. "))
        assertEquals(KahfGuardLevel.HIGH, KahfGuardLevel.fromHost("high.kahfguard.com"))
        assertNull(KahfGuardLevel.fromHost("kahfguard.com"))
        assertNull(KahfGuardLevel.fromHost(null))
    }

    @Test
    fun `unknown level ids fall back to the default tier`() {
        assertEquals(KahfGuardLevel.MEDIUM, KahfGuardLevel.DEFAULT)
        assertEquals(KahfGuardLevel.HIGH, KahfGuardLevel.fromId("HIGH"))
        assertEquals(KahfGuardLevel.DEFAULT, KahfGuardLevel.fromId("ultra"))
        assertEquals(KahfGuardLevel.DEFAULT, KahfGuardLevel.fromId(null))
    }

    @Test
    fun `safe search and restricted mode reflect the resolver tiers`() {
        assertFalse(KahfGuardLevel.LOW.enforcesSafeSearch)
        assertTrue(KahfGuardLevel.MEDIUM.enforcesSafeSearch)
        assertFalse(KahfGuardLevel.MEDIUM.enforcesYouTubeRestricted)
        assertTrue(KahfGuardLevel.HIGH.enforcesSafeSearch)
        assertTrue(KahfGuardLevel.HIGH.enforcesYouTubeRestricted)
        assertEquals("https://high.kahfguard.com/dns-query", KahfGuardLevel.HIGH.dohUrl)
    }
}

class BedtimeWindowTest {

    @Test
    fun `disabled window never pauses the internet`() {
        assertFalse(BedtimeWindow(enabled = false).isActive(23 * 60))
    }

    @Test
    fun `overnight window wraps around midnight`() {
        val window = BedtimeWindow(enabled = true, startMinute = 22 * 60, endMinute = 6 * 60)
        assertTrue(window.isActive(22 * 60))
        assertTrue(window.isActive(23 * 60 + 59))
        assertTrue(window.isActive(0))
        assertTrue(window.isActive(5 * 60 + 59))
        assertFalse(window.isActive(6 * 60))
        assertFalse(window.isActive(12 * 60))
    }

    @Test
    fun `same-day window only covers its own range`() {
        val window = BedtimeWindow(enabled = true, startMinute = 9 * 60, endMinute = 17 * 60)
        assertTrue(window.isActive(9 * 60))
        assertTrue(window.isActive(16 * 60 + 59))
        assertFalse(window.isActive(8 * 60 + 59))
        assertFalse(window.isActive(17 * 60))
    }

    @Test
    fun `empty or equal window is treated as off and minutes are clamped`() {
        assertFalse(BedtimeWindow(enabled = true, startMinute = 60, endMinute = 60).isActive(60))
        assertTrue(BedtimeWindow(enabled = true, startMinute = 0, endMinute = 60).isActive(-10))
    }

    @Test
    fun `format renders zero padded hours and minutes`() {
        assertEquals("22:05", BedtimeWindow.format(22 * 60 + 5))
        assertEquals("00:00", BedtimeWindow.format(0))
        assertEquals("23:59", BedtimeWindow.format(24 * 60 + 90))
    }
}
