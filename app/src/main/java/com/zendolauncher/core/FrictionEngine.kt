package com.zendolauncher.core

/**
 * Protection posture selected by the user.
 *
 * [CALM] gives progressive breathing friction with low barrier to start.
 * [STRICT] enables Quarantine Vault, Night Curfew with Emergency Pass,
 * and mandatory Ulysses Pact cool-offs.
 */
enum class ShieldProfile(val label: String) {
    CALM("Calm"),
    STRICT("Strict · Recovery"),
}

/**
 * Computed friction contract for a single Mindful Gate interception.
 */
data class FrictionPlan(
    val requiredHoldSeconds: Int,
    val requiresTypedReason: Boolean,
    val isNightCurfew: Boolean,
    val emergencyPhrase: String,
    val defaultTimeboxMinutes: Int,
    val allowNoTimer: Boolean,
    val tierLabel: String,
)

/**
 * Pure escalating friction engine grounded in urge-surfing & prefrontal re-engagement.
 */
object FrictionEngine {

    const val EMERGENCY_PHRASE = "i choose to break my quiet"

    fun compute(
        profile: ShieldProfile,
        baseDelaySeconds: Int,
        attemptsToday: Int,
        nightShieldActive: Boolean,
        focusLockActive: Boolean,
    ): FrictionPlan {
        val attempts = attemptsToday.coerceAtLeast(0)
        val base = baseDelaySeconds.coerceAtLeast(0)
        val curfew = (profile == ShieldProfile.STRICT && nightShieldActive) || focusLockActive

        if (curfew) {
            return FrictionPlan(
                requiredHoldSeconds = 25,
                requiresTypedReason = true,
                isNightCurfew = true,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 5,
                allowNoTimer = false,
                tierLabel = if (focusLockActive) "Dumb phone lock" else "Night curfew",
            )
        }

        if (profile == ShieldProfile.STRICT) {
            val hold = if (attempts <= 0) maxOf(base, 8) else (12 + attempts * 5).coerceAtMost(30)
            return FrictionPlan(
                requiredHoldSeconds = hold,
                requiresTypedReason = attempts >= 1,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 5,
                allowNoTimer = true,
                tierLabel = if (attempts <= 0) "Strict pause" else "Strict · attempt ${attempts + 1}",
            )
        }

        // ShieldProfile.CALM
        if (nightShieldActive) {
            val hold = maxOf(base, 10) + (attempts * 3).coerceAtMost(15)
            return FrictionPlan(
                requiredHoldSeconds = hold,
                requiresTypedReason = true,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 5,
                allowNoTimer = true,
                tierLabel = "Night shield",
            )
        }

        return when {
            base <= 0 && attempts <= 0 -> FrictionPlan(
                requiredHoldSeconds = 0,
                requiresTypedReason = false,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 10,
                allowNoTimer = true,
                tierLabel = "Mindful pause",
            )
            attempts < 2 -> FrictionPlan(
                requiredHoldSeconds = base,
                requiresTypedReason = false,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 10,
                allowNoTimer = true,
                tierLabel = "Mindful pause",
            )
            attempts < 4 -> FrictionPlan(
                requiredHoldSeconds = maxOf(base, 10),
                requiresTypedReason = true,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 5,
                allowNoTimer = true,
                tierLabel = "Repeat check · ${attempts + 1}×",
            )
            else -> FrictionPlan(
                requiredHoldSeconds = maxOf(base, 18),
                requiresTypedReason = true,
                isNightCurfew = false,
                emergencyPhrase = EMERGENCY_PHRASE,
                defaultTimeboxMinutes = 5,
                allowNoTimer = true,
                tierLabel = "Heavy loop · ${attempts + 1}×",
            )
        }
    }
}
