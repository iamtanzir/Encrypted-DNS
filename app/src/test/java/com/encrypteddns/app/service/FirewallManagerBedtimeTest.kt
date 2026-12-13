package com.encrypteddns.app.service

import android.content.Context
import com.encrypteddns.app.data.dao.FirewallRuleDao
import com.encrypteddns.app.data.entities.BedtimeWindow
import com.encrypteddns.app.data.entities.FirewallRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirewallManagerBedtimeTest {

    private val context: Context = mockk(relaxed = true)
    private val dao: FirewallRuleDao = mockk {
        coEvery { getAllSnapshot() } returns emptyList()
    }

    private suspend fun manager(vararg rules: FirewallRule): FirewallManager {
        coEvery { dao.getAllSnapshot() } returns rules.toList()
        return FirewallManager(context, dao).also { it.loadRules() }
    }

    @Test
    fun `bedtime pauses apps that are explicitly allowed`() = runTest {
        val manager = manager(FirewallRule(packageName = "allowed.app", isEnabled = false))
        assertFalse(manager.shouldBlock("allowed.app"))

        // 00:00–23:59 keeps the pause active for any wall clock in the test run.
        manager.setBedtime(BedtimeWindow(enabled = true, startMinute = 0, endMinute = 1439))
        assertTrue(manager.isBedtimeActive())
        assertTrue(manager.shouldBlock("allowed.app"))
        assertTrue(manager.shouldBlock("never.seen.app"))
    }

    @Test
    fun `bedtime keeps the engine firewall checker enabled without any rule`() = runTest {
        val manager = manager()
        assertFalse(manager.hasActiveRules())
        manager.setBedtime(BedtimeWindow(enabled = true))
        assertTrue(manager.hasActiveRules())
    }

    @Test
    fun `clearing bedtime restores the previous decision`() = runTest {
        val manager = manager(FirewallRule(packageName = "allowed.app", isEnabled = false))
        manager.setBedtime(BedtimeWindow(enabled = true, startMinute = 0, endMinute = 1439))
        assertTrue(manager.shouldBlock("allowed.app"))
        manager.setBedtime(null)
        assertFalse(manager.isBedtimeActive())
        assertFalse(manager.shouldBlock("allowed.app"))
    }

    @Test
    fun `a window that does not contain the current minute does not block`() = runTest {
        val manager = manager(FirewallRule(packageName = "allowed.app", isEnabled = false))
        // Empty window: start == end is never active.
        manager.setBedtime(BedtimeWindow(enabled = true, startMinute = 600, endMinute = 600))
        assertFalse(manager.isBedtimeActive())
        assertFalse(manager.shouldBlock("allowed.app"))
    }
}
