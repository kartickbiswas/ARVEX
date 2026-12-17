package com.arvex.gaming.feature.onboarding

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Test tag of the two-column onboarding body. */
const val OnboardingTwoColumnTestTag: String = "arvex.onboarding.two_column"

/**
 * Whether onboarding uses its genuine two-column layout.
 *
 * Two columns need real room on both axes: at least 600 dp of width and 320 dp of usable height
 * (after system insets), with a normal or moderately scaled font. A portrait phone, a short
 * window, or a large font scale falls back to one scrollable column instead of squeezing two
 * narrow columns into the screen.
 */
internal fun onboardingUsesTwoColumns(width: Dp, height: Dp, fontScale: Float): Boolean =
    width >= 600.dp && height >= 320.dp && fontScale <= 1.3f

/**
 * Whether the window is short enough (landscape phone) to use compact spacing, smaller card
 * padding and a smaller Ready badge. Text sizes are never reduced.
 */
internal fun onboardingUsesCompactLayout(height: Dp): Boolean = height < 420.dp

/**
 * Ready icon-shelf tile edge as a share of the window height, clamped to the 48 dp minimum
 * target and the 76 dp home tile size, so the shelf fits short landscape windows without
 * shrinking text.
 */
internal fun onboardingShelfTileSize(windowHeight: Dp): Dp =
    (windowHeight * 0.16f).coerceIn(48.dp, 76.dp)

/**
 * Visible steps derived from real state, in order. Optional setup appears only when at least
 * one permission row is actionable (an implemented feature needs it and the user can still act
 * on it). The production app has no actionable permission yet, so it runs the three-screen flow
 * Welcome → Getting ready → Ready. No navigation index or progress count is hardcoded.
 */
internal fun onboardingVisibleSteps(
    permissions: List<OnboardingPermissionRow>,
): List<OnboardingStep> = buildList {
    add(OnboardingStep.Welcome)
    if (permissions.any { it.actionable }) add(OnboardingStep.Permissions)
    add(OnboardingStep.Preparation)
    add(OnboardingStep.Ready)
}

/**
 * Step-bar position for [step] inside [steps]: a zero-based bar index and the bar count, with
 * Welcome left out of the bar. Returns `null` when no bar is shown (Welcome, or an unknown step).
 */
internal fun onboardingStepProgress(
    steps: List<OnboardingStep>,
    step: OnboardingStep,
): Pair<Int, Int>? {
    val index = steps.indexOf(step)
    if (index <= 0) return null
    return (index - 1) to (steps.size - 1)
}

/** Which subtitle the Ready step may honestly show. */
internal enum class OnboardingReadySubtitleKind {
    /** Discovery answered with a real list (possibly empty). The library is ready. */
    LibraryReady,

    /** Discovery did not answer. The library could not be checked yet. */
    LibraryNotReady,

    /** The user skipped preparation before the scan finished. */
    ScanSkipped,
}

/**
 * The Ready subtitle depends on the real discovery result. "Your game library is ready." is used
 * only when discovery succeeded, never for a failed or skipped scan.
 */
internal fun onboardingReadySubtitleKind(games: PrepGamesResult): OnboardingReadySubtitleKind =
    when (games) {
        is PrepGamesResult.Found -> OnboardingReadySubtitleKind.LibraryReady
        PrepGamesResult.Skipped -> OnboardingReadySubtitleKind.ScanSkipped
        PrepGamesResult.Failed,
        PrepGamesResult.NotStarted,
        PrepGamesResult.Scanning,
        -> OnboardingReadySubtitleKind.LibraryNotReady
    }
