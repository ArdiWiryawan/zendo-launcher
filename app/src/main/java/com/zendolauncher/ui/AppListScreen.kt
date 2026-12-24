package com.zendolauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zendolauncher.core.AddictionAppCatalog
import com.zendolauncher.core.AppQuery
import com.zendolauncher.core.ShieldProfile
import com.zendolauncher.core.UsageCalculator
import com.zendolauncher.model.LaunchTarget
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherSpace
import com.zendolauncher.ui.theme.LauncherType
import kotlinx.coroutines.launch

/** The bucket for labels that do not normalise to a letter: digits and symbols. */
private const val NON_LETTER_BUCKET = "#"

/**
 * Asymmetric App Drawer:
 * - Does NOT auto-summon the keyboard unless [UiState.autoFocusSearch] is explicitly set,
 *   reducing impulsive searches.
 * - Tactile alphabet scrubber rail with per-letter haptic ticks for Dumb-Phone speed.
 * - In Strict Mode, shielded apps are moved into a collapsed **Quarantine Vault** at the bottom.
 */
@Composable
fun AppListScreen(viewModel: LauncherViewModel, state: UiState) {
    val palette = LauncherColors.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    // Only auto-focus when explicitly requested — never ambush the user with the keyboard.
    LaunchedEffect(state.autoFocusSearch) {
        if (state.autoFocusSearch) {
            focusRequester.requestFocus()
            keyboard?.show()
            viewModel.consumeAutoFocusSearch()
        }
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = viewModel.drawerIndex,
        initialFirstVisibleItemScrollOffset = viewModel.drawerOffset,
    )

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

    val vaultActive = state.settings.shieldProfile == ShieldProfile.STRICT &&
        state.settings.vaultEnabled &&
        state.query.isBlank()

    var vaultExpanded by remember { mutableStateOf(false) }
    var scrubbingLetter by remember { mutableStateOf<String?>(null) }

    val list = state.results
    val calmApps = remember(list, shieldedKeys, vaultActive) {
        if (vaultActive) list.filter { it.key !in shieldedKeys } else list
    }
    val vaultApps = remember(list, shieldedKeys, vaultActive) {
        if (vaultActive) list.filter { it.key in shieldedKeys } else emptyList()
    }

    // Build letter groups and LazyColumn item indices for the tactile scrubber rail.
    val grouped = remember(calmApps, state.query) {
        if (state.query.isBlank()) calmApps.groupBy { letterOf(it.label) } else emptyMap()
    }
    val letterIndices = remember(grouped) {
        val map = LinkedHashMap<String, Int>()
        var cursor = 0
        grouped.forEach { (letter, group) ->
            map[letter] = cursor
            cursor += 1 + group.size
        }
        map
    }
    val letters = remember(letterIndices) { letterIndices.keys.toList() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = LauncherSpace.gutter),
    ) {
        Spacer(Modifier.height(LauncherSpace.lg))
        Column(
            Modifier
                .fillMaxWidth()
                .pointerInput(viewModel) {
                    var accumulated = 0f
                    detectVerticalDragGestures(
                        onDragStart = { accumulated = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            accumulated += dragAmount
                            if (accumulated > 120f) change.consume()
                        },
                        onDragEnd = {
                            if (accumulated > 120f) viewModel.goHome()
                            accumulated = 0f
                        },
                        onDragCancel = { accumulated = 0f },
                    )
                },
        ) {
            ScreenTitle("All apps") { QuietAction("Home", onClick = { viewModel.goHome() }) }
            Spacer(Modifier.height(LauncherSpace.md))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = state.query,
                onValueChange = { viewModel.setQuery(it) },
                singleLine = true,
                textStyle = LauncherType.appLabel.copy(color = palette.primary),
                cursorBrush = SolidColor(palette.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                decorationBox = { inner ->
                    if (state.query.isEmpty()) {
                        Text("Search", style = LauncherType.appLabel, color = palette.secondary)
                    }
                    inner()
                },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .semantics { contentDescription = "Search apps" },
            )
            if (state.query.isNotEmpty()) {
                QuietAction("Clear", onClick = { viewModel.clearQuery() })
            }
        }

        Spacer(Modifier.height(LauncherSpace.sm))
        Hairline()
        Spacer(Modifier.height(LauncherSpace.md))

        val headingText = when {
            state.query.isNotBlank() -> "Results"
            vaultActive && vaultApps.isNotEmpty() -> "${calmApps.size} apps · ${vaultApps.size} vaulted"
            else -> "${list.size} apps"
        }
        SectionHeading(headingText)
        Spacer(Modifier.height(LauncherSpace.sm))

        if (list.isEmpty()) {
            EmptyNote(
                when {
                    state.isLoading -> "Looking for apps…"
                    state.query.isBlank() -> "No launchable apps found."
                    else -> "Nothing matches \"${state.query}\"."
                },
            )
            Spacer(Modifier.weight(1f))
        } else {
            DisposableEffect(Unit) {
                onDispose {
                    viewModel.drawerIndex = listState.firstVisibleItemIndex
                    viewModel.drawerOffset = listState.firstVisibleItemScrollOffset
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = if (state.query.isBlank() && letters.size >= 4) 24.dp else 0.dp),
                    state = listState,
                ) {
                    if (state.query.isBlank()) {
                        grouped.forEach { (letter, group) ->
                            stickyHeader(key = "letter-$letter") { LetterHeader(letter) }
                            items(group, key = { it.key }) { target ->
                                AppListRow(
                                    viewModel = viewModel,
                                    state = state,
                                    target = target,
                                    isShielded = target.key in shieldedKeys,
                                    shieldTag = if (target.key in shieldedKeys) "shielded" else null,
                                    dimmed = (state.nightShieldActive || state.focusLockActive) && target.key in shieldedKeys,
                                )
                            }
                        }
                        if (vaultActive && vaultApps.isNotEmpty()) {
                            item(key = "quarantine-vault") {
                                Spacer(Modifier.height(LauncherSpace.lg))
                                QuarantineVaultCard(
                                    apps = vaultApps,
                                    expanded = vaultExpanded,
                                    onToggle = {
                                        HapticCue.performTick(view)
                                        val nextExpanded = !vaultExpanded
                                        vaultExpanded = nextExpanded
                                        if (nextExpanded) {
                                            scope.launch {
                                                listState.animateScrollToItem(
                                                    (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0),
                                                )
                                            }
                                        }
                                    },
                                    viewModel = viewModel,
                                    state = state,
                                )
                                Spacer(Modifier.height(LauncherSpace.lg))
                            }
                        }
                    } else {
                        items(list, key = { it.key }) { target ->
                            val inVault = state.settings.shieldProfile == ShieldProfile.STRICT &&
                                state.settings.vaultEnabled &&
                                target.key in shieldedKeys
                            val tag = when {
                                inVault -> "vault"
                                target.key in shieldedKeys -> "shielded"
                                else -> null
                            }
                            AppListRow(
                                viewModel = viewModel,
                                state = state,
                                target = target,
                                isShielded = target.key in shieldedKeys,
                                shieldTag = tag,
                                dimmed = inVault,
                            )
                        }
                    }
                }

                // Tactile Alphabet Scrubber Rail.
                if (state.query.isBlank() && letters.size >= 4) {
                    AlphabetScrubberRail(
                        letters = letters,
                        activeLetter = scrubbingLetter,
                        onSelectLetter = { letter ->
                            if (scrubbingLetter != letter) {
                                scrubbingLetter = letter
                                HapticCue.performTick(view)
                                letterIndices[letter]?.let { idx ->
                                    scope.launch { listState.scrollToItem(idx) }
                                }
                            }
                        },
                        onRelease = { scrubbingLetter = null },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(24.dp)
                            .padding(vertical = LauncherSpace.sm),
                    )
                }

                // Floating calm letter indicator while scrubbing.
                this@Column.AnimatedVisibility(
                    visible = scrubbingLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 36.dp, top = LauncherSpace.sm),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated),
                    ) {
                        Text(
                            text = scrubbingLetter.orEmpty(),
                            style = LauncherType.editorialTitle.copy(fontSize = 20.sp),
                            color = palette.primary,
                        )
                    }
                }
            }
        }

        state.undoHidden?.let {
            UndoNote(
                text = "Hidden ${it.label}.",
                actionLabel = "Undo",
                onAction = { viewModel.undoHide() },
            )
            Spacer(Modifier.height(LauncherSpace.sm))
        }

        state.pinNotice?.let {
            SecondaryText(it)
            Spacer(Modifier.height(LauncherSpace.sm))
        }

        Spacer(Modifier.height(LauncherSpace.md))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg),
        ) {
            QuietAction("Shield", onClick = { viewModel.openShield() })
            QuietAction("Settings", onClick = { viewModel.openSettings(Screen.APPS) })
            QuietAction("Refresh", onClick = { viewModel.refreshApps() })
        }
        Spacer(Modifier.height(LauncherSpace.sm))
    }
}

@Composable
private fun QuarantineVaultCard(
    apps: List<LaunchTarget>,
    expanded: Boolean,
    onToggle: () -> Unit,
    viewModel: LauncherViewModel,
    state: UiState,
) {
    val palette = LauncherColors.current
    DoubleBezelCard(accentBorder = true) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(vertical = LauncherSpace.xs),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Quarantine Vault · ${apps.size} shielded",
                    style = LauncherType.body.copy(fontWeight = FontWeight.Medium),
                    color = palette.primary,
                )
                SecondaryText(
                    if (expanded) "Tap to tuck shielded apps back out of sight."
                    else "Out of sight in Strict mode. Tap to view.",
                )
            }
            Text(
                text = if (expanded) "Hide" else "Open",
                style = LauncherType.action,
                color = palette.accent,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(LauncherSpace.sm))
            Hairline()
            Spacer(Modifier.height(LauncherSpace.xs))
            apps.forEach { target ->
                val catTag = AddictionAppCatalog.categoryOf(target)?.tag ?: "shielded"
                AppListRow(
                    viewModel = viewModel,
                    state = state,
                    target = target,
                    isShielded = true,
                    shieldTag = catTag,
                    dimmed = true,
                )
            }
        }
    }
}

@Composable
private fun AlphabetScrubberRail(
    letters: List<String>,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LauncherColors.current
    var railHeight by remember { mutableStateOf(1) }

    fun letterAt(y: Float): String? {
        if (letters.isEmpty() || railHeight <= 0) return null
        val fraction = (y / railHeight.toFloat()).coerceIn(0f, 0.9999f)
        val idx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
        return letters[idx]
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
        modifier = modifier
            .onSizeChanged { railHeight = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectTapGestures(
                    onPress = { offset ->
                        letterAt(offset.y)?.let(onSelectLetter)
                        tryAwaitRelease()
                        onRelease()
                    },
                )
            }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> letterAt(offset.y)?.let(onSelectLetter) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        letterAt(change.position.y)?.let(onSelectLetter)
                    },
                    onDragEnd = onRelease,
                    onDragCancel = onRelease,
                )
            },
    ) {
        letters.forEach { letter ->
            val selected = letter == activeLetter
            Text(
                text = letter,
                style = LauncherType.section.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) palette.accent else palette.secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

internal fun letterOf(label: String): String {
    val first = AppQuery.normalize(label).firstOrNull() ?: return NON_LETTER_BUCKET
    return if (first.isLetter()) first.uppercaseChar().toString() else NON_LETTER_BUCKET
}

@Composable
private fun AppListRow(
    viewModel: LauncherViewModel,
    state: UiState,
    target: LaunchTarget,
    isShielded: Boolean = false,
    shieldTag: String? = null,
    dimmed: Boolean = false,
) {
    val pinnedKeys = remember(state.settings.home) {
        state.settings.home.pages.flatMap { it.config.itemKeys }.toSet()
    }
    val usageWhisper = if (state.settings.showUsageOnHome && state.usageAccess) {
        state.dailyUsage.byPackage[target.packageName]
            ?.takeIf { it.foregroundMillis >= 60_000L }
            ?.let { UsageCalculator.formatDuration(it.foregroundMillis) }
    } else {
        null
    }
    AppRow(
        viewModel = viewModel,
        target = target,
        isFavourite = target.key in pinnedKeys,
        onClick = { viewModel.launch(target) },
        onToggleFavourite = { viewModel.toggleFavourite(target.key) },
        onToggleHidden = { viewModel.toggleHidden(target.key) },
        usageWhisper = usageWhisper,
        isGated = isShielded || target.key in state.settings.distract,
        onToggleGate = {
            if (!state.settings.pauseEnabled) viewModel.setPauseEnabled(true)
            viewModel.toggleDistractGuarded(target.key)
        },
        showPinAction = true,
        shieldTag = shieldTag,
        dimmed = dimmed,
    )
}

@Composable
private fun LetterHeader(letter: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(LauncherColors.current.background)
            .padding(vertical = LauncherSpace.sm),
    ) {
        SectionHeading(letter)
    }
}
