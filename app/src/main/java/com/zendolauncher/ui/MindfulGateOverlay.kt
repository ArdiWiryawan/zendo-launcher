package com.zendolauncher.ui

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zendolauncher.core.AppUsageSummary
import com.zendolauncher.core.FrictionPlan
import com.zendolauncher.core.MindfulGate
import com.zendolauncher.core.UsageCalculator
import com.zendolauncher.data.LabelCase
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.ui.theme.HomeBackdrop
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherSpace
import com.zendolauncher.ui.theme.LauncherType
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Breathing Chamber — Active & Escalating Friction Mindful Gate.
 *
 * Replaces passive countdown waiting with:
 *  1. Interactive **Hold-to-breathe** orb synced to gentle 1-second haptic ticks.
 *  2. Escalating friction based on daily attempts, Night Shield, and Strict/Focus Lock.
 *  3. Prefrontal re-engagement: intention chips on calm first checks, typed reason on
 *     repeat opens, and Emergency Pass phrase during Night Curfew / Dumb Phone Lock.
 */
@Composable
fun MindfulGateOverlay(
    label: String,
    settings: LauncherSettings,
    frictionPlan: FrictionPlan,
    attemptsToday: Int,
    urgesResistedToday: Int,
    nightShieldActive: Boolean,
    usageSummary: AppUsageSummary?,
    usageAccess: Boolean,
    hasNotificationPermission: Boolean,
    customWallpaperBitmap: Bitmap?,
    onConfirm: (timeboxMinutes: Int?, intention: String?) -> Unit,
    onCancel: () -> Unit,
    onOpenUsage: () -> Unit,
) {
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* If denied, app still launches cleanly without nagging. */ }

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        MindfulGateContent(
            label = label,
            settings = settings,
            frictionPlan = frictionPlan,
            attemptsToday = attemptsToday,
            urgesResistedToday = urgesResistedToday,
            nightShieldActive = nightShieldActive,
            usageSummary = usageSummary,
            usageAccess = usageAccess,
            customWallpaperBitmap = customWallpaperBitmap,
            onConfirm = onConfirm,
            onCancel = onCancel,
            onOpenUsage = onOpenUsage,
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MindfulGateContent(
    label: String,
    settings: LauncherSettings,
    frictionPlan: FrictionPlan,
    attemptsToday: Int,
    urgesResistedToday: Int,
    nightShieldActive: Boolean,
    usageSummary: AppUsageSummary?,
    usageAccess: Boolean,
    customWallpaperBitmap: Bitmap?,
    onConfirm: (timeboxMinutes: Int?, intention: String?) -> Unit,
    onCancel: () -> Unit,
    onOpenUsage: () -> Unit,
    onRequestNotificationPermission: () -> Unit = {},
) {
    val palette = LauncherColors.current
    val view = LocalView.current
    val displayLabel = if (settings.labelCase == LabelCase.LOWERCASE) label.lowercase() else label

    val requiredHoldMs = (frictionPlan.requiredHoldSeconds.coerceAtLeast(0)) * 1_000L
    var heldMillis by remember(label, requiredHoldMs) { mutableLongStateOf(0L) }
    var isHolding by remember(label, requiredHoldMs) { mutableStateOf(false) }
    var holdCompleted by remember(label, requiredHoldMs) { mutableStateOf(requiredHoldMs == 0L) }

    var selectedIntention by remember(label) { mutableStateOf<String?>(null) }
    var typedReason by remember(label) { mutableStateOf("") }
    var emergencyExpanded by remember(label) { mutableStateOf(false) }
    var emergencyDraft by remember(label) { mutableStateOf("") }
    var selectedTimebox by remember(label, frictionPlan.defaultTimeboxMinutes, settings.gateTimeboxEnabled) {
        mutableStateOf(
            when {
                !frictionPlan.allowNoTimer -> frictionPlan.defaultTimeboxMinutes
                settings.gateTimeboxEnabled -> frictionPlan.defaultTimeboxMinutes
                else -> null
            },
        )
    }

    // Active hold loop: advances while pressed with 1s haptic ticks; decays gently if released early.
    LaunchedEffect(isHolding, holdCompleted, requiredHoldMs) {
        if (holdCompleted || requiredHoldMs == 0L) return@LaunchedEffect
        var lastSecondBucket = (heldMillis / 1_000L).toInt()
        while (!holdCompleted) {
            delay(50L)
            if (isHolding) {
                heldMillis = (heldMillis + 50L).coerceAtMost(requiredHoldMs)
                val bucket = (heldMillis / 1_000L).toInt()
                if (bucket > lastSecondBucket) {
                    lastSecondBucket = bucket
                    HapticCue.performTick(view)
                }
                if (heldMillis >= requiredHoldMs) {
                    holdCompleted = true
                    HapticCue.performConfirm(view)
                }
            } else if (heldMillis > 0L) {
                heldMillis = (heldMillis - 100L).coerceAtLeast(0L)
                lastSecondBucket = (heldMillis / 1_000L).toInt()
            } else {
                break
            }
        }
    }

    val remainingSeconds = (((requiredHoldMs - heldMillis) + 999L) / 1_000L).toInt().coerceAtLeast(0)
    val holdProgress = if (requiredHoldMs > 0L) (heldMillis.toFloat() / requiredHoldMs.toFloat()).coerceIn(0f, 1f) else 1f
    val reasonSatisfied = !frictionPlan.requiresTypedReason || typedReason.trim().length >= 4
    val emergencyMatched = emergencyDraft.trim().equals(frictionPlan.emergencyPhrase, ignoreCase = true)

    Box(Modifier.fillMaxSize()) {
        HomeBackdrop(
            style = settings.backdropStyle,
            scrimStrength = settings.scrimStrength,
            useCustomPhoto = settings.useCustomPhoto,
            blurPhoto = settings.backdropBlur,
            customBitmap = customWallpaperBitmap,
            nightShieldActive = nightShieldActive || frictionPlan.isNightCurfew,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.background.copy(alpha = 0.78f)),
        )

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = LauncherSpace.gutter),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Spacer(Modifier.height(LauncherSpace.xl))
                SectionHeading(frictionPlan.tierLabel)
                Spacer(Modifier.height(LauncherSpace.xs))
                Text(
                    text = displayLabel,
                    style = LauncherType.editorialTitle,
                    color = palette.primary,
                )

                // Reality mirror: neutral factual context without guilt.
                val mirrorParts = buildList {
                    if (usageAccess) add(UsageCalculator.formatCompactMirror(usageSummary))
                    if (attemptsToday > 0) add("Attempt #${attemptsToday + 1} today")
                    if (urgesResistedToday > 0) add("$urgesResistedToday paused today")
                }
                if (mirrorParts.isNotEmpty()) {
                    Spacer(Modifier.height(LauncherSpace.xs))
                    SecondaryText(mirrorParts.joinToString(" · "))
                }
                Spacer(Modifier.height(LauncherSpace.sm))
                Text(
                    text = settings.pauseMessage,
                    style = LauncherType.body,
                    color = palette.secondary,
                )

                Spacer(Modifier.height(LauncherSpace.lg))
                Hairline()
                Spacer(Modifier.height(LauncherSpace.lg))

                if (!holdCompleted) {
                    // Stage 1: Active Hold-to-Breathe Chamber
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val orbAccent = if (nightShieldActive || frictionPlan.isNightCurfew) {
                            palette.accent
                        } else {
                            palette.primary
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(188.dp)
                                .semantics {
                                    contentDescription = "Hold to breathe for $remainingSeconds seconds"
                                }
                                .pointerInput(label, requiredHoldMs) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        isHolding = true
                                        do {
                                            val event = awaitPointerEvent()
                                        } while (event.changes.any { it.pressed })
                                        isHolding = false
                                    }
                                },
                        ) {
                            // 4s inhale / 4s exhale organic pulse while held.
                            val breathPhase = sin((heldMillis / 4_000.0) * PI).toFloat().coerceIn(0f, 1f)
                            val innerFraction = if (isHolding) 0.38f + 0.42f * breathPhase else 0.34f
                            Canvas(Modifier.fillMaxSize()) {
                                val radius = size.minDimension / 2f - 8.dp.toPx()
                                drawCircle(
                                    color = palette.separator,
                                    radius = radius,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                                drawArc(
                                    color = orbAccent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * holdProgress,
                                    useCenter = false,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                                )
                                drawCircle(
                                    color = orbAccent.copy(alpha = if (isHolding) 0.22f else 0.10f),
                                    radius = radius * innerFraction,
                                )
                                drawCircle(
                                    color = orbAccent.copy(alpha = if (isHolding) 0.55f else 0.28f),
                                    radius = radius * innerFraction * 0.45f,
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isHolding) "${remainingSeconds}s" else "Hold",
                                    style = LauncherType.editorialTitle,
                                    color = palette.primary,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = when {
                                        !isHolding -> "press & breathe"
                                        (heldMillis / 4_000L) % 2L == 0L -> "inhale slowly"
                                        else -> "exhale slowly"
                                    },
                                    style = LauncherType.secondary,
                                    color = palette.secondary,
                                )
                            }
                        }

                        Spacer(Modifier.height(LauncherSpace.md))
                        Text(
                            text = "Hold to breathe · ${remainingSeconds}s",
                            style = LauncherType.body,
                            color = palette.primary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(LauncherSpace.xs))
                        SecondaryText("Notice the urge before opening.")
                        Spacer(Modifier.height(LauncherSpace.lg))
                        GateButton(
                            text = "Put it down",
                            emphasized = true,
                            onClick = {
                                HapticCue.performConfirm(view)
                                onCancel()
                            },
                        )
                    }
                } else if (frictionPlan.isNightCurfew) {
                    // Branch A: Night Curfew / Dumb Phone Lock
                    Text(
                        text = "Quiet hours are active. Your rested self asked to protect this time.",
                        style = LauncherType.editorialQuote,
                        color = palette.primary,
                    )
                    Spacer(Modifier.height(LauncherSpace.md))
                    GateButton(
                        text = "Put it down",
                        emphasized = true,
                        onClick = {
                            HapticCue.performConfirm(view)
                            onCancel()
                        },
                    )
                    Spacer(Modifier.height(LauncherSpace.lg))
                    if (!emergencyExpanded) {
                        QuietAction("Emergency pass (5m)") {
                            emergencyExpanded = true
                        }
                    } else {
                        SectionHeading("Emergency pass")
                        Spacer(Modifier.height(LauncherSpace.xs))
                        SecondaryText("Type: ${frictionPlan.emergencyPhrase}")
                        Spacer(Modifier.height(LauncherSpace.sm))
                        BasicTextField(
                            value = emergencyDraft,
                            onValueChange = { emergencyDraft = it },
                            singleLine = true,
                            textStyle = LauncherType.body.copy(color = palette.primary),
                            cursorBrush = SolidColor(palette.accent),
                            decorationBox = { inner ->
                                if (emergencyDraft.isEmpty()) {
                                    Text(
                                        text = frictionPlan.emergencyPhrase,
                                        style = LauncherType.body,
                                        color = palette.secondary.copy(alpha = 0.6f),
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "Emergency pass phrase" },
                        )
                        Spacer(Modifier.height(LauncherSpace.xs))
                        Hairline()
                        Spacer(Modifier.height(LauncherSpace.md))
                        if (emergencyMatched) {
                            GateButton(
                                text = "Open for 5m",
                                emphasized = false,
                                onClick = {
                                    onRequestNotificationPermission()
                                    onConfirm(5, "Emergency pass")
                                },
                            )
                        } else {
                            SecondaryText("Match the phrase exactly to unlock a 5-minute pass.")
                        }
                    }
                } else if (MindfulGate.isBoredIntention(selectedIntention)) {
                    // Branch B: Calm pivot when user admits checking out of boredom.
                    Text(
                        text = "No pressure to open this right now.",
                        style = LauncherType.body,
                        color = palette.primary,
                    )
                    Spacer(Modifier.height(LauncherSpace.xs))
                    SecondaryText(
                        "Most quick checks turn into scrolling. Put the phone down, or redirect to something intentional.",
                    )
                    Spacer(Modifier.height(LauncherSpace.md))
                    Column(verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm)) {
                        GateButton(
                            text = "Put it down",
                            emphasized = true,
                            onClick = {
                                HapticCue.performConfirm(view)
                                onCancel()
                            },
                        )
                        if (usageAccess) {
                            QuietAction("View usage", onClick = {
                                onCancel()
                                onOpenUsage()
                            })
                        }
                        Spacer(Modifier.height(LauncherSpace.sm))
                        QuietAction("Open anyway (5m check-in)") {
                            onConfirm(if (settings.gateTimeboxEnabled) 5 else null, selectedIntention)
                        }
                    }
                } else if (frictionPlan.requiresTypedReason) {
                    // Branch C: Escalated repeat check / Night Shield (typed real reason)
                    SectionHeading("Why are you opening this right now?")
                    Spacer(Modifier.height(LauncherSpace.sm))
                    BasicTextField(
                        value = typedReason,
                        onValueChange = { typedReason = it.take(120) },
                        singleLine = true,
                        textStyle = LauncherType.body.copy(color = palette.primary),
                        cursorBrush = SolidColor(palette.accent),
                        decorationBox = { inner ->
                            if (typedReason.isEmpty()) {
                                Text(
                                    text = "Write a brief, honest reason…",
                                    style = LauncherType.body,
                                    color = palette.secondary,
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Reason for opening" },
                    )
                    Spacer(Modifier.height(LauncherSpace.xs))
                    Hairline()
                    Spacer(Modifier.height(LauncherSpace.md))
                    GateChip(
                        label = MindfulGate.BORED_INTENTION,
                        selected = false,
                        onClick = { selectedIntention = MindfulGate.BORED_INTENTION },
                    )
                    if (settings.gateTimeboxEnabled || !frictionPlan.allowNoTimer) {
                        Spacer(Modifier.height(LauncherSpace.lg))
                        TimeboxSelector(
                            selectedTimebox = selectedTimebox,
                            allowNoTimer = frictionPlan.allowNoTimer,
                            onSelect = { mins ->
                                selectedTimebox = mins
                                if (mins != null) onRequestNotificationPermission()
                            },
                        )
                    }
                } else {
                    // Branch D: Calm first check (intention chips + timebox)
                    SectionHeading("What brings you here?")
                    Spacer(Modifier.height(LauncherSpace.sm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                        verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
                    ) {
                        MindfulGate.DEFAULT_INTENTIONS.forEach { intention ->
                            val selected = selectedIntention == intention
                            GateChip(
                                label = intention,
                                selected = selected,
                                onClick = { selectedIntention = intention },
                            )
                        }
                    }

                    if (settings.gateTimeboxEnabled) {
                        Spacer(Modifier.height(LauncherSpace.lg))
                        TimeboxSelector(
                            selectedTimebox = selectedTimebox,
                            allowNoTimer = frictionPlan.allowNoTimer,
                            onSelect = { mins ->
                                selectedTimebox = mins
                                if (mins != null) onRequestNotificationPermission()
                            },
                        )
                    }
                }

                Spacer(Modifier.height(LauncherSpace.xl))
            }

            // Bottom actions: Take a break / Cancel always reachable.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = LauncherSpace.md),
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val canContinue = holdCompleted &&
                    !frictionPlan.isNightCurfew &&
                    !MindfulGate.isBoredIntention(selectedIntention) &&
                    reasonSatisfied
                if (canContinue) {
                    QuietAction(
                        text = "Continue",
                        onClick = {
                            val finalIntention = typedReason.trim().ifEmpty { selectedIntention }
                            onConfirm(selectedTimebox, finalIntention)
                        },
                    )
                }
                QuietAction("Take a break", onClick = onCancel)
                QuietAction("Cancel", onClick = onCancel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimeboxSelector(
    selectedTimebox: Int?,
    allowNoTimer: Boolean,
    onSelect: (Int?) -> Unit,
) {
    SectionHeading("Remind me after")
    Spacer(Modifier.height(LauncherSpace.sm))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
        verticalArrangement = Arrangement.spacedBy(LauncherSpace.sm),
    ) {
        MindfulGate.TIMEBOX_OPTIONS_MINUTES.forEach { mins ->
            GateChip(
                label = "${mins}m",
                selected = selectedTimebox == mins,
                onClick = { onSelect(mins) },
            )
        }
        if (allowNoTimer) {
            GateChip(
                label = "No timer",
                selected = selectedTimebox == null,
                onClick = { onSelect(null) },
            )
        }
    }
}

@Composable
private fun GateChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LauncherColors.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) palette.primary else palette.background.copy(alpha = 0.6f))
            .border(LauncherSpace.hairline, if (selected) palette.primary else palette.separator, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = LauncherType.action.copy(fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal),
            color = if (selected) palette.background else palette.primary,
        )
    }
}

@Composable
private fun GateButton(text: String, emphasized: Boolean, onClick: () -> Unit) {
    val palette = LauncherColors.current
    val shape = RoundedCornerShape(999.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(LauncherSpace.touchTarget)
            .clip(shape)
            .background(if (emphasized) palette.primary else palette.separator)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = text,
            style = LauncherType.action,
            color = if (emphasized) palette.background else palette.primary,
        )
    }
}
