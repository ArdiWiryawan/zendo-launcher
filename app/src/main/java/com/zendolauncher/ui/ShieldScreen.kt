package com.zendolauncher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zendolauncher.core.AddictionAppCatalog
import com.zendolauncher.core.PactState
import com.zendolauncher.core.RiskCategory
import com.zendolauncher.core.ShieldProfile
import com.zendolauncher.core.UlyssesPact
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.model.LaunchTarget
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherSpace
import com.zendolauncher.ui.theme.LauncherType

private const val DNS_ADULT = "adult-filter-dns.cleanbrowsing.org"
private const val DNS_FAMILY = "family-filter-dns.cleanbrowsing.org"

/**
 * Dedicated anti-addiction OS hub keeping posture, Night Shield, Ulysses Pact,
 * vector categories, notification hygiene, and Private DNS porn defense in one calm place.
 */
@Composable
fun ShieldScreen(viewModel: LauncherViewModel, state: UiState) {
    val context = LocalContext.current
    val view = LocalView.current

    ShieldContent(
        settings = state.settings,
        allApps = state.allApps,
        nightShieldActive = state.nightShieldActive,
        focusLockActive = state.focusLockActive,
        focusLockRemainingMillis = state.focusLockRemainingMillis,
        pactState = state.pactState,
        urgesResistedToday = state.urgeStats.urgesResistedToday,
        shieldNotice = state.shieldNotice,
        onGoHome = { viewModel.goHome() },
        onSelectProfile = { profile ->
            HapticCue.performTick(view)
            viewModel.setShieldProfile(profile)
        },
        onStartFocusLock = { minutes ->
            HapticCue.performConfirm(view)
            viewModel.startFocusLock(minutes)
        },
        onStartFocusLockUntilMorning = {
            HapticCue.performConfirm(view)
            viewModel.startFocusLockUntilMorning()
        },
        onToggleUlysses = { viewModel.setUlyssesLockEnabled(it) },
        onRequestUnlock = {
            HapticCue.performHeavy(view)
            viewModel.requestUlyssesUnlock()
        },
        onToggleNightShield = { viewModel.setNightShieldEnabled(it) },
        onStepNightStart = { delta -> viewModel.setNightShieldStart(state.settings.nightShieldStartMinute + delta) },
        onStepNightEnd = { delta -> viewModel.setNightShieldEnd(state.settings.nightShieldEndMinute + delta) },
        onToggleNightBrowsers = { viewModel.setNightShieldBrowsers(it) },
        onToggleVault = { viewModel.setVaultEnabled(it) },
        onShieldCategory = { cat ->
            HapticCue.performConfirm(view)
            viewModel.shieldCategory(cat)
        },
        onToggleAppShield = { key -> viewModel.toggleDistractGuarded(key) },
        onMuteAppNotifications = { pkg -> openAppNotificationSettings(context, pkg) },
        onOpenDndSettings = { openFirstAvailableSettings(context, Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS, Settings.ACTION_SOUND_SETTINGS) },
        onOpenDisplaySettings = { openFirstAvailableSettings(context, Settings.ACTION_DISPLAY_SETTINGS) },
        onOpenNetworkSettings = { openFirstAvailableSettings(context, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS) },
        onCopyDns = { host ->
            copyToClipboard(context, "Private DNS", host)
            HapticCue.performConfirm(view)
            viewModel.showShieldNotice("Copied $host")
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShieldContent(
    settings: LauncherSettings,
    allApps: List<LaunchTarget>,
    nightShieldActive: Boolean,
    focusLockActive: Boolean,
    focusLockRemainingMillis: Long,
    pactState: PactState,
    urgesResistedToday: Int,
    shieldNotice: String?,
    onGoHome: () -> Unit,
    onSelectProfile: (ShieldProfile) -> Unit,
    onStartFocusLock: (Int) -> Unit,
    onStartFocusLockUntilMorning: () -> Unit,
    onToggleUlysses: (Boolean) -> Unit,
    onRequestUnlock: () -> Unit,
    onToggleNightShield: (Boolean) -> Unit,
    onStepNightStart: (Int) -> Unit,
    onStepNightEnd: (Int) -> Unit,
    onToggleNightBrowsers: (Boolean) -> Unit,
    onToggleVault: (Boolean) -> Unit,
    onShieldCategory: (RiskCategory) -> Unit,
    onToggleAppShield: (String) -> Unit,
    onMuteAppNotifications: (String) -> Unit,
    onOpenDndSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenNetworkSettings: () -> Unit,
    onCopyDns: (String) -> Unit,
) {
    val palette = LauncherColors.current
    var selectedCategory by remember { mutableStateOf(RiskCategory.SOCIAL) }
    var showAllMuted by remember { mutableStateOf(false) }
    var dnsExpanded by remember { mutableStateOf(false) }

    val activeAccent = focusLockActive || nightShieldActive || settings.shieldProfile == ShieldProfile.STRICT

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .systemBarsPadding(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = LauncherSpace.gutter)) {
            Spacer(Modifier.height(LauncherSpace.lg))
            ScreenTitle("Shield") { QuietAction("Home", onClick = onGoHome) }
            Spacer(Modifier.height(LauncherSpace.sm))
            Hairline()
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LauncherSpace.gutter),
        ) {
            Spacer(Modifier.height(LauncherSpace.md))

            shieldNotice?.let { notice ->
                DoubleBezelCard(accentBorder = true) {
                    Text(notice, style = LauncherType.body, color = palette.primary)
                }
                Spacer(Modifier.height(LauncherSpace.md))
            }

            // ---- Hero: Posture & Dumb Phone Mode ---------------------------------
            DoubleBezelCard(accentBorder = activeAccent) {
                SectionHeading(
                    when {
                        focusLockActive -> "Dumb phone mode active"
                        nightShieldActive -> "Night shield active"
                        settings.shieldProfile == ShieldProfile.STRICT -> "Strict · recovery"
                        else -> "Calm shield"
                    },
                )
                Spacer(Modifier.height(LauncherSpace.xs))
                Text(
                    text = when {
                        focusLockActive -> "Locked for ${UlyssesPact.formatCountdown(focusLockRemainingMillis)}"
                        settings.shieldProfile == ShieldProfile.STRICT -> "High-friction sanctuary"
                        else -> "Balanced breathing friction"
                    },
                    style = LauncherType.editorialTitle,
                    color = palette.primary,
                )
                Spacer(Modifier.height(LauncherSpace.xs))
                SecondaryText(
                    "${settings.distract.size} shielded app${if (settings.distract.size == 1) "" else "s"}" +
                        if (urgesResistedToday > 0) " · $urgesResistedToday urge${if (urgesResistedToday == 1) "" else "s"} paused today" else "",
                )
                Spacer(Modifier.height(LauncherSpace.md))
                Hairline()
                Spacer(Modifier.height(LauncherSpace.md))
                SectionHeading("Dumb phone focus lock")
                Spacer(Modifier.height(LauncherSpace.sm))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                    verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                ) {
                    ShieldChip("25m") { onStartFocusLock(25) }
                    ShieldChip("60m") { onStartFocusLock(60) }
                    ShieldChip("2h") { onStartFocusLock(120) }
                    ShieldChip("Until morning") { onStartFocusLockUntilMorning() }
                }
                Spacer(Modifier.height(LauncherSpace.xs))
                SecondaryText("Locks shielded apps & browsers behind Night Curfew until the timer ends.")
                Spacer(Modifier.height(LauncherSpace.md))
                ChoiceRow(
                    label = "Protection posture",
                    options = listOf(
                        ShieldProfile.CALM to ShieldProfile.CALM.label,
                        ShieldProfile.STRICT to ShieldProfile.STRICT.label,
                    ),
                    selected = settings.shieldProfile,
                    onSelect = onSelectProfile,
                )
            }

            // ---- Ulysses Pact (Anti-Sabotage) ------------------------------------
            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Ulysses Pact")
            Spacer(Modifier.height(LauncherSpace.sm))
            ToggleRow(
                label = "Anti-sabotage lock",
                checked = settings.ulyssesLockEnabled || settings.shieldProfile == ShieldProfile.STRICT,
                onCheckedChange = onToggleUlysses,
            )
            Spacer(Modifier.height(LauncherSpace.xs))
            when (pactState) {
                PactState.Open -> SecondaryText(
                    "Adding protection is always instant. Turn this on to add a 10m cool-off (30m in Strict) before weakening rules.",
                )
                is PactState.Locked -> {
                    SecondaryText(pactState.reason)
                    if (!focusLockActive && !(settings.shieldProfile == ShieldProfile.STRICT && nightShieldActive)) {
                        Spacer(Modifier.height(LauncherSpace.xs))
                        QuietAction("Request unlock", onClick = onRequestUnlock)
                    }
                }
                is PactState.CoolingOff -> Text(
                    text = "Cooling off · ${UlyssesPact.formatCountdown(pactState.remainingMillis)} remaining before weakening unlocks.",
                    style = LauncherType.secondary,
                    color = palette.accent,
                )
                is PactState.Unlocked -> Text(
                    text = "Edit window open · ${UlyssesPact.formatCountdown(pactState.remainingWindowMillis)} left.",
                    style = LauncherType.secondary,
                    color = palette.accent,
                )
            }

            // ---- Circadian Night Shield & Vault ----------------------------------
            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Circadian Night Shield")
            Spacer(Modifier.height(LauncherSpace.sm))
            ToggleRow(
                label = "Dim & shield during quiet hours",
                checked = settings.nightShieldEnabled,
                onCheckedChange = onToggleNightShield,
            )
            if (settings.nightShieldEnabled) {
                Spacer(Modifier.height(LauncherSpace.xs))
                StepperRow(
                    label = "Starts",
                    valueText = AccessWindow.format(settings.nightShieldStartMinute),
                    onDecrease = { onStepNightStart(-30) },
                    onIncrease = { onStepNightStart(30) },
                    decreaseLabel = "−",
                    increaseLabel = "+",
                )
                StepperRow(
                    label = "Ends",
                    valueText = AccessWindow.format(settings.nightShieldEndMinute),
                    onDecrease = { onStepNightEnd(-30) },
                    onIncrease = { onStepNightEnd(30) },
                    decreaseLabel = "−",
                    increaseLabel = "+",
                )
                ToggleRow(
                    label = "Auto-shield browsers at night",
                    checked = settings.nightShieldBrowsers,
                    onCheckedChange = onToggleNightBrowsers,
                )
            }
            Spacer(Modifier.height(LauncherSpace.xs))
            ToggleRow(
                label = "Quarantine Vault in Strict mode",
                checked = settings.vaultEnabled,
                onCheckedChange = onToggleVault,
            )
            SecondaryText("Moves shielded apps out of the main A–Z drawer into a collapsed vault.")

            // ---- Protected Apps by Vector ----------------------------------------
            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Addiction vectors")
            Spacer(Modifier.height(LauncherSpace.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
            ) {
                RiskCategory.entries.forEach { cat ->
                    ShieldChip(
                        label = cat.label,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                    )
                }
            }
            Spacer(Modifier.height(LauncherSpace.sm))
            val categoryApps = remember(allApps, selectedCategory) {
                AddictionAppCatalog.targetsForCategory(allApps, selectedCategory)
                    .sortedBy { it.label.lowercase() }
            }
            QuietAction("Shield all ${selectedCategory.label.lowercase()}") {
                onShieldCategory(selectedCategory)
            }
            Spacer(Modifier.height(LauncherSpace.xs))
            if (categoryApps.isEmpty()) {
                EmptyNote("No ${selectedCategory.label.lowercase()} apps detected on this device.")
            } else {
                categoryApps.forEachIndexed { index, target ->
                    if (index > 0) Hairline()
                    ToggleRow(
                        label = target.label,
                        checked = target.key in settings.distract,
                        onCheckedChange = { onToggleAppShield(target.key) },
                    )
                }
            }

            // ---- Notification Hygiene & OS Guardrails ----------------------------
            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Notification hygiene & OS")
            Spacer(Modifier.height(LauncherSpace.sm))
            val shieldedTargets = remember(allApps, settings.distract) {
                allApps.filter { !it.isShortcut && it.key in settings.distract }
                    .sortedBy { it.label.lowercase() }
            }
            if (shieldedTargets.isNotEmpty()) {
                val visibleMuted = if (showAllMuted) shieldedTargets else shieldedTargets.take(6)
                visibleMuted.forEachIndexed { index, target ->
                    if (index > 0) Hairline()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = target.label,
                            style = LauncherType.body,
                            color = palette.primary,
                            modifier = Modifier.weight(1f),
                        )
                        QuietAction("Mute") { onMuteAppNotifications(target.packageName) }
                    }
                }
                if (shieldedTargets.size > 6) {
                    QuietAction(if (showAllMuted) "Show fewer" else "Show all (${shieldedTargets.size})") {
                        showAllMuted = !showAllMuted
                    }
                }
                Spacer(Modifier.height(LauncherSpace.md))
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg),
                verticalArrangement = Arrangement.spacedBy(LauncherSpace.xs),
            ) {
                QuietAction("Do Not Disturb", onClick = onOpenDndSettings)
                QuietAction("Display & Grayscale", onClick = onOpenDisplaySettings)
            }

            Spacer(Modifier.height(LauncherSpace.lg))
            // Private DNS adult-site defense card (zero permissions, blocks across all browsers).
            DoubleBezelCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { dnsExpanded = !dnsExpanded },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Adult-site filter (Private DNS)",
                            style = LauncherType.body.copy(fontWeight = FontWeight.Medium),
                            color = palette.primary,
                        )
                        SecondaryText("OS-level porn block across every browser & incognito tab.")
                    }
                    Text(
                        text = if (dnsExpanded) "Hide" else "Guide",
                        style = LauncherType.action,
                        color = palette.accent,
                    )
                }
                if (dnsExpanded) {
                    Spacer(Modifier.height(LauncherSpace.md))
                    Hairline()
                    Spacer(Modifier.height(LauncherSpace.sm))
                    SecondaryText("1. Copy a CleanBrowsing hostname below.")
                    Spacer(Modifier.height(LauncherSpace.xs))
                    SecondaryText("2. Open Network settings → Private DNS.")
                    Spacer(Modifier.height(LauncherSpace.xs))
                    SecondaryText("3. Choose \"Private DNS provider hostname\", paste, and save.")
                    Spacer(Modifier.height(LauncherSpace.md))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                    ) {
                        ShieldChip("Copy Adult Filter") { onCopyDns(DNS_ADULT) }
                        ShieldChip("Copy Family Filter") { onCopyDns(DNS_FAMILY) }
                    }
                    Spacer(Modifier.height(LauncherSpace.xs))
                    QuietAction("Open Network settings", onClick = onOpenNetworkSettings)
                }
            }

            // ---- Deep Shield Layer 2 Slot ----------------------------------------
            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Deep Shield · Phase 2 · Coming soon")
            Spacer(Modifier.height(LauncherSpace.xs))
            SecondaryText(
                "Optional on-device Local DNS VPN and Recents/Notification guard for extreme recovery — kept separate so Layer 1 runs with zero sensitive permissions on any Android device.",
            )
            Spacer(Modifier.height(LauncherSpace.xl))
        }
    }
}

@Composable
private fun ShieldChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LauncherColors.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) palette.primary else palette.background.copy(alpha = 0.65f))
            .border(LauncherSpace.hairline, if (selected) palette.primary else palette.separator, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = LauncherType.action.copy(fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
            color = if (selected) palette.background else palette.primary,
        )
    }
}

private fun openAppNotificationSettings(context: Context, packageName: String) {
    runCatching {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }.onFailure {
        openFirstAvailableSettings(context, Settings.ACTION_SETTINGS)
    }
}

private fun openFirstAvailableSettings(context: Context, vararg actions: String) {
    for (action in actions) {
        val launched = runCatching {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (launched) return
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}
