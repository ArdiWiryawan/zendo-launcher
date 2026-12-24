package com.zendolauncher.ui

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zendolauncher.LauncherActivity
import com.zendolauncher.core.FrictionEngine
import com.zendolauncher.core.MindfulGate
import com.zendolauncher.core.ShieldProfile
import com.zendolauncher.data.LabelCase
import com.zendolauncher.data.LauncherSettings
import com.zendolauncher.data.ThemeMode
import com.zendolauncher.model.LaunchTarget
import com.zendolauncher.ui.theme.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class MindfulGateTest {

    @get:Rule
    val rule = createAndroidComposeRule<LauncherActivity>()

    private val vm: LauncherViewModel
        get() = ViewModelProvider(rule.activity)[LauncherViewModel::class.java]

    private fun instagram() = LaunchTarget("com.instagram.android", ".Main", "Instagram")

    @Before
    fun setUp() {
        vm.setPauseEnabled(true)
        vm.setPauseDelaySeconds(0)
        vm.setGateTimeboxEnabled(true)
        vm.setLabelCase(LabelCase.LOWERCASE)
        vm.setNightShieldEnabled(false)
        vm.setShieldProfile(ShieldProfile.CALM)
        vm.setUlyssesLockEnabled(false)
        vm.state.value.settings.distract.toList().forEach { vm.toggleDistract(it) }
        vm.cancelPause()
        vm.goHome()
        rule.waitForIdle()
    }

    @Test
    fun zeroDelay_showsIntentionPromptAndTimeboxes() {
        val target = instagram()
        vm.toggleDistract(target.key)
        vm.launch(target)
        rule.waitForIdle()

        rule.onNodeWithText("Mindful pause").assertIsDisplayed()
        rule.onNodeWithText("instagram").assertIsDisplayed()
        rule.onNodeWithText("What brings you here?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Remind me after").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("10m").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun choosingBoredIntention_offersPutItDownPivot_andCancelsCleanly() {
        val target = instagram()
        val beforeResisted = vm.state.value.urgeStats.urgesResistedToday
        vm.toggleDistract(target.key)
        vm.launch(target)
        rule.waitForIdle()

        rule.onNodeWithText(MindfulGate.BORED_INTENTION).performScrollTo().performClick()
        rule.waitForIdle()

        rule.onNodeWithText("No pressure to open this right now.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Put it down").performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("Check calendar").assertCountEquals(0)
        rule.onNodeWithText("Open anyway (5m check-in)").performScrollTo().assertIsDisplayed()
        rule.onAllNodesWithText("Continue").assertCountEquals(0)

        rule.onNodeWithText("Put it down").performScrollTo().performClick()
        rule.waitForIdle()
        assertNull(vm.state.value.pendingPause)
        assertTrue(vm.state.value.urgeStats.urgesResistedToday >= beforeResisted + 1)
    }

    @Test
    fun breathDelay_holdsContinueUntilHeld() {
        val target = instagram()
        vm.setPauseDelaySeconds(3)
        vm.toggleDistract(target.key)
        vm.launch(target)
        rule.waitForIdle()

        rule.onNodeWithText("Notice the urge before opening.").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Hold").assertIsDisplayed()
        rule.onAllNodesWithText("Continue").assertCountEquals(0)
        rule.onNodeWithText("Take a break").performClick()
        rule.waitForIdle()
        assertNull(vm.state.value.pendingPause)
    }

    @Test
    fun repeatCheck_requiresTypedReasonBeforeContinue() {
        rule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                LauncherTheme(mode = ThemeMode.DARK) {
                    MindfulGateContent(
                        label = "Instagram",
                        settings = LauncherSettings(),
                        frictionPlan = FrictionEngine.compute(
                            profile = ShieldProfile.CALM,
                            baseDelaySeconds = 0,
                            attemptsToday = 2,
                            nightShieldActive = false,
                            focusLockActive = false,
                        ).copy(requiredHoldSeconds = 0),
                        attemptsToday = 2,
                        urgesResistedToday = 0,
                        nightShieldActive = false,
                        usageSummary = null,
                        usageAccess = false,
                        customWallpaperBitmap = null,
                        onConfirm = { _, _ -> },
                        onCancel = {},
                        onOpenUsage = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Why are you opening this right now?").assertIsDisplayed()
        rule.onAllNodesWithText("Continue").assertCountEquals(0)

        rule.onNodeWithContentDescription("Reason for opening").performTextInput("Reply to Budi")
        rule.waitForIdle()
        rule.onNodeWithText("Continue").assertIsDisplayed()
    }

    @Test
    fun strictNightCurfew_requiresEmergencyPhrase() {
        rule.activityRule.scenario.onActivity { activity ->
            activity.setContent {
                LauncherTheme(mode = ThemeMode.DARK, nightShieldActive = true) {
                    MindfulGateContent(
                        label = "Chrome",
                        settings = LauncherSettings(shieldProfile = ShieldProfile.STRICT),
                        frictionPlan = FrictionEngine.compute(
                            profile = ShieldProfile.STRICT,
                            baseDelaySeconds = 5,
                            attemptsToday = 0,
                            nightShieldActive = true,
                            focusLockActive = false,
                        ).copy(requiredHoldSeconds = 0),
                        attemptsToday = 0,
                        urgesResistedToday = 2,
                        nightShieldActive = true,
                        usageSummary = null,
                        usageAccess = false,
                        customWallpaperBitmap = null,
                        onConfirm = { _, _ -> },
                        onCancel = {},
                        onOpenUsage = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithText("Quiet hours are active. Your rested self asked to protect this time.").assertIsDisplayed()
        rule.onAllNodesWithText("Continue").assertCountEquals(0)

        rule.onNodeWithText("Emergency pass (5m)").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Open for 5m").assertCountEquals(0)

        rule.onNodeWithContentDescription("Emergency pass phrase")
            .performTextInput(FrictionEngine.EMERGENCY_PHRASE)
        rule.waitForIdle()
        rule.onNodeWithText("Open for 5m").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun continueWithPurpose_launchesAndClearsPending() {
        val target = instagram()
        vm.toggleDistract(target.key)
        vm.launch(target)
        rule.waitForIdle()

        rule.onNodeWithText("Reply / messages").performScrollTo().performClick()
        rule.onNodeWithText("No timer").performScrollTo().performClick()
        rule.onNodeWithText("Continue").performClick()
        rule.waitForIdle()

        assertNull(vm.state.value.pendingPause)
        assertEquals(Screen.HOME, vm.state.value.screen)
    }
}
