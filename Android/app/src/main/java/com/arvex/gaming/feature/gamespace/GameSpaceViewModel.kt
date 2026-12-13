package com.arvex.gaming.feature.gamespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.arvex.gaming.core.domain.AvailablePlatform
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameCandidateResult
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameLaunchTarget
import com.arvex.gaming.core.domain.GameLauncher
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.GamePlatformRegistry
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.domain.resolveSelectedPlatform
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * Game Space presentation logic.
 *
 * It owns no discovery and no storage: the library flow, the persisted overrides, the add-game
 * candidates, the favorites and the platform registry all come from the existing application
 * container. The ViewModel only converts those phases into one immutable [GameSpaceUiState],
 * holds the search/sort/filter/platform controls, and forwards the user's actions.
 *
 * The state is derived with `combine` and published with `WhileSubscribed(5_000)`, so the upstream
 * library scan is only collected while a screen observes it, and a short screen transition keeps the
 * last result instead of rescanning.
 *
 * Only the Android platform has a library in this build. Selecting any other registered platform
 * shows that platform's honest empty state; the selection itself still follows the registry, and
 * removing a selected integration falls back to Android.
 *
 * @param libraryRepository the existing application-owned library.
 * @param overridesRepository the existing persisted add/hide store.
 * @param candidateSource lists installed apps that can still be added.
 * @param favoritesRepository persists favorites independently of library membership.
 * @param platformRegistry the observable set of configured platforms.
 * @param launcher platform-aware launcher; the ViewModel never touches Android APIs.
 * @param activityRepository persisted launch-dispatch history, used by the recently launched sort.
 * @param clock monotonic milliseconds, injectable so launch de-duplication is testable.
 */
class GameSpaceViewModel(
    private val libraryRepository: GameLibraryRepository,
    private val overridesRepository: UserGameOverridesRepository,
    private val candidateSource: GameCandidateSource,
    private val favoritesRepository: GameFavoritesRepository,
    private val platformRegistry: GamePlatformRegistry,
    private val launcher: GameLauncher,
    private val activityRepository: GameActivityRepository,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
) : ViewModel() {

    private val controls = MutableStateFlow(GameSpaceControls())
    private val message = MutableStateFlow<GameSpaceMessage?>(null)
    private val favoriteState: Flow<GameSpaceFavoritesUiState> = favoritesRepository.favorites
        .map<Set<PackageName>, GameSpaceFavoritesUiState> { GameSpaceFavoritesUiState.Available(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(GameSpaceFavoritesUiState.Failed)
        }

    /**
     * Packages of the last successful library scan.
     *
     * The add-game picker must not offer something the library already contains, so this snapshot
     * of the unfiltered library is kept here rather than read from the filtered screen state.
     */
    private var libraryPackages: Set<PackageName> = emptySet()

    private val libraryStates: Flow<GameLibraryState> = libraryRepository.library.onEach { state ->
        if (state is GameLibraryState.Content) {
            libraryPackages = state.games.mapTo(mutableSetOf()) { it.packageName }
        }
    }

    /**
     * Last dispatch time per game identity.
     *
     * A history read failure never breaks the library: the sort falls back to name order and the
     * change is reported in the log by the repository layer, not hidden as a fake empty history.
     */
    private val lastLaunchAt: Flow<Map<GameIdentity, Instant>> = activityRepository
        .observeRecent()
        .map { summaries -> summaries.associate { it.identity to it.lastLaunchAt } }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(emptyMap())
        }

    private val platformsAndLaunches: Flow<Pair<List<AvailablePlatform>, Map<GameIdentity, Instant>>> =
        combine(platformRegistry.availablePlatforms, lastLaunchAt) { platforms, launches ->
            platforms to launches
        }

    /** The single source of truth for the screen. */
    val uiState: StateFlow<GameSpaceUiState> =
        combine(libraryStates, controls, message, favoriteState, platformsAndLaunches) {
                library, controls, message, favorites, platformsAndLaunches ->
            val (availablePlatforms, lastLaunchAt) = platformsAndLaunches
            val platforms = availablePlatforms.toPlatformItems()
            val selectedPlatformId = resolveSelectedPlatform(controls.platformId, availablePlatforms)
            val isAndroidSelected = selectedPlatformId == PlatformId.Android
            val base = library.toUiState(
                controls = controls,
                message = message,
                selectedPlatformId = selectedPlatformId,
                platforms = platforms,
                lastLaunchAt = lastLaunchAt,
            )
            val favoritePackages = (favorites as? GameSpaceFavoritesUiState.Available)
                ?.packages
                .orEmpty()
            // Counted from the unfiltered scan so the empty states can tell "you have no
            // favorites" apart from "your favorites are not installed right now". Only the
            // Android platform has a library, so a non-Android selection reports zero.
            val installedFavorites = if (isAndroidSelected) {
                (library as? GameLibraryState.Content)
                    ?.games
                    ?.count { game -> game.packageName in favoritePackages }
                    ?: 0
            } else {
                0
            }
            base.copy(
                favoriteState = favorites,
                installedFavoriteCount = installedFavorites,
                games = if (isAndroidSelected) {
                    base.games.applyFavoritesFilter(controls, favoritePackages)
                } else {
                    emptyList()
                },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = GameSpaceUiState(),
        )

    private val _candidates = MutableStateFlow<GameCandidatesUiState>(GameCandidatesUiState.Closed)

    private val _managementGame = MutableStateFlow<Game?>(null)

    /** The game whose management sheet is open, or `null` when it is closed. */
    val managementGame: StateFlow<Game?> = _managementGame.asStateFlow()

    /** The current request, so a second tap cannot start a second activity. */
    private var launchJob: Job? = null

    /** Last time Android accepted a launch; the short window absorbs double taps. */
    private var lastDispatchedAtMillis: Long? = null

    /** State of the add-game picker; [GameCandidatesUiState.Closed] while no dialog is open. */
    val candidates: StateFlow<GameCandidatesUiState> = _candidates.asStateFlow()

    private var candidatesJob: Job? = null

    fun onQueryChange(query: String) {
        controls.update { it.copy(query = query) }
    }

    fun onClearQuery() {
        controls.update { it.copy(query = "") }
    }

    fun onSortOrderChange(sortOrder: GameSortOrder) {
        controls.update { it.copy(sortOrder = sortOrder) }
    }

    fun onFilterChange(filter: GameAvailabilityFilter) {
        controls.update { it.copy(filter = filter) }
    }

    /** Restricts the library to favorites, or clears that restriction with `false`. */
    fun onFavoritesOnlyChange(favoritesOnly: Boolean) {
        controls.update { it.copy(favoritesOnly = favoritesOnly) }
    }

    /**
     * Selects one of the currently offered platforms.
     *
     * The request is resolved against the registry on every emission, so selecting a platform
     * that is later removed falls back to Android instead of stranding the screen.
     */
    fun onPlatformSelect(platformId: PlatformId) {
        controls.update { it.copy(platformId = platformId) }
    }

    /** Opens the management sheet for [game]. Long press is the only entry point. */
    fun onGameLongPress(game: Game) {
        _managementGame.value = game
    }

    /** Closes the management sheet without changing anything. */
    fun dismissManagement() {
        _managementGame.value = null
    }

    /**
     * Launches [game] on the selected platform.
     *
     * Repeated requests are dropped while one is running and for a short window after Android
     * accepted a launch, so a double tap cannot open two activities. The model is only a hint: the
     * launcher resolves the package again and reports what really happened.
     */
    fun launch(game: Game) {
        if (launchJob?.isActive == true) return
        val now = clock()
        val last = lastDispatchedAtMillis
        if (last != null && now - last < LAUNCH_DUPLICATE_WINDOW_MILLIS) return

        val platformId = controls.value.platformId
        message.value = null
        launchJob = viewModelScope.launch {
            val outcome = try {
                launcher.launch(
                    platformId = platformId,
                    target = GameLaunchTarget.from(game.packageName, game.launchComponent),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                GameLaunchOutcome.Failed
            }

            if (outcome == GameLaunchOutcome.Dispatched) {
                lastDispatchedAtMillis = clock()
            } else {
                // A dispatched intent is not proof of gameplay, so success stays silent.
                outcome.toMessageKind()?.let { kind ->
                    message.value = GameSpaceMessage(kind = kind, gameName = game.displayName)
                }
            }
        }
    }

    /** Android could not open the app-details page for the game. */
    fun onAppInfoUnavailable() {
        message.value = GameSpaceMessage(GameSpaceMessageKind.AppInfoUnavailable)
    }

    /** Android could not start the uninstall flow for the game. */
    fun onUninstallUnavailable() {
        message.value = GameSpaceMessage(GameSpaceMessageKind.UninstallUnavailable)
    }

    /** Toggles one game's favorite by its stable package identity. */
    fun onToggleFavorite(game: Game) {
        viewModelScope.launch {
            try {
                favoritesRepository.toggle(game.packageName)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                message.value = GameSpaceMessage(GameSpaceMessageKind.ActionFailed)
            }
        }
    }

    fun dismissMessage() {
        message.value = null
    }

    /**
     * Asks the repository for a fresh scan.
     *
     * `refresh()` is not suspend and the repository conflates concurrent requests, so repeated taps
     * during a scan cost one extra scan and never overlap a `PackageManager` query.
     */
    fun refresh() {
        libraryRepository.refresh()
    }

    /** Hides a discovered game, keeping it installed. */
    fun hide(game: Game) {
        viewModelScope.launch {
            try {
                overridesRepository.hide(game.packageName)
                // The card leaves the grid, so its sheet must not stay open on stale data.
                _managementGame.value = null
                message.value = GameSpaceMessage(
                    kind = GameSpaceMessageKind.GameHidden,
                    gameName = game.displayName,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                message.value = GameSpaceMessage(GameSpaceMessageKind.ActionFailed)
            }
        }
    }

    /** Opens the picker and loads the candidates that are not already in the library. */
    fun openAddGames() {
        candidatesJob?.cancel()
        _candidates.value = GameCandidatesUiState.Loading
        val excluding = libraryPackages
        candidatesJob = viewModelScope.launch {
            val result = try {
                candidateSource.candidates(excluding)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                // A scan that throws is a failed scan, never an empty picker.
                GameCandidateResult.Failed(GameDiscoveryFailure.QUERY_FAILED)
            }

            _candidates.value = when (result) {
                is GameCandidateResult.Available ->
                    GameCandidatesUiState.Available(result.candidates)

                is GameCandidateResult.Failed -> GameCandidatesUiState.Failed(result.reason)
            }
        }
    }

    fun dismissAddGames() {
        candidatesJob?.cancel()
        candidatesJob = null
        _candidates.value = GameCandidatesUiState.Closed
    }

    /** Adds a validated candidate. The library flow updates by itself through the override store. */
    fun add(candidate: GameCandidate) {
        viewModelScope.launch {
            try {
                overridesRepository.add(candidate.packageName)
                _candidates.update { if (it is GameCandidatesUiState.Available) {
                    GameCandidatesUiState.Available(
                        it.candidates.filterNot { entry -> entry.packageName == candidate.packageName },
                    )
                } else {
                    it
                } }
                message.value = GameSpaceMessage(
                    kind = GameSpaceMessageKind.GameAdded,
                    gameName = candidate.displayName,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                message.value = GameSpaceMessage(GameSpaceMessageKind.ActionFailed)
            }
        }
    }

    private fun GameLibraryState.toUiState(
        controls: GameSpaceControls,
        message: GameSpaceMessage?,
        selectedPlatformId: PlatformId,
        platforms: List<GameSpacePlatformItem>,
        lastLaunchAt: Map<GameIdentity, Instant>,
    ): GameSpaceUiState {
        val base = GameSpaceUiState(
            query = controls.query,
            sortOrder = controls.sortOrder,
            filter = controls.filter,
            favoritesOnly = controls.favoritesOnly,
            selectedPlatformId = selectedPlatformId,
            platforms = platforms,
            message = message,
        )
        return when (this) {
            GameLibraryState.Loading -> base

            is GameLibraryState.Content -> base.copy(
                phase = GameSpacePhase.Content,
                // For a non-Android platform there is no scan yet, so its library is unknown
                // rather than a claimed empty library.
                discoveredCount = if (selectedPlatformId == PlatformId.Android) games.size else 0,
                games = if (selectedPlatformId == PlatformId.Android) {
                    // The favorites restriction is applied afterwards with the real persisted set;
                    // passing it here with an empty set would empty the library.
                    games.applyControls(
                        controls.copy(favoritesOnly = false),
                        favoritePackages = emptySet(),
                        lastLaunchAt = lastLaunchAt,
                    )
                } else {
                    emptyList()
                },
            )

            is GameLibraryState.DiscoveryFailed ->
                base.copy(phase = GameSpacePhase.DiscoveryFailed(reason))

            GameLibraryState.OverridesFailed ->
                base.copy(phase = GameSpacePhase.OverridesFailed)
        }
    }

    /**
     * Applies the favorites restriction after the availability/search/sort pass.
     *
     * The base pass runs with an empty favorite set, so this step is where the request meets the
     * persisted set; sorting is preserved because filtering a sorted list stays sorted.
     */
    private fun List<Game>.applyFavoritesFilter(
        controls: GameSpaceControls,
        favoritePackages: Set<PackageName>,
    ): List<Game> = matchingFavoritesOnly(controls.favoritesOnly, favoritePackages)

    companion object {
        /** Keeps the last state across a short screen transition without a new scan. */
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Window after a dispatched launch in which another launch request is ignored. */
        private const val LAUNCH_DUPLICATE_WINDOW_MILLIS = 1_000L

        /** Factory for the application container; the screen never builds dependencies itself. */
        fun factory(
            libraryRepository: GameLibraryRepository,
            overridesRepository: UserGameOverridesRepository,
            candidateSource: GameCandidateSource,
            favoritesRepository: GameFavoritesRepository,
            platformRegistry: GamePlatformRegistry,
            launcher: GameLauncher,
            activityRepository: GameActivityRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GameSpaceViewModel(
                    libraryRepository = libraryRepository,
                    overridesRepository = overridesRepository,
                    candidateSource = candidateSource,
                    favoritesRepository = favoritesRepository,
                    platformRegistry = platformRegistry,
                    launcher = launcher,
                    activityRepository = activityRepository,
                )
            }
        }
    }
}
