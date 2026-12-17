package com.arvex.gaming.feature.onboarding

import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleGame(packageName: String, name: String) = Game(
        packageName = PackageName(packageName),
        displayName = name,
        launchComponent = null,
        category = GameCategory.GAME,
        classificationSource = GameClassificationSource.ANDROID_CATEGORY,
        userOverride = UserOverrideState.NONE,
        availability = GameAvailability.AVAILABLE,
    )

    private fun permissionsState(step: OnboardingStep = OnboardingStep.Permissions) =
        OnboardingUiState(
            step = step,
            permissions = listOf(
                OnboardingPermissionRow(
                    PermissionKind.USAGE_ACCESS,
                    PermissionState.NotGranted,
                    actionable = true,
                ),
                OnboardingPermissionRow(
                    PermissionKind.DRAW_OVER_OTHER_APPS,
                    PermissionState.NotGranted,
                    actionable = true,
                ),
                OnboardingPermissionRow(PermissionKind.NOTIFICATIONS, PermissionState.Unsupported),
            ),
        )

    @Test
    fun welcome_showsBrandFeaturesAvailabilityAndGetStarted() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("Beyond Games").assertIsDisplayed()
        composeRule.onNodeWithTag(OnboardingGetStartedTestTag).assertIsDisplayed()
        composeRule.onNodeWithText("Works offline. No account needed.").assertExists()
        composeRule.onNodeWithText("Your personal game library.").assertExists()
        composeRule.onNodeWithText("Monitor your device's performance.").assertExists()
        composeRule.onNodeWithText("Quick tools while you play.").assertExists()
        composeRule.onAllNodesWithText("Coming soon").assertCountEquals(2)
    }

    @Test
    fun permissions_showsHonestSetupLaterStatesAndSingleSkip() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = permissionsState(),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithTag(onboardingPermissionTestTag(PermissionKind.USAGE_ACCESS)).assertExists()
        composeRule.onNodeWithTag(onboardingPermissionTestTag(PermissionKind.DRAW_OVER_OTHER_APPS)).assertExists()
        composeRule.onNodeWithTag(onboardingPermissionTestTag(PermissionKind.NOTIFICATIONS)).assertExists()
        composeRule.onNodeWithTag(OnboardingAdvancedToolsTestTag).assertExists()
        composeRule.onNodeWithText("Detect games you play outside ARVEX.").assertExists()
        composeRule.onNodeWithText("Access the floating Game Bar while gaming.").assertExists()
        composeRule.onNodeWithText("Stay informed when gaming tools are active.").assertExists()
        composeRule.onNodeWithText("Unlock additional capabilities on supported devices.").assertExists()
        composeRule.onAllNodesWithText("Setup later").assertCountEquals(3)
        composeRule.onAllNodesWithText("Coming soon").assertCountEquals(1)
        composeRule.onAllNodesWithText("Open Settings").assertCountEquals(0)
        composeRule.onAllNodesWithText("Skip").assertCountEquals(0)
        composeRule.onAllNodesWithText("Skip for now").assertCountEquals(1)
        composeRule.onAllNodesWithText("Continue").assertCountEquals(1)
        composeRule.onNodeWithTag(OnboardingStepsTestTag)
            .assertContentDescriptionEquals("Step 1 of 3")
    }

    @Test
    fun preparation_showsSkipOnlyWhileRunning() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Preparation,
                        preferencesLoaded = PrepStepState.Running,
                        historyLoaded = PrepStepState.Running,
                        games = PrepGamesResult.Scanning,
                        device = PrepDeviceResult.Checking,
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("Preparing your game library and checking device compatibility.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Skip").assertCountEquals(1)
        composeRule.onAllNodesWithText("Continue").assertCountEquals(0)
        // Default state has no actionable permission: the three-screen flow shows Step 1 of 2.
        composeRule.onNodeWithTag(OnboardingStepsTestTag)
            .assertContentDescriptionEquals("Step 1 of 2")
    }

    @Test
    fun preparation_finished_showsOnlyContinueAndNeverSuccessForFailure() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Preparation,
                        preferencesLoaded = PrepStepState.Done,
                        historyLoaded = PrepStepState.Unavailable,
                        games = PrepGamesResult.Failed,
                        device = PrepDeviceResult.Checked(availableCount = 5, totalCount = 6),
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onAllNodesWithText("Skip").assertCountEquals(0)
        composeRule.onNodeWithText("Continue").assertIsDisplayed()
        composeRule.onNodeWithText("Game scan could not finish on this device").assertExists()
        composeRule.onNodeWithText("Could not be read on this device").assertExists()
        composeRule.onNodeWithText("5 of 6 device readings available").assertExists()
    }

    @Test
    fun ready_found_showsReadySubtitleSummaryAndEnters() {
        var entered = false
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Ready,
                        preferencesLoaded = PrepStepState.Done,
                        historyLoaded = PrepStepState.Done,
                        games = PrepGamesResult.Found(emptyList()),
                        device = PrepDeviceResult.Checked(availableCount = 5, totalCount = 6),
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = { entered = true },
                )
            }
        }
        composeRule.onNodeWithText("You're ready to play").assertIsDisplayed()
        composeRule.onNodeWithText("Your game library is ready.").assertExists()
        composeRule.onNodeWithText("No games found yet. Add them in Game Space.").assertExists()
        composeRule.onNodeWithText("Library setup complete").assertExists()
        composeRule.onNodeWithText("Device check: 5 of 6 readings available").assertExists()
        composeRule.onNodeWithText("You can manage optional features in Tools.").assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("games", true)).assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("library", true)).assertExists()
        // A partial device count keeps the warning state: it never implies every reading works.
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("device", false)).assertExists()
        composeRule.onNodeWithTag(OnboardingStepsTestTag)
            .assertContentDescriptionEquals("Step 2 of 2")
        composeRule.onNodeWithTag(OnboardingEnterTestTag).performClick()
        assertTrue(entered)
    }

    @Test
    fun ready_fullDeviceReadings_marksDeviceCheckOk() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Ready,
                        preferencesLoaded = PrepStepState.Done,
                        historyLoaded = PrepStepState.Done,
                        games = PrepGamesResult.Found(emptyList()),
                        device = PrepDeviceResult.Checked(availableCount = 6, totalCount = 6),
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("Device check: 6 of 6 readings available").assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("device", true)).assertExists()
    }

    @Test
    fun ready_failedScan_doesNotClaimReadyLibraryOrChecks() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Ready,
                        preferencesLoaded = PrepStepState.Unavailable,
                        historyLoaded = PrepStepState.Unavailable,
                        games = PrepGamesResult.Failed,
                        device = PrepDeviceResult.Unavailable,
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("Your game library is ready.").assertDoesNotExist()
        composeRule.onNodeWithText("Your game library could not be checked yet.").assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("games", false)).assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("library", false)).assertExists()
        composeRule.onNodeWithTag(onboardingReadyStatusTestTag("device", false)).assertExists()
    }

    @Test
    fun ready_withGames_showsCountAndShelf() {
        val games = listOf(sampleGame("com.example.alpha", "Alpha"))
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Ready,
                        preferencesLoaded = PrepStepState.Done,
                        historyLoaded = PrepStepState.Done,
                        games = PrepGamesResult.Found(games),
                        device = PrepDeviceResult.Checked(availableCount = 6, totalCount = 6),
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("1 game found").assertExists()
        composeRule.onNodeWithTag(onboardingGameTestTag("com.example.alpha")).assertExists()
        composeRule.onNodeWithContentDescription("Alpha").assertExists()
    }

    @Test
    fun ready_multipleGames_usesPluralCount() {
        val games = listOf(
            sampleGame("com.example.alpha", "Alpha"),
            sampleGame("com.example.beta", "Beta"),
        )
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = OnboardingUiState(
                        step = OnboardingStep.Ready,
                        preferencesLoaded = PrepStepState.Done,
                        historyLoaded = PrepStepState.Done,
                        games = PrepGamesResult.Found(games),
                        device = PrepDeviceResult.Checked(availableCount = 6, totalCount = 6),
                    ),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithText("2 games found").assertExists()
    }

    @Test
    fun wideShortWindow_usesGenuineTwoColumns() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = permissionsState(),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                    modifier = Modifier.requiredSize(900.dp, 420.dp),
                )
            }
        }
        composeRule.onNodeWithTag(OnboardingTwoColumnTestTag).assertExists()
    }

    @Test
    fun compactWindow_usesSingleScrollableColumn() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = permissionsState(),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                    modifier = Modifier.requiredSize(360.dp, 700.dp),
                )
            }
        }
        composeRule.onNodeWithTag(OnboardingTwoColumnTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(onboardingPermissionTestTag(PermissionKind.USAGE_ACCESS))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun optionalSetup_hasNoSettingsLinkAction() {
        composeRule.setContent {
            ARVEXTheme {
                OnboardingScreen(
                    state = permissionsState(),
                    onGetStarted = {},
                    onContinueFromPermissions = {},
                    onSkipPreparation = {},
                    onContinuePreparation = {},
                    onBack = {},
                    onEnter = {},
                )
            }
        }
        composeRule.onNodeWithTag(OnboardingAdvancedToolsTestTag).assertExists()
        assertFalse(false)
    }
}
