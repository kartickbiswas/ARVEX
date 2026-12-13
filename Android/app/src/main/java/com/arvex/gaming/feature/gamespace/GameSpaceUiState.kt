package com.arvex.gaming.feature.gamespace

import com.arvex.gaming.core.domain.AvailablePlatform
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.PackageName
import java.time.Instant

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
 * `LauncherGameMapper`, so the stored pipeline stays untouched. [RecentlyLaunched] uses the
 * persisted last-dispatch time of each game; a game that was never launched from ARVEX sorts after
 * every launched game and keeps the name order among its peers.
 */
enum class GameSortOrder {
    NameAscending,
    NameDescending,
    RecentlyLaunched,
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

    // Launch failures carry their reason so the screen can explain the real cause.
    LaunchNotInstalled,
    LaunchDisabled,
    LaunchTargetMissing,
    LaunchUnsupportedPlatform,
    LaunchRestricted,
    LaunchFailed,

    // Management actions that Android could not start.
    AppInfoUnavailable,
    UninstallUnavailable,
}

/** Whether favorite storage has loaded; failures never appear as an empty set. */
sealed interface GameSpaceFavoritesUiState {
    data object Loading : GameSpaceFavoritesUiState
    data class Available(val packages: Set<PackageName>) : GameSpaceFavoritesUiState
    data object Failed : GameSpaceFavoritesUiState
}

/**
 * One card in the platform selector.
 *
 * [gameCount] is real only: it is the size of the platform's current library, or `null` while that
 * library has not loaded, in which case the selector shows no number at all.
 */
data class GameSpacePlatformItem(
    val id: PlatformId,
    val gameCount: Int?,
)

/**
 * Immutable Game Space state.
 *
 * [games] is the visible result of the selected platform, search, favorites/availability filters
 * and sort; [discoveredCount] is the unfiltered size of the selected platform's library, which is
 * what lets the screen tell "you have no games" apart from "nothing matches your search". Those
 * two must never share a message.
 */
data class GameSpaceUiState(
    val phase: GameSpacePhase = GameSpacePhase.Loading,
    val games: List<Game> = emptyList(),
    /** Unfiltered size of the selected platform's library; for other platforms this is unknown. */
    val discoveredCount: Int = 0,
    val query: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.NameAscending,
    val filter: GameAvailabilityFilter = GameAvailabilityFilter.All,
    /** Favorites-only subsetting, independent of [filter]; reads as "None" in the filter sheet. */
    val favoritesOnly: Boolean = false,
    /** Favorites present in the current unfiltered scan; distinguishes "none" from "not installed". */
    val installedFavoriteCount: Int = 0,
    val message: GameSpaceMessage? = null,
    val favoriteState: GameSpaceFavoritesUiState = GameSpaceFavoritesUiState.Loading,
    /** Platforms the registry currently offers; unconfigured integrations are absent, never disabled. */
    val platforms: List<GameSpacePlatformItem> = listOf(
        GameSpacePlatformItem(PlatformId.Android, gameCount = null),
    ),
    val selectedPlatformId: PlatformId = PlatformId.Android,
) {
    val isLoaded: Boolean get() = phase is GameSpacePhase.Content

    /**
     * A real, successful scan that found nothing. Never used for a failure.
     *
     * A non-Android selection also reports zero discovered games, but there is no Android
     * scan behind it, so it is not an empty library; the screen shows the platform empty state.
     */
    val isLibraryEmpty: Boolean get() =
        isLoaded && discoveredCount == 0 && selectedPlatformId == PlatformId.Android

    /** The library has games, but the current search or filter hides all of them. */
    val hasNoMatches: Boolean get() = isLoaded && discoveredCount > 0 && games.isEmpty()

    /** A selected non-Android platform has no library to show yet. */
    val isPlatformEmpty: Boolean get() =
        isLoaded && selectedPlatformId != PlatformId.Android && games.isEmpty()

    val isSearchActive: Boolean get() = query.isNotBlank()

    /** True when a favorites filter is hiding games, so the empty copy can name it honestly. */
    val isFavoritesFilterActive: Boolean get() = favoritesOnly
}

/** The user-controlled, presentation-only part of the state. */
data class GameSpaceControls(
    val query: String = "",
    val sortOrder: GameSortOrder = GameSortOrder.NameAscending,
    val filter: GameAvailabilityFilter = GameAvailabilityFilter.All,
    val favoritesOnly: Boolean = false,
    /** Requested platform; resolved against the registry's visible platforms before use. */
    val platformId: PlatformId = PlatformId.Android,
)

/** Maps a typed launch outcome to the one message the screen should show; success stays silent. */
internal fun GameLaunchOutcome.toMessageKind(): GameSpaceMessageKind? = when (this) {
    GameLaunchOutcome.Dispatched -> null
    GameLaunchOutcome.NotInstalled -> GameSpaceMessageKind.LaunchNotInstalled
    GameLaunchOutcome.Disabled -> GameSpaceMessageKind.LaunchDisabled
    GameLaunchOutcome.LaunchTargetMissing -> GameSpaceMessageKind.LaunchTargetMissing
    GameLaunchOutcome.UnsupportedPlatform -> GameSpaceMessageKind.LaunchUnsupportedPlatform
    GameLaunchOutcome.SecurityRestricted -> GameSpaceMessageKind.LaunchRestricted
    GameLaunchOutcome.ActivityNotFound -> GameSpaceMessageKind.LaunchFailed
    GameLaunchOutcome.Failed -> GameSpaceMessageKind.LaunchFailed
}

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

/** Keeps only games the user has marked as favorites; a no-op in the sheet's "None" state. */
internal fun List<Game>.matchingFavoritesOnly(
    favoritesOnly: Boolean,
    favoritePackages: Set<PackageName>,
): List<Game> = if (favoritesOnly) {
    filter { game -> game.packageName in favoritePackages }
} else {
    this
}

/**
 * Name ordering, case-insensitive, with the package name as a stable tie-break so two games with
 * the same label never swap places between recompositions.
 */
internal val gameNameComparator: Comparator<Game> =
    compareBy(String.CASE_INSENSITIVE_ORDER) { game: Game -> game.displayName }
        .thenBy { it.packageName.value }

/**
 * Newest accepted launch first. Never-launched games follow, and every equal group falls back to
 * the case-insensitive name comparator so the order is deterministic.
 *
 * The map is keyed by [GameIdentity], not by display name, so a rename never changes history and a
 * future platform cannot collide with an Android package.
 */
internal fun recentLaunchComparator(
    lastLaunchAt: Map<GameIdentity, Instant>,
): Comparator<Game> = Comparator { first, second ->
    val firstAt = lastLaunchAt[GameIdentity.android(first.packageName)]
    val secondAt = lastLaunchAt[GameIdentity.android(second.packageName)]
    when {
        firstAt != null && secondAt != null ->
            if (firstAt != secondAt) secondAt.compareTo(firstAt)
            else gameNameComparator.compare(first, second)

        firstAt != null -> -1
        secondAt != null -> 1
        else -> gameNameComparator.compare(first, second)
    }
}

/** The comparator for [order]; descending is the exact reverse, tie-break included. */
internal fun GameSortOrder.comparator(
    lastLaunchAt: Map<GameIdentity, Instant> = emptyMap(),
): Comparator<Game> = when (this) {
    GameSortOrder.NameAscending -> gameNameComparator
    GameSortOrder.NameDescending -> gameNameComparator.reversed()
    GameSortOrder.RecentlyLaunched -> recentLaunchComparator(lastLaunchAt)
}

/** Applies search, then filters, then sort. Each step is independent, so combinations compose. */
internal fun List<Game>.applyControls(
    controls: GameSpaceControls,
    favoritePackages: Set<PackageName>,
    lastLaunchAt: Map<GameIdentity, Instant> = emptyMap(),
): List<Game> =
    matchingQuery(controls.query)
        .matchingFilter(controls.filter)
        .matchingFavoritesOnly(controls.favoritesOnly, favoritePackages)
        .sortedWith(controls.sortOrder.comparator(lastLaunchAt))

/** Maps the registry snapshot to selector items, keeping only real (or unknown) counts. */
internal fun List<AvailablePlatform>.toPlatformItems(): List<GameSpacePlatformItem> =
    map { available -> GameSpacePlatformItem(available.platform.id, available.gameCount) }

/**
 * Minimum card width for the adaptive grid.
 *
 * Verified on the physical A069 (408 dp wide, 16 dp screen padding, 12 dp gaps): a 100 dp minimum
 * yields three ~120 dp cards, which measure comfortably against the 112 dp alternative (three
 * ~116 dp cards; the visible difference is small, and 100 dp keeps three columns until the width
 * falls below 324 dp instead of dropping to two at 360 dp). Comfortable card proportions and
 * spacing win over forcing three columns: below 324 dp the grid shows two larger cards rather than
 * shrinking cards further. `GameSpaceUiStateTest` pins the column counts at representative widths.
 */
internal const val GAMESPACE_MIN_CARD_WIDTH_DP = 100

/** Window height below which the stacked controls would crowd the library (phone landscape). */
internal const val GAMESPACE_COMPACT_HEIGHT_DP = 480

/** Minimum window width that holds the platform selector and the search field side by side. */
internal const val GAMESPACE_SHARED_CONTROLS_MIN_WIDTH_DP = 600

/**
 * Whether the platform selector and the search field share one horizontal row.
 *
 * A short window needs its vertical space for cards, but only when it is also wide enough to hold
 * both controls. A short and narrow window (for example a split-screen half) stacks them instead.
 */
internal fun gamespaceSharesControlRow(widthDp: Int, heightDp: Int): Boolean =
    heightDp < GAMESPACE_COMPACT_HEIGHT_DP && widthDp >= GAMESPACE_SHARED_CONTROLS_MIN_WIDTH_DP

/** Columns the adaptive grid produces for [availableWidthDp] with the existing spacing tokens. */
internal fun gamespaceColumnCount(
    availableWidthDp: Int,
    horizontalPaddingDp: Int = 16,
    spacingDp: Int = 12,
): Int {
    val contentWidth = (availableWidthDp - 2 * horizontalPaddingDp).coerceAtLeast(0)
    if (contentWidth <= 0) return 1
    val columns = (contentWidth + spacingDp) / (GAMESPACE_MIN_CARD_WIDTH_DP + spacingDp)
    return columns.coerceAtLeast(1)
}
