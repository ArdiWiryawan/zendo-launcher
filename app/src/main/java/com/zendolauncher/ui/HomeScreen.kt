package com.zendolauncher.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zendolauncher.core.PageType
import com.zendolauncher.core.ShieldProfile
import com.zendolauncher.core.UlyssesPact
import com.zendolauncher.core.UsageCalculator
import com.zendolauncher.data.HomeAlignment
import com.zendolauncher.data.LabelCase
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.model.LaunchTarget
import com.zendolauncher.ui.theme.HomeBackdrop
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherSpace
import com.zendolauncher.ui.theme.LauncherType
import com.zendolauncher.ui.theme.clockSizeSp
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Editorial Paper Sanctuary Home:
 * - Zero tempting search pill in the thumb zone.
 * - Circadian status whisper, editorial serif clock, 1-line daily anchor,
 *   restrained Essentials list, and quiet dock (`All apps · Shield · Usage · Settings`).
 */
@Composable
fun HomeScreen(viewModel: LauncherViewModel, state: UiState) {
    val appsPage = state.settings.home.pages.firstOrNull { it.type == PageType.APPS }
    val byKey = remember(state.visibleApps) { state.visibleApps.associateBy { it.key } }
    val targets = remember(appsPage, byKey) {
        appsPage?.config?.itemKeys?.mapNotNull { byKey[it] }.orEmpty()
    }
    val shieldedKeys = remember(
        state.settings.distract,
        state.settings.nightShieldBrowsers,
        state.allApps,
        state.nightShieldActive,
        state.focusLockActive,
    ) {
        viewModel.effectiveShieldedKeys(
            settings = state.settings,
            allApps = state.allApps,
            nightActive = state.nightShieldActive,
            focusActive = state.focusLockActive,
        )
    }

    var editingAnchor by remember { mutableStateOf(false) }

    HomeContent(
        settings = state.settings,
        targets = targets,
        shieldedKeys = shieldedKeys,
        nightShieldActive = state.nightShieldActive,
        focusLockActive = state.focusLockActive,
        focusLockRemainingMillis = state.focusLockRemainingMillis,
        urgesResistedToday = state.urgeStats.urgesResistedToday,
        usageAccess = state.usageAccess,
        totalUsageMillis = state.dailyUsage.totalForegroundMillis,
        usageByPackage = state.dailyUsage.byPackage.mapValues { it.value.foregroundMillis },
        customWallpaperBitmap = state.customWallpaperBitmap,
        undoHiddenLabel = state.undoHidden?.label,
        pinNotice = state.pinNotice,
        onLaunch = { viewModel.launch(it) },
        onToggleFavourite = { viewModel.toggleFavourite(it.key) },
        onToggleHidden = { viewModel.toggleHidden(it.key) },
        onToggleGate = { target ->
            if (!state.settings.pauseEnabled) viewModel.setPauseEnabled(true)
            viewModel.toggleDistractGuarded(target.key)
        },
        onMovePinned = { key, delta -> viewModel.reorderPinnedOnHome(key, delta) },
        onUndoHide = { viewModel.undoHide() },
        onOpenApps = { viewModel.openApps() },
        onOpenShield = { viewModel.openShield() },
        onOpenUsage = { viewModel.openUsage() },
        onOpenSettings = { viewModel.openSettings(Screen.HOME) },
        onEditAnchor = { editingAnchor = true },
        viewModel = viewModel,
    )

    if (editingAnchor) {
        DailyAnchorDialog(
            initial = state.settings.dailyAnchor,
            onSave = {
                viewModel.setDailyAnchor(it)
                editingAnchor = false
            },
            onDismiss = { editingAnchor = false },
        )
    }
}

@Composable
internal fun HomeContent(
    settings: LauncherSettings,
    targets: List<LaunchTarget>,
    shieldedKeys: Set<String>,
    nightShieldActive: Boolean,
    focusLockActive: Boolean,
    focusLockRemainingMillis: Long,
    urgesResistedToday: Int,
    usageAccess: Boolean,
    totalUsageMillis: Long,
    usageByPackage: Map<String, Long>,
    customWallpaperBitmap: Bitmap?,
    undoHiddenLabel: String?,
    pinNotice: String?,
    onLaunch: (LaunchTarget) -> Unit,
    onToggleFavourite: (LaunchTarget) -> Unit,
    onToggleHidden: (LaunchTarget) -> Unit,
    onToggleGate: (LaunchTarget) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onUndoHide: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenUsage: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditAnchor: () -> Unit,
    viewModel: LauncherViewModel? = null,
    fixedTimeText: String? = null,
) {
    val palette = LauncherColors.current
    val view = LocalView.current
    val centered = settings.homeAlignment == HomeAlignment.CENTER
    val lowercase = settings.labelCase == LabelCase.LOWERCASE
    val shieldHighlight = focusLockActive || nightShieldActive || settings.shieldProfile == ShieldProfile.STRICT

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val maxPullPx = with(density) { 24.dp.toPx() }
    val animatedShift by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = if (settings.reduceMotion) {
            spring(dampingRatio = 1f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
        },
        label = "homeSwipeShift",
    )

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(onOpenApps) {
                var accumulated = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulated = 0f
                        crossedThreshold = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        accumulated += dragAmount
                        if (accumulated < 0f) {
                            // Progressive rubber-band lift toward drawer.
                            val raw = -accumulated
                            val dampened = (raw * maxPullPx * 0.55f) / (maxPullPx + 0.55f * raw)
                            dragOffsetPx = -dampened
                            if (accumulated < -120f) {
                                if (!crossedThreshold) {
                                    crossedThreshold = true
                                    HapticCue.performTick(view)
                                }
                                change.consume()
                            }
                        } else {
                            dragOffsetPx = 0f
                        }
                    },
                    onDragEnd = {
                        if (accumulated < -120f) {
                            onOpenApps()
                        }
                        dragOffsetPx = 0f
                        accumulated = 0f
                        crossedThreshold = false
                    },
                    onDragCancel = {
                        dragOffsetPx = 0f
                        accumulated = 0f
                        crossedThreshold = false
                    },
                )
            },
    ) {
        HomeBackdrop(
            style = settings.backdropStyle,
            scrimStrength = settings.scrimStrength,
            useCustomPhoto = settings.useCustomPhoto,
            blurPhoto = settings.backdropBlur,
            customBitmap = customWallpaperBitmap,
            nightShieldActive = nightShieldActive || focusLockActive,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .graphicsLayer { translationY = animatedShift },
        ) {
            val windowInfo = LocalWindowInfo.current
            val heightDp = with(density) { windowInfo.containerSize.height.toDp() }
            val widthDp = with(density) { windowInfo.containerSize.width.toDp().value }
            val topGap = (heightDp * 0.08f).coerceIn(LauncherSpace.lg, 64.dp)

            Column(
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = LauncherSpace.gutter),
            ) {
                Spacer(Modifier.height(topGap))

                // Active circadian / focus whisper (only rendered when meaningful).
                val statusText = when {
                    focusLockActive -> "dumb phone mode · ${UlyssesPact.formatCountdown(focusLockRemainingMillis)}"
                    nightShieldActive -> "night shield · quiet hours"
                    urgesResistedToday > 0 ->
                        "$urgesResistedToday urge${if (urgesResistedToday == 1) "" else "s"} paused today"
                    else -> null
                }
                if (statusText != null) {
                    val isAccent = focusLockActive || nightShieldActive
                    Text(
                        text = if (lowercase) statusText else statusText.replaceFirstChar { it.uppercase() },
                        style = LauncherType.section.copy(letterSpacing = 0.8.sp),
                        color = if (isAccent) palette.accent else palette.secondary,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onOpenShield)
                            .padding(vertical = LauncherSpace.xs),
                    )
                    Spacer(Modifier.height(LauncherSpace.sm))
                }

                Clock(widthDp = widthDp, fixedTimeText = fixedTimeText)
                Spacer(Modifier.height(LauncherSpace.xs))
                Text(
                    text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", currentLocale())),
                    style = LauncherType.date,
                    color = palette.secondary,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )

                Spacer(Modifier.height(LauncherSpace.lg))

                // 1-line Daily Anchor (or Night Shield rest cue).
                if (nightShieldActive || focusLockActive) {
                    Text(
                        text = "put the phone down. tomorrow starts rested.",
                        style = LauncherType.editorialQuote,
                        color = palette.secondary,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    )
                } else {
                    val hasAnchor = settings.dailyAnchor.isNotBlank()
                    val anchorDisplay = if (hasAnchor) {
                        settings.dailyAnchor
                    } else if (lowercase) {
                        "set one intention"
                    } else {
                        "Set one intention"
                    }
                    Text(
                        text = anchorDisplay,
                        style = LauncherType.editorialQuote,
                        color = if (hasAnchor) palette.primary else palette.secondary,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onEditAnchor)
                            .padding(vertical = LauncherSpace.xs),
                    )
                }

                if (settings.showUsageOnHome) {
                    Spacer(Modifier.height(LauncherSpace.md))
                    val whisper = if (usageAccess && totalUsageMillis > 0L) {
                        val totalText = UsageCalculator.formatDuration(totalUsageMillis)
                        if (lowercase) "screen time · $totalText" else "Screen time · $totalText"
                    } else if (!usageAccess) {
                        if (lowercase) "screen time · tap to connect" else "Screen time · tap to connect"
                    } else {
                        null
                    }
                    if (whisper != null) {
                        Text(
                            text = whisper,
                            style = LauncherType.secondary,
                            color = palette.secondary,
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.clickable(role = Role.Button, onClick = onOpenUsage),
                        )
                    }
                }

                Spacer(Modifier.height(LauncherSpace.lg))
                // Short editorial rule separating quiet context from Essentials.
                Box(
                    Modifier
                        .width(40.dp)
                        .height(LauncherSpace.hairline)
                        .background(palette.separator),
                )
                Spacer(Modifier.height(LauncherSpace.lg))

                if (targets.isEmpty()) {
                    EmptyNote(
                        text = "No apps on Home yet. Open All apps and pin the essentials.",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(LauncherSpace.sm))
                    QuietAction("Open All apps", onClick = onOpenApps)
                } else {
                    targets.forEachIndexed { index, target ->
                        val isGated = target.key in shieldedKeys
                        val dimAtNight = (nightShieldActive || focusLockActive) && isGated
                        val usageWhisper = if (settings.showUsageOnHome && usageAccess) {
                            usageByPackage[target.packageName]
                                ?.takeIf { it >= 60_000L }
                                ?.let { UsageCalculator.formatDuration(it) }
                        } else {
                            null
                        }
                        if (viewModel != null) {
                            AppRow(
                                viewModel = viewModel,
                                target = target,
                                isFavourite = true,
                                onClick = { onLaunch(target) },
                                onToggleFavourite = { onToggleFavourite(target) },
                                onToggleHidden = { onToggleHidden(target) },
                                showPinAction = false,
                                showFavouriteDot = false,
                                lowercaseLabel = lowercase,
                                centered = centered,
                                usageWhisper = usageWhisper,
                                isGated = target.key in settings.distract,
                                onToggleGate = { onToggleGate(target) },
                                onMoveUp = if (index > 0) ({ onMovePinned(target.key, -1) }) else null,
                                onMoveDown = if (index < targets.lastIndex) ({ onMovePinned(target.key, 1) }) else null,
                                longPressMenu = true,
                                shieldTag = if (dimAtNight) "shielded" else null,
                                dimmed = dimAtNight,
                            )
                        } else {
                            PreviewEssentialRow(
                                label = if (lowercase) target.label.lowercase() else target.label,
                                usageWhisper = usageWhisper,
                                shieldTag = if (dimAtNight) "shielded" else null,
                                dimmed = dimAtNight,
                                centered = centered,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(LauncherSpace.xl))
            }

            undoHiddenLabel?.let {
                UndoNote(
                    text = "Hidden $it.",
                    actionLabel = "Undo",
                    onAction = onUndoHide,
                    modifier = Modifier.padding(horizontal = LauncherSpace.gutter),
                )
                Spacer(Modifier.height(LauncherSpace.sm))
            }

            pinNotice?.let {
                SecondaryText(it, modifier = Modifier.padding(horizontal = LauncherSpace.gutter))
                Spacer(Modifier.height(LauncherSpace.sm))
            }

            // Quiet bottom dock — intentional navigation, no tempting search pill.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = LauncherSpace.gutter, vertical = LauncherSpace.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuietAction("All apps", onClick = onOpenApps)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onOpenShield)
                        .padding(vertical = 12.dp, horizontal = 2.dp),
                ) {
                    if (shieldHighlight) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                    Text(
                        text = "Shield",
                        style = LauncherType.action,
                        color = if (shieldHighlight) palette.accent else palette.primary,
                    )
                }
                QuietAction("Usage", onClick = onOpenUsage)
                QuietAction("Settings", onClick = onOpenSettings)
            }
        }
    }
}

@Composable
private fun PreviewEssentialRow(
    label: String,
    usageWhisper: String?,
    shieldTag: String?,
    dimmed: Boolean,
    centered: Boolean,
) {
    val palette = LauncherColors.current
    val alpha = if (dimmed) 0.55f else 1f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .padding(vertical = 12.dp),
    ) {
        Text(text = label, style = LauncherType.appLabel, color = palette.primary)
        usageWhisper?.let {
            Spacer(Modifier.width(LauncherSpace.sm))
            Text(text = it, style = LauncherType.secondary, color = palette.secondary)
        }
        shieldTag?.let {
            Spacer(Modifier.width(LauncherSpace.sm))
            Text(text = it, style = LauncherType.secondary, color = palette.accent)
        }
    }
}

@Composable
private fun DailyAnchorDialog(
    initial: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LauncherColors.current
    var draft by remember(initial) { mutableStateOf(initial) }
    val shape = RoundedCornerShape(16.dp)

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(palette.surfaceElevated)
                .imePadding()
                .padding(LauncherSpace.lg),
        ) {
            SectionHeading("Daily intention")
            Spacer(Modifier.height(LauncherSpace.sm))
            Text(
                text = "One quiet line to remember before opening anything.",
                style = LauncherType.secondary,
                color = palette.secondary,
            )
            Spacer(Modifier.height(LauncherSpace.md))
            BasicTextField(
                value = draft,
                onValueChange = { draft = it.take(80) },
                singleLine = true,
                textStyle = LauncherType.editorialQuote.copy(color = palette.primary),
                cursorBrush = SolidColor(palette.accent),
                decorationBox = { inner ->
                    if (draft.isEmpty()) {
                        Text(
                            text = "e.g. finish the design draft",
                            style = LauncherType.editorialQuote,
                            color = palette.secondary,
                        )
                    }
                    inner()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            Hairline()
            Spacer(Modifier.height(LauncherSpace.md))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg, Alignment.End),
            ) {
                if (initial.isNotBlank()) {
                    QuietAction("Clear") { onSave("") }
                }
                QuietAction("Cancel", onClick = onDismiss)
                QuietAction("Save") { onSave(draft) }
            }
        }
    }
}

@Composable
private fun Clock(widthDp: Float, fixedTimeText: String? = null) {
    val now by produceState(initialValue = LocalTime.now()) {
        if (fixedTimeText != null) return@produceState
        while (true) {
            val current = LocalTime.now()
            value = current
            delay(1_000L * (60 - current.second))
        }
    }
    val locale = currentLocale()
    val configuration = LocalConfiguration.current
    val clockStyle = LauncherType.clock.copy(
        fontSize = clockSizeSp(widthDp.toInt(), configuration.fontScale).sp,
    )
    val palette = LauncherColors.current
    Text(
        text = fixedTimeText ?: now.format(DateTimeFormatter.ofPattern("HH:mm", locale)),
        style = clockStyle,
        color = palette.primary,
        maxLines = 1,
    )
}

@Composable
private fun currentLocale(): Locale = LocalConfiguration.current.locales[0]
