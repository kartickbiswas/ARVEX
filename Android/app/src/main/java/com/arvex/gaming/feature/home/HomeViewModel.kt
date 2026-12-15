package com.arvex.gaming.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.FeaturedCatalog
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameActivitySummary
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchAttempt
import com.arvex.gaming.core.domain.GameLaunchCoordinator
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameLaunchTarget
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.SuggestedGameCatalog
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Home presentation logic.
 *
 * It owns no discovery, storage or history: the library, the persisted decisions, the launch
 * history, the device readings and the suggestion catalog all come from the application container.
 * The ViewModel turns those phases into one immutable [HomeUiState] and forwards the user's
 * actions.
 *
 * **Foreground-only work.** The state is published with `WhileSubscribed(STOP_TIMEOUT_MILLIS)`.
 * The performance flow is one input of that state, so its foreground sampling stops a few seconds
 * after Home stops being observed and no background polling is introduced.
 *
 * **Independent sections.** Each of the four sections has its own state. A failed device read never
 * hides the games, and a failed history read never turns installed games into an error.
 *
 * @param libraryRepository the same application-owned library Game Space reads.
 * @param overridesRepository persisted decisions; also the reliable identity of installed games
 *   that must not be suggested.
 * @param activityRepository persisted launch-dispatch history.
 * @param performanceRepository real Android device readings.
 * @param suggestedCatalog the bundled editorial catalog; no network and no account.
 * @param featuredCatalog the bundled featured banner content; empty means the banner is hidden.
 * @param launchCoordinator the application-wide launch gateway, shared with Game Space.
 * @param clock reads the wall clock once, so an expired featured item is filtered deterministically.
 */
class HomeViewModel(
    private val libraryRepository: GameLibraryRepository,
    private val overridesRepository: UserGameOverridesRepository,
    private val activityRepository: GameActivityRepository,
    performanceRepository: DevicePerformanceRepository,
    suggestedCatalog: SuggestedGameCatalog,
    featuredCatalog: FeaturedCatalog,
    private val launchCoordinator: GameLaunchCoordinator,
    clock: java.time.Clock = java.time.Clock.systemUTC(),
) : ViewModel() {

    /**
     * Visible editorial items, in catalog order.
     *
     * There is no ranking, no personalization and no sponsored slot. An item outside its validity
     * window is dropped, and an empty result hides the banner.
     */
    private val featured: List<FeaturedItem> =
        featuredCatalog.items.filter { item -> item.isVisibleAt(clock.millis()) }

    private val message = MutableStateFlow<HomeMessage?>(null)
    private val managementGame = MutableStateFlow<Game?>(null)

    private val installedState: Flow<HomeInstalledState> = libraryRepository.library.map { state ->
        when (state) {
            GameLibraryState.Loading -> HomeInstalledState.Loading
            is GameLibraryState.Content -> HomeInstalledState.Content(
                state.games
                    .filter { game -> game.availability == GameAvailability.AVAILABLE }
                    .sortedWith(homeGameComparator),
            )

            is GameLibraryState.DiscoveryFailed ->
                HomeInstalledState.Failed(HomeLibraryFailure.Discovery(state.reason))

            GameLibraryState.OverridesFailed ->
                HomeInstalledState.Failed(HomeLibraryFailure.Overrides)
        }
    }

    /**
     * Newest first, at most [HOME_RECENT_LIMIT] games, from the repository that joins history to
     * the visible library before applying the limit. A hidden or unavailable game therefore cannot
     * crowd out a launchable one, and its history is kept for when it returns.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val recentState: Flow<HomeRecentState> = libraryRepository.library
        .flatMapLatest { library ->
            when (library) {
                GameLibraryState.Loading -> flowOf(HomeRecentState.Loading)

                is GameLibraryState.Content -> activityRepository
                    .observeVisibleRecent(library.games, HOME_RECENT_LIMIT)
                    .map<List<GameActivitySummary>, HomeRecentState> { summaries ->
                        val byIdentity = library.games.associateBy {
                            GameIdentity.android(it.packageName)
                        }
                        HomeRecentState.Content(
                            summaries.mapNotNull { summary -> byIdentity[summary.identity] },
                        )
                    }
                    .catch { error ->
                        if (error is CancellationException) throw error
                        emit(HomeRecentState.HistoryUnavailable)
                    }

                is GameLibraryState.DiscoveryFailed,
                GameLibraryState.OverridesFailed,
                -> flowOf(HomeRecentState.LibraryUnavailable)
            }
        }

    private val performanceState: Flow<HomePerformanceState> = performanceRepository.snapshot
        .map<PerformanceSnapshot, HomePerformanceState> { snapshot ->
            HomePerformanceState.Content(snapshot)
        }
        // The first value keeps the section in an explicit loading state instead of blocking the
        // other three sections until the device read finishes.
        .onStart { emit(HomePerformanceState.Loading) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(HomePerformanceState.Failed)
        }

    /**
     * Every package the user already decided about.
     *
     * The library already excludes hidden games, so this set adds exactly the hidden identities a
     * suggestion must not offer again. A failure keeps `null`, never an empty set, because "nothing
     * is installed" is a different claim.
     */
    private val overriddenPackages: Flow<Set<PackageName>?> = overridesRepository.overrides
        .map<Map<PackageName, UserGameOverrides>, Set<PackageName>?> { overrides -> overrides.keys }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(null)
        }

    private val suggestedState: Flow<HomeSuggestedState> = combine(
        libraryRepository.library,
        overriddenPackages,
    ) { library, overrides ->
        when {
            library is GameLibraryState.Loading -> HomeSuggestedState.Loading

            // Without a completed scan and a readable decision set, an installed game cannot be
            // ruled out, so no suggestion is shown as safe.
            library is GameLibraryState.DiscoveryFailed ||
                library is GameLibraryState.OverridesFailed ||
                overrides == null -> HomeSuggestedState.LibraryUnavailable

            library is GameLibraryState.Content -> {
                if (suggestedCatalog.games.isEmpty()) {
                    HomeSuggestedState.EmptyCatalog
                } else {
                    val installedPackages = library.games
                        .mapTo(mutableSetOf()) { it.packageName }
                        .apply { addAll(overrides.orEmpty()) }
                    val available = suggestedCatalog.games.filter { suggestion ->
                        suggestion.packageName?.let { it !in installedPackages } ?: true
                    }
                    if (available.isEmpty()) {
                        HomeSuggestedState.AllInstalled
                    } else {
                        // The catalog order is editorial and deterministic; it is not re-sorted by
                        // user behaviour and it is not personalized.
                        HomeSuggestedState.Content(available)
                    }
                }
            }

            else -> HomeSuggestedState.Loading
        }
    }

    private val sections: Flow<HomeUiState> = combine(
        recentState,
        installedState,
        performanceState,
        suggestedState,
    ) { recent, installed, performance, suggested ->
        HomeUiState(
            featured = featured,
            recent = recent,
            installed = installed,
            performance = performance,
            suggested = suggested,
        )
    }

    /** The single source of truth for the screen. */
    val uiState: StateFlow<HomeUiState> = combine(
        sections,
        message,
        managementGame,
    ) { base, currentMessage, managedGame ->
        base.copy(message = currentMessage, managementGame = managedGame)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = HomeUiState(),
    )

    /**
     * Launches [game] through the shared coordinator.
     *
     * The coordinator drops duplicate requests across Home and Game Space, so a rapid screen switch
     * cannot dispatch the same game twice. A dispatched intent is not proof of gameplay, so success
     * and suppression stay silent; only a real failure produces a message.
     */
    fun launch(game: Game) {
        message.value = null
        viewModelScope.launch {
            val attempt = launchCoordinator.launch(
                platformId = PlatformId.Android,
                target = GameLaunchTarget.from(game.packageName, game.launchComponent),
            )
            val outcome = (attempt as? GameLaunchAttempt.Completed)?.outcome ?: return@launch
            outcome.toHomeMessageKind()?.let { kind ->
                message.value = HomeMessage(kind = kind, gameName = game.displayName)
            }
        }
    }

    /** Opens the management sheet for [game]. Long press is the only entry point. */
    fun onGameLongPress(game: Game) {
        managementGame.value = game
    }

    /** Closes the management sheet without changing anything. */
    fun dismissManagement() {
        managementGame.value = null
    }

    /** Hides a discovered game, keeping it installed. */
    fun hide(game: Game) {
        viewModelScope.launch {
            try {
                overridesRepository.hide(game.packageName)
                // The tile leaves Home, so its sheet must not stay open on stale data.
                managementGame.value = null
                message.value = HomeMessage(
                    kind = HomeMessageKind.GameHidden,
                    gameName = game.displayName,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                message.value = HomeMessage(HomeMessageKind.ActionFailed)
            }
        }
    }

    /** Android could not open the app-details page for the game. */
    fun onAppInfoUnavailable() {
        message.value = HomeMessage(HomeMessageKind.AppInfoUnavailable)
    }

    /** Android could not start the uninstall flow for the game. */
    fun onUninstallUnavailable() {
        message.value = HomeMessage(HomeMessageKind.UninstallUnavailable)
    }

    /** The suggestion's official destination could not be opened. */
    fun onDestinationUnavailable(suggestion: SuggestedGame) {
        message.value = HomeMessage(
            kind = HomeMessageKind.DestinationUnavailable,
            gameName = suggestion.title,
        )
    }

    /** The featured item's destination could not be opened. */
    fun onDestinationUnavailable(item: FeaturedItem) {
        message.value = HomeMessage(
            kind = HomeMessageKind.DestinationUnavailable,
            gameName = item.title,
        )
    }

    fun dismissMessage() {
        message.value = null
    }

    /**
     * Asks for a fresh scan.
     *
     * The repository conflates concurrent requests, so repeated retries during a scan cost one
     * extra scan and never overlap a `PackageManager` query.
     */
    fun refresh() {
        libraryRepository.refresh()
    }

    companion object {
        /** Keeps the last state across a short screen transition without a new read. */
        internal const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Home shows at most eight unique recent games. */
        internal const val HOME_RECENT_LIMIT: Int = 8

        /** Factory for the application container; the screen never builds dependencies itself. */
        fun factory(
            libraryRepository: GameLibraryRepository,
            overridesRepository: UserGameOverridesRepository,
            activityRepository: GameActivityRepository,
            performanceRepository: DevicePerformanceRepository,
            suggestedCatalog: SuggestedGameCatalog,
            featuredCatalog: FeaturedCatalog,
            launchCoordinator: GameLaunchCoordinator,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    libraryRepository = libraryRepository,
                    overridesRepository = overridesRepository,
                    activityRepository = activityRepository,
                    performanceRepository = performanceRepository,
                    suggestedCatalog = suggestedCatalog,
                    featuredCatalog = featuredCatalog,
                    launchCoordinator = launchCoordinator,
                )
            }
        }
    }
}

/**
 * Case-insensitive alphabetical order with the package id as the stable tie-break, so two games
 * with the same label never swap places between emissions.
 */
internal val homeGameComparator: Comparator<Game> =
    compareBy(String.CASE_INSENSITIVE_ORDER) { game: Game -> game.displayName }
        .thenBy { it.packageName.value }

/** Maps a typed launch outcome to the one message Home should show; success stays silent. */
internal fun GameLaunchOutcome.toHomeMessageKind(): HomeMessageKind? = when (this) {
    GameLaunchOutcome.Dispatched -> null
    GameLaunchOutcome.NotInstalled -> HomeMessageKind.LaunchNotInstalled
    GameLaunchOutcome.Disabled -> HomeMessageKind.LaunchDisabled
    GameLaunchOutcome.LaunchTargetMissing -> HomeMessageKind.LaunchTargetMissing
    GameLaunchOutcome.UnsupportedPlatform -> HomeMessageKind.LaunchUnsupportedPlatform
    GameLaunchOutcome.SecurityRestricted -> HomeMessageKind.LaunchRestricted
    GameLaunchOutcome.ActivityNotFound -> HomeMessageKind.LaunchFailed
    GameLaunchOutcome.Failed -> HomeMessageKind.LaunchFailed
}
