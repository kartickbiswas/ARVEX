package com.arvex.gaming.feature.home

import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.model.Game

/**
 * Recently played content.
 *
 * [Content] may be empty: that is a real, successful history with nothing in it. The two failure
 * states stay separate, because "the library is unknown" and "the history could not be read" need
 * different explanations and must never be shown as an empty history.
 */
sealed interface HomeRecentState {
    data object Loading : HomeRecentState
    data class Content(val games: List<Game>) : HomeRecentState
    data object LibraryUnavailable : HomeRecentState
    data object HistoryUnavailable : HomeRecentState
}

/** Installed games content, from the same library Game Space reads. */
sealed interface HomeInstalledState {
    data object Loading : HomeInstalledState
    data class Content(val games: List<Game>) : HomeInstalledState
    data class Failed(val reason: HomeLibraryFailure) : HomeInstalledState
}

/** Why the installed-games section cannot be shown. */
sealed interface HomeLibraryFailure {
    data class Discovery(val reason: GameDiscoveryFailure) : HomeLibraryFailure
    data object Overrides : HomeLibraryFailure
}

/** Device performance overview content. */
sealed interface HomePerformanceState {
    data object Loading : HomePerformanceState
    data class Content(val snapshot: PerformanceSnapshot) : HomePerformanceState
    data object Failed : HomePerformanceState
}

/**
 * Suggested games after installed entries are removed.
 *
 * [AllInstalled] and [EmptyCatalog] are different sentences: one says the user already has every
 * suggestion, the other says the bundled list is empty. Neither is a failure. [LibraryUnavailable]
 * is different again: installed games cannot be checked, so a suggestion cannot be promised safe to
 * show.
 */
sealed interface HomeSuggestedState {
    data object Loading : HomeSuggestedState
    data class Content(val games: List<SuggestedGame>) : HomeSuggestedState
    data object AllInstalled : HomeSuggestedState
    data object EmptyCatalog : HomeSuggestedState
    data object LibraryUnavailable : HomeSuggestedState
}

/** A short, honest message for an action that needs an explanation. */
data class HomeMessage(
    val kind: HomeMessageKind,
    val gameName: String? = null,
)

enum class HomeMessageKind {
    LaunchNotInstalled,
    LaunchDisabled,
    LaunchTargetMissing,
    LaunchUnsupportedPlatform,
    LaunchRestricted,
    LaunchFailed,
    GameHidden,
    ActionFailed,
    AppInfoUnavailable,
    UninstallUnavailable,
    DestinationUnavailable,
}

/**
 * Immutable Home state.
 *
 * The sections carry independent states: a performance read failure never hides the game rows, and
 * an activity-history failure never turns installed games into an error. The management sheet is
 * the same one Game Space uses; Home only supplies the actions that make sense here.
 *
 * [featured] is empty when the bundled catalog has nothing valid to show, and the banner is then
 * hidden completely (ADR 0010).
 */
data class HomeUiState(
    val featured: List<FeaturedItem> = emptyList(),
    val recent: HomeRecentState = HomeRecentState.Loading,
    val installed: HomeInstalledState = HomeInstalledState.Loading,
    val performance: HomePerformanceState = HomePerformanceState.Loading,
    val suggested: HomeSuggestedState = HomeSuggestedState.Loading,
    val message: HomeMessage? = null,
    val managementGame: Game? = null,
)
