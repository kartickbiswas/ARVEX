package com.arvex.gaming.feature.onboarding

import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingLayoutTest {

    @Test
    fun landscapeWithNormalFont_usesTwoColumns() {
        assertTrue(onboardingUsesTwoColumns(width = 906.dp, height = 360.dp, fontScale = 1f))
    }

    @Test
    fun portrait_usesSingleColumn() {
        assertFalse(onboardingUsesTwoColumns(width = 360.dp, height = 800.dp, fontScale = 1f))
    }

    @Test
    fun landscapeWithLargeFont_usesSingleColumn() {
        assertFalse(onboardingUsesTwoColumns(width = 906.dp, height = 360.dp, fontScale = 2f))
    }

    @Test
    fun narrowWidth_usesSingleColumn() {
        assertFalse(onboardingUsesTwoColumns(width = 599.dp, height = 400.dp, fontScale = 1f))
    }

    @Test
    fun shortHeight_usesSingleColumn() {
        assertFalse(onboardingUsesTwoColumns(width = 900.dp, height = 319.dp, fontScale = 1f))
    }

    @Test
    fun moderateFontAtThreshold_usesTwoColumns() {
        assertTrue(onboardingUsesTwoColumns(width = 600.dp, height = 320.dp, fontScale = 1.3f))
    }

    @Test
    fun shortWindow_usesCompactSpacing() {
        assertTrue(onboardingUsesCompactLayout(height = 360.dp))
        assertTrue(onboardingUsesCompactLayout(height = 419.dp))
        assertFalse(onboardingUsesCompactLayout(height = 420.dp))
        assertFalse(onboardingUsesCompactLayout(height = 800.dp))
    }

    @Test
    fun shelfTileSize_adaptsToHeightAndStaysWithinBounds() {
        assertEquals(48.dp, onboardingShelfTileSize(windowHeight = 200.dp))
        assertEquals(76.dp, onboardingShelfTileSize(windowHeight = 1000.dp))
        val landscape = onboardingShelfTileSize(windowHeight = 360.dp)
        assertTrue(landscape >= 48.dp)
        assertTrue(landscape < 76.dp)
    }

    @Test
    fun visibleSteps_omitOptionalSetupWhenNoPermissionIsActionable() {
        val rows = listOf(
            OnboardingPermissionRow(PermissionKind.USAGE_ACCESS, PermissionState.NotGranted),
            OnboardingPermissionRow(
                PermissionKind.DRAW_OVER_OTHER_APPS,
                PermissionState.NotGranted,
                actionable = true,
            ),
        )
        assertTrue(onboardingVisibleSteps(emptyList()).none { it == OnboardingStep.Permissions })
        assertEquals(
            listOf(
                OnboardingStep.Welcome,
                OnboardingStep.Permissions,
                OnboardingStep.Preparation,
                OnboardingStep.Ready,
            ),
            onboardingVisibleSteps(rows),
        )
    }

    @Test
    fun stepProgress_usesVisibleStepCountForThreeAndFourScreens() {
        val three = listOf(
            OnboardingStep.Welcome,
            OnboardingStep.Preparation,
            OnboardingStep.Ready,
        )
        assertNull(onboardingStepProgress(three, OnboardingStep.Welcome))
        assertEquals(0 to 2, onboardingStepProgress(three, OnboardingStep.Preparation))
        assertEquals(1 to 2, onboardingStepProgress(three, OnboardingStep.Ready))

        val four = listOf(
            OnboardingStep.Welcome,
            OnboardingStep.Permissions,
            OnboardingStep.Preparation,
            OnboardingStep.Ready,
        )
        assertEquals(0 to 3, onboardingStepProgress(four, OnboardingStep.Permissions))
        assertEquals(1 to 3, onboardingStepProgress(four, OnboardingStep.Preparation))
        assertEquals(2 to 3, onboardingStepProgress(four, OnboardingStep.Ready))
    }

    @Test
    fun readySubtitle_isReadyOnlyWhenDiscoverySucceeded() {
        assertEquals(
            OnboardingReadySubtitleKind.LibraryReady,
            onboardingReadySubtitleKind(PrepGamesResult.Found(emptyList())),
        )
        assertEquals(
            OnboardingReadySubtitleKind.LibraryNotReady,
            onboardingReadySubtitleKind(PrepGamesResult.Failed),
        )
        assertEquals(
            OnboardingReadySubtitleKind.LibraryNotReady,
            onboardingReadySubtitleKind(PrepGamesResult.NotStarted),
        )
        assertEquals(
            OnboardingReadySubtitleKind.LibraryNotReady,
            onboardingReadySubtitleKind(PrepGamesResult.Scanning),
        )
        assertEquals(
            OnboardingReadySubtitleKind.ScanSkipped,
            onboardingReadySubtitleKind(PrepGamesResult.Skipped),
        )
    }

    @Test
    fun preparationRunning_isTrueWhileAnyReadIsPending() {
        assertTrue(OnboardingUiState().preparationRunning)
        assertFalse(
            OnboardingUiState(
                preferencesLoaded = PrepStepState.Done,
                historyLoaded = PrepStepState.Done,
                games = PrepGamesResult.Found(emptyList()),
                device = PrepDeviceResult.Checked(availableCount = 5, totalCount = 6),
            ).preparationRunning,
        )
        assertFalse(
            OnboardingUiState(
                preferencesLoaded = PrepStepState.Unavailable,
                historyLoaded = PrepStepState.Unavailable,
                games = PrepGamesResult.Skipped,
                device = PrepDeviceResult.Skipped,
            ).preparationRunning,
        )
    }
}
