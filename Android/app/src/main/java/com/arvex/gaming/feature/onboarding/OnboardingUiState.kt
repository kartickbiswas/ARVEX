package com.arvex.gaming.feature.onboarding

import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.model.Game

/** The four onboarding steps, in enum order. Only the visible ones run. */
enum class OnboardingStep {
    Welcome,
    Permissions,
    Preparation,
    Ready,
}

/**
 * One optional-access row with its live state. [state] is `null` until the first real read.
 * [actionable] is true only when an implemented feature needs this access and the user can
 * still act on it in onboarding; otherwise the optional setup step is omitted.
 */
data class OnboardingPermissionRow(
    val kind: PermissionKind,
    val state: PermissionState?,
    val actionable: Boolean = false,
)

/** One preparation row. A step is finished honestly or not claimed at all. */
sealed interface PrepStepState {
    data object Waiting : PrepStepState
    data object Running : PrepStepState
    data object Done : PrepStepState

    /** The check answered, but some readings are not supported on this device. */
    data object Partial : PrepStepState
    data object Unavailable : PrepStepState
}

/** Result of the real installed-game scan. No count exists until discovery answers. */
sealed interface PrepGamesResult {
    data object NotStarted : PrepGamesResult
    data object Scanning : PrepGamesResult
    data class Found(val games: List<Game>) : PrepGamesResult
    data object Failed : PrepGamesResult
    data object Skipped : PrepGamesResult
}

/** Result of the one device snapshot. Counts come from the six real metric fields. */
sealed interface PrepDeviceResult {
    data object NotStarted : PrepDeviceResult
    data object Checking : PrepDeviceResult
    data class Checked(val availableCount: Int, val totalCount: Int) : PrepDeviceResult
    data object Unavailable : PrepDeviceResult
    data object Skipped : PrepDeviceResult
}

/** Immutable onboarding state. Every number in it came from a repository read. */
data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val permissions: List<OnboardingPermissionRow> = emptyList(),
    val preferencesLoaded: PrepStepState = PrepStepState.Waiting,
    val historyLoaded: PrepStepState = PrepStepState.Waiting,
    val games: PrepGamesResult = PrepGamesResult.NotStarted,
    val device: PrepDeviceResult = PrepDeviceResult.NotStarted,
    val isCompleting: Boolean = false,
    val completionFailed: Boolean = false,
) {
    /** Steps visible in this real state, derived from actionable permissions. */
    val visibleSteps: List<OnboardingStep>
        get() = onboardingVisibleSteps(permissions)

    /** Games for the Ready shelf; empty until discovery produced a real list. */
    val discoveredGames: List<Game>
        get() = (games as? PrepGamesResult.Found)?.games.orEmpty()

    /**
     * True while any preparation read is still running. The screen shows Skip only while this is
     * true, because after completion there is nothing left to skip.
     */
    val preparationRunning: Boolean
        get() = games is PrepGamesResult.Scanning ||
            games is PrepGamesResult.NotStarted ||
            device is PrepDeviceResult.Checking ||
            device is PrepDeviceResult.NotStarted ||
            preferencesLoaded == PrepStepState.Running ||
            historyLoaded == PrepStepState.Running
}
