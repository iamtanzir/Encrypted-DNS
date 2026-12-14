package com.encrypteddns.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Guard rails for two on-device UI regressions:
 *
 * 1. Settings listed both "DNS Server" and "Private DNS" rows showing the same
 *    resolver value. There must be exactly one DNS row; the verified DoT
 *    directory is a sub-screen of the DNS Server screen.
 * 2. The Kahf Guard card was stacked above the home protection hero, so
 *    "Unprotected" was no longer the first thing on the screen.
 *
 * These are source-level invariants because the duplicated rows were layout
 * code, not state. The tests are skipped when the sources are not next to the
 * module (for example in a packaged source distribution).
 */
class SettingsProtectionInvariantTest {

    private fun uiSource(relativePath: String): File =
        File("src/main/java/com/encrypteddns/app/ui/$relativePath")

    @Test
    fun `settings exposes exactly one DNS resolver row`() {
        val file = uiSource("settings/component/ProtectionSection.kt")
        assumeTrue("ProtectionSection.kt not found", file.isFile)
        val source = file.readText()

        assertEquals(
            "Settings must have exactly one DNS Server row",
            1,
            Regex("R\\.string\\.dns_provider_title").findAll(source).count()
        )
        assertFalse(
            "Private DNS must not be a second Settings row; open it from the DNS Server screen",
            source.contains("R.string.settings_private_dns")
        )
        assertFalse(
            "Private DNS status must not be rendered in Settings",
            source.contains("privateDnsStatus")
        )
    }

    @Test
    fun `kahf guard is not stacked above the home protection hero`() {
        val file = uiSource("home/HomeScreen.kt")
        assumeTrue("HomeScreen.kt not found", file.isFile)
        val source = file.readText()

        val hero = source
            .substringAfter("val heroContent")
            .substringBefore("val statsContent")
        assertFalse(
            "Kahf Guard must stay a separate option, never a card above the protection hero",
            hero.contains("KahfGuard")
        )
    }

    @Test
    fun `kahf guard is reachable from settings and from home quick actions`() {
        val settings = uiSource("settings/SettingsScreen.kt")
        val quickActions = uiSource("home/component/HomeQuickActionsCard.kt")
        assumeTrue(settings.isFile)
        assumeTrue(quickActions.isFile)

        assertTrue(
            "Settings must offer the Kahf Guard option",
            settings.readText().contains("onNavigateToKahfGuard")
        )
        assertTrue(
            "Home quick actions must keep the Kahf Guard shortcut",
            quickActions.readText().contains("onOpenKahfGuard")
        )
    }
}
