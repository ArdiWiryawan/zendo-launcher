package com.zendolauncher.core

/**
 * Pure state machine for the Ulysses Pact anti-sabotage cool-off lock.
 *
 * Strengthening protection (adding apps, enabling Strict, turning on Night Shield)
 * is always instant. Weakening protection requires waiting out a cool-off window
 * so the craving wave subsides before the user edits their environment.
 */
sealed interface PactState {
    data object Open : PactState
    data class Locked(val reason: String) : PactState
    data class CoolingOff(val remainingMillis: Long) : PactState
    data class Unlocked(val remainingWindowMillis: Long) : PactState
}

object UlyssesPact {

    const val COOL_OFF_CALM_MS = 10 * 60_000L
    const val COOL_OFF_STRICT_MS = 30 * 60_000L
    const val UNLOCK_WINDOW_MS = 5 * 60_000L

    fun evaluate(
        pactActive: Boolean,
        profile: ShieldProfile,
        nightShieldActive: Boolean,
        focusLockActive: Boolean,
        nowMillis: Long,
        unlockRequestedAtMillis: Long,
    ): PactState {
        if (!pactActive) return PactState.Open
        if (focusLockActive) {
            return PactState.Locked("Locked until Dumb Phone session ends.")
        }
        if (profile == ShieldProfile.STRICT && nightShieldActive) {
            return PactState.Locked("Settings locked during Night Shield.")
        }
        val coolOff = if (profile == ShieldProfile.STRICT) COOL_OFF_STRICT_MS else COOL_OFF_CALM_MS
        if (unlockRequestedAtMillis <= 0L || nowMillis < unlockRequestedAtMillis) {
            return PactState.Locked("Request a ${coolOff / 60_000L}m cool-off to weaken protection.")
        }
        val elapsed = nowMillis - unlockRequestedAtMillis
        return when {
            elapsed < coolOff -> PactState.CoolingOff(coolOff - elapsed)
            elapsed < coolOff + UNLOCK_WINDOW_MS -> PactState.Unlocked(coolOff + UNLOCK_WINDOW_MS - elapsed)
            else -> PactState.Locked("Unlock window expired. Request a new cool-off.")
        }
    }

    fun formatCountdown(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m ${seconds.toString().padStart(2, '0')}s"
            else -> "${seconds}s"
        }
    }
}
