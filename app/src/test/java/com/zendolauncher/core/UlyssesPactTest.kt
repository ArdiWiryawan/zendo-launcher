package com.zendolauncher.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UlyssesPactTest {

    @Test
    fun inactivePact_isOpen() {
        val state = UlyssesPact.evaluate(
            pactActive = false,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = false,
            nowMillis = 1_000L,
            unlockRequestedAtMillis = 0L,
        )
        assertEquals(PactState.Open, state)
    }

    @Test
    fun activePact_transitionsLockedToCoolingOffToUnlockedToExpired() {
        val start = 100_000L
        val locked = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = false,
            nowMillis = start,
            unlockRequestedAtMillis = 0L,
        )
        assertTrue(locked is PactState.Locked)

        val cooling = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = false,
            nowMillis = start + 2 * 60_000L,
            unlockRequestedAtMillis = start,
        )
        assertTrue(cooling is PactState.CoolingOff)
        assertEquals(8 * 60_000L, (cooling as PactState.CoolingOff).remainingMillis)

        val unlocked = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = false,
            nowMillis = start + UlyssesPact.COOL_OFF_CALM_MS + 60_000L,
            unlockRequestedAtMillis = start,
        )
        assertTrue(unlocked is PactState.Unlocked)
        assertEquals(4 * 60_000L, (unlocked as PactState.Unlocked).remainingWindowMillis)

        val expired = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = false,
            nowMillis = start + UlyssesPact.COOL_OFF_CALM_MS + UlyssesPact.UNLOCK_WINDOW_MS + 1_000L,
            unlockRequestedAtMillis = start,
        )
        assertTrue(expired is PactState.Locked)
    }

    @Test
    fun strictNightShield_andFocusLock_stayHardLocked() {
        val nightLocked = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.STRICT,
            nightShieldActive = true,
            focusLockActive = false,
            nowMillis = 100 * 60_000L,
            unlockRequestedAtMillis = 1_000L,
        )
        assertTrue(nightLocked is PactState.Locked)

        val focusLocked = UlyssesPact.evaluate(
            pactActive = true,
            profile = ShieldProfile.CALM,
            nightShieldActive = false,
            focusLockActive = true,
            nowMillis = 100 * 60_000L,
            unlockRequestedAtMillis = 1_000L,
        )
        assertTrue(focusLocked is PactState.Locked)
    }

    @Test
    fun formatCountdown_formatsHumanUnits() {
        assertEquals("45s", UlyssesPact.formatCountdown(45_000L))
        assertEquals("9m 05s", UlyssesPact.formatCountdown(9 * 60_000L + 5_000L))
        assertEquals("1h 30m", UlyssesPact.formatCountdown(90 * 60_000L))
    }
}
