package com.zendolauncher

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zendolauncher.core.FrictionEngine
import com.zendolauncher.data.SettingsStore
import com.zendolauncher.data.ThemeMode
import com.zendolauncher.ui.AppListScreen
import com.zendolauncher.ui.BackupRestoreDialog
import com.zendolauncher.ui.CalendarScreen
import com.zendolauncher.ui.ClearHistoryDialog
import com.zendolauncher.ui.HighlightEditorScreen
import com.zendolauncher.ui.HistoryScreen
import com.zendolauncher.ui.HomeScreen
import com.zendolauncher.ui.LauncherViewModel
import com.zendolauncher.ui.MindfulGateOverlay
import com.zendolauncher.ui.OnboardingScreen
import com.zendolauncher.ui.Screen
import com.zendolauncher.ui.SettingsScreen
import com.zendolauncher.ui.ShieldScreen
import com.zendolauncher.ui.TaskEditorScreen
import com.zendolauncher.ui.UsageScreen
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherTheme
import kotlinx.coroutines.delay

/**
 * The home screen. singleTask + stateNotNeeded + clearTaskOnLaunch in the manifest
 * keep it as a stateless root: pressing Home always returns here with no stale task.
 */
class LauncherActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // The window background and the system-bar icon appearance are painted by the
        // window manager before the first Compose frame, so they cannot come from the
        // Compose palette (see SystemBarIcons below, which only reaches the post-Compose
        // window). The manifest theme follows the *system* night mode through values-night,
        // but the theme here is app-controlled, so an explicit choice must be applied to
        // the window before it exists: setTheme() after super.onCreate() is too late.
        when (SettingsStore(this).read().theme) {
            ThemeMode.LIGHT -> setTheme(R.style.Theme_ZendoLauncher_Light)
            ThemeMode.DARK -> setTheme(R.style.Theme_ZendoLauncher_Dark)
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.focusLockActive, state.pactState) {
                while (state.focusLockActive || state.pactState is com.zendolauncher.core.PactState.CoolingOff ||
                    state.pactState is com.zendolauncher.core.PactState.Unlocked
                ) {
                    delay(1_000L)
                    viewModel.tickShieldClock()
                }
            }
            LauncherTheme(
                mode = state.settings.theme,
                nightShieldActive = state.nightShieldActive || state.focusLockActive,
            ) {
                SystemBarIcons()
                LauncherRoot(viewModel, state)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onStart()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHomeState()
    }

    override fun onStop() {
        viewModel.onStop()
        super.onStop()
    }
}

/**
 * Keeps the system-bar icons readable against the launcher's own background.
 *
 * enableEdgeToEdge()'s default SystemBarStyle.auto decides icon colour from the *system*
 * dark setting, but this launcher's theme is app-controlled (state.settings.theme). On a
 * dark system with the Light theme chosen, the default leaves light icons over a
 * near-white background: invisible clock, battery and notifications. Deriving the
 * appearance from the resolved palette instead makes the two agree in every combination.
 * The transparent scrims from enableEdgeToEdge() are left alone; only icon appearance
 * is overridden here.
 */
@Composable
private fun SystemBarIcons() {
    val dark = LauncherColors.current.isDark
    val view = LocalView.current
    SideEffect {
        val window = (view.context as Activity).window
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

@Composable
private fun LauncherRoot(viewModel: LauncherViewModel, state: com.zendolauncher.ui.UiState) {
    // Back ownership, most-specific last (last registered wins):
    // screens first, then Home edit mode, then ephemeral overlays, then pause dialog.
    // Plain Home registers nothing, so Back falls to the system: no meaningless slide,
    // no duplicate Home destination, no pager move, and no conflict with edge-back.
    // Onboarding owns its own handler in its screen.
    BackHandler(enabled = state.screen == Screen.SETTINGS) {
        viewModel.backFromSettings()
    }
    BackHandler(enabled = state.screen == Screen.APPS) {
        viewModel.goHome()
    }
    BackHandler(
        enabled = state.screen == Screen.CALENDAR || state.screen == Screen.HISTORY ||
            state.screen == Screen.USAGE || state.screen == Screen.SHIELD,
    ) {
        viewModel.goHome()
    }
    BackHandler(enabled = state.screen == Screen.HOME && state.addingPage) {
        viewModel.closeAddPage()
    }
    BackHandler(enabled = state.screen == Screen.HOME && state.pageEditing) {
        viewModel.leavePageEdit()
    }
    BackHandler(enabled = state.screen == Screen.HOME && state.showAllHighlights) {
        viewModel.closeAllHighlights()
    }
    BackHandler(enabled = state.screen == Screen.HOME && state.showAllTasks) {
        viewModel.closeAllTasks()
    }
    BackHandler(enabled = state.screen == Screen.HIGHLIGHT_EDITOR) {
        viewModel.backFromHighlightEditor()
    }
    BackHandler(enabled = state.screen == Screen.TASK_EDITOR) {
        viewModel.backFromTaskEditor()
    }
    BackHandler(enabled = state.showDiscardHighlight) {
        viewModel.cancelDiscardHighlight()
    }
    BackHandler(enabled = state.showDiscardTask) {
        viewModel.cancelDiscardTask()
    }
    BackHandler(enabled = state.confirmDeleteHighlightId != null) {
        viewModel.cancelDeleteHighlight()
    }
    BackHandler(enabled = state.confirmDeleteTaskId != null) {
        viewModel.cancelDeleteTask()
    }
    BackHandler(enabled = state.confirmClearHistory) {
        viewModel.cancelClearHistory()
    }
    BackHandler(enabled = state.backupPreview != null) {
        viewModel.cancelBackupRestore()
    }
    BackHandler(enabled = state.pendingPause != null) {
        viewModel.cancelPause()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(LauncherColors.current.background),
    ) {
        val transitionMs = if (state.settings.reduceMotion) 0 else 180
        AnimatedContent(
            targetState = state.screen,
            transitionSpec = {
                fadeIn(animationSpec = tween(transitionMs)) togetherWith
                    fadeOut(animationSpec = tween(transitionMs))
            },
            label = "screenTransition",
        ) { targetScreen ->
            when (targetScreen) {
                Screen.ONBOARDING -> OnboardingScreen(viewModel, state)
                Screen.HOME -> HomeScreen(viewModel, state)
                Screen.APPS -> AppListScreen(viewModel, state)
                Screen.SETTINGS -> SettingsScreen(viewModel, state)
                Screen.SHIELD -> ShieldScreen(viewModel, state)
                Screen.CALENDAR -> CalendarScreen(viewModel, state)
                Screen.HISTORY -> HistoryScreen(viewModel, state)
                Screen.USAGE -> UsageScreen(viewModel, state)
                Screen.HIGHLIGHT_EDITOR -> HighlightEditorScreen(viewModel, state)
                Screen.TASK_EDITOR -> TaskEditorScreen(viewModel, state)
            }
        }
        // Launcher-level pre-launch only: the Mindful Gate interposes here, over whichever
        // list the tap came from, and Home underneath is untouched.
        state.pendingPause?.let { target ->
            val attempts = state.urgeStats.attemptsFor(target.key)
            val plan = state.pendingFrictionPlan ?: FrictionEngine.compute(
                profile = state.settings.shieldProfile,
                baseDelaySeconds = state.settings.pauseDelaySeconds,
                attemptsToday = attempts,
                nightShieldActive = state.nightShieldActive,
                focusLockActive = state.focusLockActive,
            )
            MindfulGateOverlay(
                label = target.label,
                settings = state.settings,
                frictionPlan = plan,
                attemptsToday = attempts,
                urgesResistedToday = state.urgeStats.urgesResistedToday,
                nightShieldActive = state.nightShieldActive || state.focusLockActive,
                usageSummary = state.dailyUsage.byPackage[target.packageName],
                usageAccess = state.usageAccess,
                hasNotificationPermission = state.hasNotificationPermission,
                customWallpaperBitmap = state.customWallpaperBitmap,
                onConfirm = { mins, intention -> viewModel.confirmPause(mins, intention) },
                onCancel = { viewModel.cancelPause(resisted = true) },
                onOpenUsage = { viewModel.openUsage() },
            )
        }
        // The restore preview and the one destructive confirmation. Rendered at the
        // root so they can appear over Settings or History, whichever asked.
        state.backupPreview?.let {
            BackupRestoreDialog(
                preview = it,
                onRestore = { viewModel.confirmBackupRestore() },
                onCancel = { viewModel.cancelBackupRestore() },
            )
        }
        if (state.confirmClearHistory) {
            ClearHistoryDialog(
                onConfirm = { viewModel.confirmClearHistory() },
                onCancel = { viewModel.cancelClearHistory() },
            )
        }
    }
}
