package com.zendolauncher.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zendolauncher.BuildConfig
import com.zendolauncher.core.SocialAppDefaults
import com.zendolauncher.data.HomeAlignment
import com.zendolauncher.data.LabelCase
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.data.ThemeMode
import com.zendolauncher.platform.UsageRepository
import com.zendolauncher.ui.theme.BackdropStyle
import com.zendolauncher.ui.theme.HomeBackdrop
import com.zendolauncher.ui.theme.LauncherColors
import com.zendolauncher.ui.theme.LauncherSpace
import com.zendolauncher.ui.theme.LauncherType
import com.zendolauncher.ui.theme.label

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: LauncherViewModel, state: UiState) {
    val palette = LauncherColors.current
    val context = LocalContext.current

    val labels = remember(state.allApps) { state.allApps.associate { it.key to it.label } }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.importWallpaperPhoto(it) } }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LauncherSpace.gutter),
        ) {
            Spacer(Modifier.height(LauncherSpace.lg))
            ScreenTitle("Settings") { QuietAction("Home", onClick = { viewModel.goHome() }) }

            // ---- Appearance ---------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.lg))
            Hairline()
            Spacer(Modifier.height(LauncherSpace.md))
            SectionHeading("Appearance")
            Spacer(Modifier.height(LauncherSpace.sm))

            WallpaperPreviewCard(
                settings = state.settings,
                customBitmap = state.customWallpaperBitmap,
                nightShieldActive = state.nightShieldActive || state.focusLockActive,
            )
            Spacer(Modifier.height(LauncherSpace.md))

            ChoiceRow(
                label = "Theme",
                options = listOf(
                    ThemeMode.LIGHT to "Warm Sage",
                    ThemeMode.DARK to "Matte Charcoal",
                ),
                selected = state.settings.theme,
                onSelect = { viewModel.setTheme(it) },
            )
            Spacer(Modifier.height(LauncherSpace.md))
            ChoiceRow(
                label = "Atmosphere",
                options = listOf(
                    BackdropStyle.MATTE to BackdropStyle.MATTE.label(),
                    BackdropStyle.WINDOW_SHADOW to BackdropStyle.WINDOW_SHADOW.label(),
                    BackdropStyle.WASHI_LINEN to BackdropStyle.WASHI_LINEN.label(),
                    BackdropStyle.MORNING_MIST to BackdropStyle.MORNING_MIST.label(),
                ),
                selected = state.settings.backdropStyle,
                onSelect = { viewModel.setBackdropStyle(it) },
            )
            Spacer(Modifier.height(LauncherSpace.xs))
            SecondaryText(
                "Layers subtly over matte or your custom photo. Watch the preview above to compare.",
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg),
                verticalArrangement = Arrangement.spacedBy(LauncherSpace.xs),
            ) {
                QuietAction("Choose photo") { photoPickerLauncher.launch(arrayOf("image/*")) }
                if (state.customWallpaperBitmap != null) {
                    QuietAction("Remove photo") { viewModel.clearWallpaperPhoto() }
                }
            }
            if (state.customWallpaperBitmap != null && state.settings.useCustomPhoto) {
                Spacer(Modifier.height(LauncherSpace.sm))
                ToggleRow(
                    label = "Soft blur on photo",
                    checked = state.settings.backdropBlur,
                    onCheckedChange = { viewModel.setBackdropBlur(it) },
                )
            }
            Spacer(Modifier.height(LauncherSpace.md))
            ChoiceRow(
                label = "Home alignment",
                options = listOf(
                    HomeAlignment.CENTER to "Center",
                    HomeAlignment.LEFT to "Left",
                ),
                selected = state.settings.homeAlignment,
                onSelect = { viewModel.setHomeAlignment(it) },
            )
            Spacer(Modifier.height(LauncherSpace.md))
            ChoiceRow(
                label = "Home app labels",
                options = listOf(
                    LabelCase.LOWERCASE to "lowercase",
                    LabelCase.ORIGINAL to "Original",
                ),
                selected = state.settings.labelCase,
                onSelect = { viewModel.setLabelCase(it) },
            )

            // ---- Screen Usage --------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Screen Usage")
            Spacer(Modifier.height(LauncherSpace.sm))
            ToggleRow(
                label = "Screen usage whispers",
                checked = state.settings.showUsageOnHome,
                onCheckedChange = { viewModel.setShowUsageOnHome(it) },
            )
            Spacer(Modifier.height(LauncherSpace.xs))
            SecondaryText(
                if (state.usageAccess) {
                    "Usage access is on. Today's duration shows quietly beside apps and inside the Mindful Gate."
                } else {
                    "Optional, offline only. On Android 13+, if Usage Access shows \"Restricted setting\", " +
                        "open App Info → top-right ⋮ menu → Allow restricted settings first."
                },
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(LauncherSpace.lg),
                verticalArrangement = Arrangement.spacedBy(LauncherSpace.xs),
            ) {
                QuietAction("Open screen usage") { viewModel.openUsage() }
                if (!state.usageAccess) {
                    QuietAction("Grant usage access") {
                        UsageRepository(context).openUsageAccessSettings()
                    }
                    QuietAction("Open App Info") {
                        openAppDetailsSettings(context)
                    }
                }
            }

            // ---- Mindful Gate --------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Mindful Gate")
            Spacer(Modifier.height(LauncherSpace.sm))
            ToggleRow(
                label = "Pause before opening",
                checked = state.settings.pauseEnabled,
                onCheckedChange = { viewModel.setPauseEnabled(it) },
            )
            Spacer(Modifier.height(LauncherSpace.xs))
            SecondaryText(
                "Pauses with an active hold-to-breathe delay, asks your intention, and escalates on repeat checks.",
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            QuietAction("Open Shield hub") { viewModel.openShield() }
            Spacer(Modifier.height(LauncherSpace.md))
            val gatedCandidates = remember(state.allApps, state.settings.distract) {
                state.allApps
                    .filter { !it.isShortcut && (SocialAppDefaults.isSocialTarget(it) || it.key in state.settings.distract) }
                    .sortedWith(
                        compareByDescending<com.zendolauncher.model.LaunchTarget> { it.key in state.settings.distract }
                            .thenBy { it.label.lowercase() },
                    )
            }
            if (gatedCandidates.isEmpty()) {
                EmptyNote("No doomscrolling apps detected yet.")
            } else {
                gatedCandidates.forEachIndexed { index, target ->
                    if (index > 0) Hairline()
                    ToggleRow(
                        label = target.label,
                        checked = target.key in state.settings.distract,
                        onCheckedChange = { viewModel.toggleDistract(target.key) },
                    )
                }
            }
            Spacer(Modifier.height(LauncherSpace.xs))
            SecondaryText("Long-press any app on Home or in All apps to gate or ungate it.")

            // ---- Apps ----------------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Apps")
            Spacer(Modifier.height(LauncherSpace.sm))
            SecondaryText(
                "Open All apps to pin essentials to Home, hide apps, or long-press any app for quick actions.",
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            QuietAction("Open All apps", onClick = { viewModel.openApps() })
            if (state.settings.hidden.isNotEmpty()) {
                Spacer(Modifier.height(LauncherSpace.md))
                SecondaryText("Hidden apps")
                state.settings.hidden.sorted().forEachIndexed { index, key ->
                    if (index > 0) Hairline()
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            labels[key] ?: key.substringBefore('/'),
                            style = LauncherType.body,
                            color = palette.primary,
                            modifier = Modifier.weight(1f),
                        )
                        QuietAction("Unhide") { viewModel.toggleHidden(key) }
                    }
                }
            }

            // ---- Home app ------------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("Home app")
            Spacer(Modifier.height(LauncherSpace.sm))
            SecondaryText(
                if (state.isDefaultHome) {
                    "This launcher is your default Home app."
                } else {
                    "This launcher is not the default Home app yet."
                },
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            QuietAction("Open Home app settings") {
                openSystemSettings(context, Settings.ACTION_HOME_SETTINGS)
            }

            // ---- About ---------------------------------------------------------------

            Spacer(Modifier.height(LauncherSpace.xl))
            SectionHeading("About")
            Spacer(Modifier.height(LauncherSpace.sm))
            SecondaryText(
                "Zendo Launcher ${BuildConfig.VERSION_NAME}, a standalone calm home screen.",
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            QuietAction("Reopen onboarding") { viewModel.showOnboarding() }
            Spacer(Modifier.height(LauncherSpace.xl))
        }
    }
}

/**
 * Live preview inside Appearance Settings so users can immediately compare
 * Theme + Custom photo + Atmosphere (Window shadow / Washi linen / Morning mist).
 */
@Composable
private fun WallpaperPreviewCard(
    settings: LauncherSettings,
    customBitmap: Bitmap?,
    nightShieldActive: Boolean = false,
) {
    val palette = LauncherColors.current
    val centered = settings.homeAlignment == HomeAlignment.CENTER
    val lowercase = settings.labelCase == LabelCase.LOWERCASE
    val shape = RoundedCornerShape(16.dp)
    val sampleApps = listOf("Phone", "Notes", "Calendar").map {
        if (lowercase) it.lowercase() else it
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(shape)
            .border(LauncherSpace.hairline, palette.separator, shape),
    ) {
        HomeBackdrop(
            style = settings.backdropStyle,
            scrimStrength = settings.scrimStrength,
            useCustomPhoto = settings.useCustomPhoto,
            blurPhoto = settings.backdropBlur,
            customBitmap = customBitmap,
            nightShieldActive = nightShieldActive,
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = LauncherSpace.lg, vertical = LauncherSpace.md),
        ) {
            Text(
                text = "09:41",
                style = LauncherType.clock.copy(fontSize = 32.sp),
                color = palette.primary,
            )
            Spacer(Modifier.height(LauncherSpace.sm))
            sampleApps.forEach { app ->
                Text(
                    text = app,
                    style = LauncherType.body,
                    color = palette.primary,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
        }
    }
}

private fun openSystemSettings(context: Context, action: String) {
    runCatching {
        context.startActivity(
            Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openAppDetailsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
