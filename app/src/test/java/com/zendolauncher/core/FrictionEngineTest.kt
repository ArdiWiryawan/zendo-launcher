package com.zendolauncher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrictionEngineTest {

    @Test
    fun calmDaytime_escalatesAcrossAttempts() {
        val zeroFirst = FrictionEngine.compute(
            profile = ShieldProfile.CALM,
            baseDelaySeconds = 0,
            attemptsToday = 0,
            nightShieldActive = false,
            focusLockActive = false,
        )
        assertEquals(0, zeroFirst.requiredHoldSeconds)
        assertFalse(zeroFirst.requiresTypedReason)
        assertEquals("Mindful pause", zeroFirst.tierLabel)

        val repeat = FrictionEngine.compute(
            profile = ShieldProfile.CALM,
            baseDelaySeconds = 5,
            attemptsToday = 2,
            nightShieldActive = false,
            focusLockActive = false,
        )
        assertEquals(10, repeat.requiredHoldSeconds)
        assertTrue(repeat.requiresTypedReason)
        assertTrue(repeat.tierLabel.contains("3×"))

        val heavy = FrictionEngine.compute(
            profile = ShieldProfile.CALM,
            baseDelaySeconds = 5,
            attemptsToday = 5,
            nightShieldActive = false,
            focusLockActive = false,
        )
        assertEquals(18, heavy.requiredHoldSeconds)
        assertTrue(heavy.requiresTypedReason)
        assertTrue(heavy.tierLabel.contains("Heavy loop"))
    }

    @Test
    fun calmNightShield_requiresTypedReasonAndLongerHold() {
        val plan = FrictionEngine.compute(
            profile = ShieldProfile.CALM,
            baseDelaySeconds = 5,
            attemptsToday = 1,
            nightShieldActive = true,
            focusLockActive = false,
        )
        assertEquals(13, plan.requiredHoldSeconds)
        assertTrue(plan.requiresTypedReason)
        assertFalse(plan.isNightCurfew)
        assertEquals("Night shield", plan.tierLabel)
    }

    @Test
    fun strictNightCurfew_andFocusLock_enforceEmergencyPass() {
        val curfew = FrictionEngine.compute(
            profile = ShieldProfile.STRICT,
            baseDelaySeconds = 5,
            attemptsToday = 0,
            nightShieldActive = true,
            focusLockActive = false,
        )
        assertTrue(curfew.isNightCurfew)
        assertEquals(25, curfew.requiredHoldSeconds)
        assertFalse(curfew.allowNoTimer)
        assertEquals("Night curfew", curfew.tierLabel)

        val lock = FrictionEngine.compute(
            profile = ShieldProfile.CALM,
            baseDelaySeconds = 0,
            attemptsToday = 0,
            nightShieldActive = false,
            focusLockActive = true,
        )
        assertTrue(lock.isNightCurfew)
        assertEquals("Dumb phone lock", lock.tierLabel)
    }
}
