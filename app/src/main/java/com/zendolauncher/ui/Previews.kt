package com.zendolauncher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.zendolauncher.core.AppUsageSummary
import com.zendolauncher.core.FrictionEngine
import com.zendolauncher.core.PactState
import com.zendolauncher.core.ShieldProfile
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.data.ThemeMode
import com.zendolauncher.model.LaunchTarget
import com.zendolauncher.ui.theme.BackdropStyle
import com.zendolauncher.ui.theme.LauncherTheme

private val sampleTargets = listOf(
    LaunchTarget("com.android.dialer", ".Main", "Phone"),
    LaunchTarget("com.google.android.calendar", ".Main", "Calendar"),
    LaunchTarget("com.example.notes", ".Main", "Notes"),
    LaunchTarget("com.whatsapp", ".Main", "WhatsApp"),
    LaunchTarget("com.spotify.music", ".Main", "Spotify"),
)

private val sampleAllApps = sampleTargets + listOf(
    LaunchTarget("com.instagram.android", ".Main", "Instagram"),
    LaunchTarget("com.zhiliaoapp.musically", ".Main", "TikTok"),
    LaunchTarget("com.mobile.legends", ".Main", "Mobile Legends"),
    LaunchTarget("com.android.chrome", ".Main", "Chrome"),
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Home · Day Dark")
@Composable
fun HomeDayDarkPreview() {
    LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = false) {
        HomeContent(
            settings = LauncherSettings(
                theme = ThemeMode.DARK,
                backdropStyle = BackdropStyle.WINDOW_SHADOW,
                dailyAnchor = "finish the design draft",
            ),
            targets = sampleTargets,
            shieldedKeys = emptySet(),
            nightShieldActive = false,
            focusLockActive = false,
            focusLockRemainingMillis = 0L,
            urgesResistedToday = 3,
            usageAccess = true,
            totalUsageMillis = 72 * 60_000L,
            usageByPackage = mapOf("com.whatsapp" to 14 * 60_000L),
            customWallpaperBitmap = null,
            undoHiddenLabel = null,
            pinNotice = null,
            onLaunch = {},
            onToggleFavourite = {},
            onToggleHidden = {},
            onToggleGate = {},
            onMovePinned = { _, _ -> },
            onUndoHide = {},
            onOpenApps = {},
            onOpenShield = {},
            onOpenUsage = {},
            onOpenSettings = {},
            onEditAnchor = {},
            fixedTimeText = "09:42",
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Home · Day Warm Sage")
@Composable
fun HomeDayLightPreview() {
    LauncherTheme(mode = ThemeMode.LIGHT, nightShieldActive = false) {
        HomeContent(
            settings = LauncherSettings(
                theme = ThemeMode.LIGHT,
                backdropStyle = BackdropStyle.WASHI_LINEN,
                dailyAnchor = "read twenty pages before noon",
            ),
            targets = sampleTargets,
            shieldedKeys = emptySet(),
            nightShieldActive = false,
            focusLockActive = false,
            focusLockRemainingMillis = 0L,
            urgesResistedToday = 1,
            usageAccess = true,
            totalUsageMillis = 41 * 60_000L,
            usageByPackage = emptyMap(),
            customWallpaperBitmap = null,
            undoHiddenLabel = null,
            pinNotice = null,
            onLaunch = {},
            onToggleFavourite = {},
            onToggleHidden = {},
            onToggleGate = {},
            onMovePinned = { _, _ -> },
            onUndoHide = {},
            onOpenApps = {},
            onOpenShield = {},
            onOpenUsage = {},
            onOpenSettings = {},
            onEditAnchor = {},
            fixedTimeText = "10:15",
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Home · Night Shield")
@Composable
fun HomeNightShieldPreview() {
    LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = true) {
        HomeContent(
            settings = LauncherSettings(
                theme = ThemeMode.DARK,
                backdropStyle = BackdropStyle.MORNING_MIST,
                shieldProfile = ShieldProfile.STRICT,
            ),
            targets = sampleTargets.take(3) + LaunchTarget("com.android.chrome", ".Main", "Chrome"),
            shieldedKeys = setOf("com.android.chrome/.Main"),
            nightShieldActive = true,
            focusLockActive = false,
            focusLockRemainingMillis = 0L,
            urgesResistedToday = 4,
            usageAccess = true,
            totalUsageMillis = 128 * 60_000L,
            usageByPackage = emptyMap(),
            customWallpaperBitmap = null,
            undoHiddenLabel = null,
            pinNotice = null,
            onLaunch = {},
            onToggleFavourite = {},
            onToggleHidden = {},
            onToggleGate = {},
            onMovePinned = { _, _ -> },
            onUndoHide = {},
            onOpenApps = {},
            onOpenShield = {},
            onOpenUsage = {},
            onOpenSettings = {},
            onEditAnchor = {},
            fixedTimeText = "23:18",
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Gate · Breathing Hold")
@Composable
fun BreathingGateHoldPreview() {
    LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = false) {
        MindfulGateContent(
            label = "Instagram",
            settings = LauncherSettings(),
            frictionPlan = FrictionEngine.compute(
                profile = ShieldProfile.CALM,
                baseDelaySeconds = 8,
                attemptsToday = 2,
                nightShieldActive = false,
                focusLockActive = false,
            ),
            attemptsToday = 2,
            urgesResistedToday = 3,
            nightShieldActive = false,
            usageSummary = AppUsageSummary("com.instagram.android", 38 * 60_000L, 9),
            usageAccess = true,
            customWallpaperBitmap = null,
            onConfirm = { _, _ -> },
            onCancel = {},
            onOpenUsage = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Gate · Night Curfew")
@Composable
fun BreathingGateCurfewPreview() {
    LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = true) {
        MindfulGateContent(
            label = "Chrome",
            settings = LauncherSettings(shieldProfile = ShieldProfile.STRICT),
            frictionPlan = FrictionEngine.compute(
                profile = ShieldProfile.STRICT,
                baseDelaySeconds = 5,
                attemptsToday = 1,
                nightShieldActive = true,
                focusLockActive = false,
            ).copy(requiredHoldSeconds = 0),
            attemptsToday = 1,
            urgesResistedToday = 5,
            nightShieldActive = true,
            usageSummary = AppUsageSummary("com.android.chrome", 24 * 60_000L, 4),
            usageAccess = true,
            customWallpaperBitmap = null,
            onConfirm = { _, _ -> },
            onCancel = {},
            onOpenUsage = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844, name = "Shield Hub")
@Composable
fun ShieldHubPreview() {
    LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = false) {
        ShieldContent(
            settings = LauncherSettings(
                shieldProfile = ShieldProfile.STRICT,
                distract = setOf(
                    "com.instagram.android/.Main",
                    "com.zhiliaoapp.musically/.Main",
                    "com.mobile.legends/.Main",
                ),
                ulyssesLockEnabled = true,
            ),
            allApps = sampleAllApps,
            nightShieldActive = false,
            focusLockActive = false,
            focusLockRemainingMillis = 0L,
            pactState = PactState.Locked("Request a 30m cool-off to weaken protection."),
            urgesResistedToday = 4,
            shieldNotice = null,
            onGoHome = {},
            onSelectProfile = {},
            onStartFocusLock = {},
            onStartFocusLockUntilMorning = {},
            onToggleUlysses = {},
            onRequestUnlock = {},
            onToggleNightShield = {},
            onStepNightStart = {},
            onStepNightEnd = {},
            onToggleNightBrowsers = {},
            onToggleVault = {},
            onShieldCategory = {},
            onToggleAppShield = {},
            onMuteAppNotifications = {},
            onOpenDndSettings = {},
            onOpenDisplaySettings = {},
            onOpenNetworkSettings = {},
            onCopyDns = {},
        )
    }
}
