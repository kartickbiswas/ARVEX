package com.arvex.gaming.feature.gamespace

import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.navigation.ArvexWidthClass

/** Which games the library shows, derived only from [GameAvailability]. */
enum class GameAvailabilityFilter {
    All,
    Available,
    Unavailable,
}

/**
 * Deterministic presentation ordering.
 *
 * The repository sorts a scan by display name; this order is applied on top and never changes
 * `LauncherGameMapper`, so the stored pipeline stays untouched.
 */
enum class GameSortOrder {
    NameAscending,
    NameDescending,
}

/**
 * The three library views in the reference layout.
 *
 * Favorites is backed by the existing persisted favorite set. Collections has no data source in
 * the application yet, so it is presented as an honest unavailable state rather than fabricating
 * collections.
 */
enum class GameSpaceTab {
    AllGames,
    Favorites,
    Collections,
}

/** The four library phases, mirroring `GameLibraryState` one-to-one. */
sealed interface GameSpacePhase {
    data object Loading : GameSpacePhase
    data object Content : GameSpacePhase
    data class DiscoveryFailed(val reason: GameDiscoveryFailure) : GameSpacePhase
    data object OverridesFailed : GameSpacePhase
}

/** The four states of the add-game picker. */
sealed interface GameCandidatesUiState {
    data object Closed : GameCandidatesUiState
    data object Loading : GameCandidatesUiState
    data class Available(val candidates: List<GameCandidate>) : GameCandidatesUiState
    data class Failed(val reason: GameDiscoveryFailure) : GameCandidatesUiState
}

/**
 * A short, honest confirmation shown after a user action.
 *
 * It carries a kind and an optional game name instead of a formatted string, so the ViewModel holds
 * no `Context` and the screen owns the wording and the translation.
 */
data class GameSpaceMessage(
    val kind: GameSpaceMessageKind,
    val gameName: String? = null,
)

enum class GameSpaceMessageKind {
    GameAdded,
    GameHidden,
    ActionFailed,
}

/** The actual library source currently available to Game Space. */
enum class GameSpaceSource {
    Phone,
}

/** Whether favorite storage has loaded; failures never appear as an empty set. */
sealed interface GameSpaceFavoritesUiState {
    data object Loading : GameSpaceFavoritesUiState
    data class Available(val packages: Set<PackageName>) : GameSpaceFavoritesUiState
    data object Failed : GameSpaceFavoritesUiState
}

/**
 * Immutable Game Space state.
 *
 * [games] is the visible result of the selected tab, search, filter and sort; [discoveredCount] is
 * the unfiltered library size, which is what lets the screen tell "you have no games" apart from
 * "nothing matches your search". Those two must never share a message.
 */
data class GameSpaceUiState(
    val phase: GameSpacePhase = GameSpacePhase.Loading,
    val games: List<Game> = emptyList(),
    val discoveredCount: Int = 0,
    val query: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.NameAscending,
    val filter: GameAvailabilityFilter = GameAvailabilityFilter.All,
    val selectedTab: GameSpaceTab = GameSpaceTab.AllGames,
    /** Favorites present in the current unfiltered scan; distinguishes "none" from "not installed". */
    val installedFavoriteCount: Int = 0,
    val message: GameSpaceMessage? = null,
    val favoriteState: GameSpaceFavoritesUiState = GameSpaceFavoritesUiState.Loading,
    val availableSources: List<GameSpaceSource> = listOf(GameSpaceSource.Phone),
    val selectedSource: GameSpaceSource = GameSpaceSource.Phone,
) {
    val isLoaded: Boolean get() = phase is GameSpacePhase.Content

    /** A real, successful scan that found nothing. Never used for a failure. */
    val isLibraryEmpty: Boolean get() = isLoaded && discoveredCount == 0

    /** The library has games, but the current search or filter hides all of them. */
    val hasNoMatches: Boolean get() = isLoaded && discoveredCount > 0 && games.isEmpty()

    val isSearchActive: Boolean get() = query.isNotBlank()
}

/** The user-controlled, presentation-only part of the state. */
data class GameSpaceControls(
    val query: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.NameAscending,
    val filter: GameAvailabilityFilter = GameAvailabilityFilter.All,
    val source: GameSpaceSource = GameSpaceSource.Phone,
    val tab: GameSpaceTab = GameSpaceTab.AllGames,
)

/**
 * Case-insensitive match on the display name or the package name.
 *
 * Package names are matched so a user who knows the identifier can still find the app, which is
 * useful when two games share a label. A blank query matches everything without allocating.
 */
internal fun List<Game>.matchingQuery(rawQuery: String): List<Game> {
    val query = rawQuery.trim()
    if (query.isEmpty()) return this
    return filter { game ->
        game.displayName.contains(query, ignoreCase = true) ||
            game.packageName.value.contains(query, ignoreCase = true)
    }
}

/** Keeps only the games whose availability matches [filter]. */
internal fun List<Game>.matchingFilter(filter: GameAvailabilityFilter): List<Game> =
    when (filter) {
        GameAvailabilityFilter.All -> this
        GameAvailabilityFilter.Available ->
            filter { it.availability == GameAvailability.AVAILABLE }

        GameAvailabilityFilter.Unavailable ->
            filter { it.availability != GameAvailability.AVAILABLE }
    }

/**
 * Name ordering, case-insensitive, with the package name as a stable tie-break so two games with
 * the same label never swap places between recompositions.
 */
internal val gameNameComparator: Comparator<Game> =
    compareBy(String.CASE_INSENSITIVE_ORDER) { game: Game -> game.displayName }
        .thenBy { it.packageName.value }

/** The comparator for [order]; descending is the exact reverse, tie-break included. */
internal fun GameSortOrder.comparator(): Comparator<Game> = when (this) {
    GameSortOrder.NameAscending -> gameNameComparator
    GameSortOrder.NameDescending -> gameNameComparator.reversed()
}

/** Applies search, then filter, then sort. Each step is independent, so combinations compose. */
internal fun List<Game>.applyControls(controls: GameSpaceControls): List<Game> =
    matchingQuery(controls.query)
        .matchingFilter(controls.filter)
        .sortedWith(controls.sortOrder.comparator())

/**
 * 3 / 4 / 6 columns, exactly the approved design-system guidance for installed games.
 *
 * It lives beside the state rather than the screen so the responsive rule can be unit-tested without
 * instantiating any Compose UI.
 */
internal fun gamespaceColumnCount(widthClass: ArvexWidthClass): Int = when (widthClass) {
    ArvexWidthClass.Compact -> 3
    ArvexWidthClass.Medium -> 4
    ArvexWidthClass.Expanded -> 6
}
