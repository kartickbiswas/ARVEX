package com.arvex.gaming.feature.gamespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameCandidateResult
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.UserGameOverridesRepository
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

/**
 * Game Space presentation logic.
 *
 * It owns no discovery and no storage: the library flow, the persisted overrides and the add-game
 * candidates all come from the existing application container. The ViewModel only converts those
 * four library phases into one immutable [GameSpaceUiState], holds the search/sort/filter controls,
 * and forwards the user's actions.
 *
 * The state is derived with `combine` and published with `WhileSubscribed(5_000)`, so the upstream
 * library scan is only collected while a screen observes it, and a short screen transition keeps the
 * last result instead of rescanning.
 *
 * @param libraryRepository the existing application-owned library.
 * @param overridesRepository the existing persisted add/hide store.
 * @param candidateSource lists installed apps that can still be added.
 * @param favoritesRepository persists favorites independently of library membership.
 */
class GameSpaceViewModel(
    private val libraryRepository: GameLibraryRepository,
    private val overridesRepository: UserGameOverridesRepository,
    private val candidateSource: GameCandidateSource,
    private val favoritesRepository: GameFavoritesRepository,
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

    /** The single source of truth for the screen. */
    val uiState: StateFlow<GameSpaceUiState> =
        combine(libraryStates, controls, message, favoriteState) { library, controls, message, favorites ->
            val base = library.toUiState(controls, message)
            val favoritePackages = (favorites as? GameSpaceFavoritesUiState.Available)
                ?.packages
                .orEmpty()
            // Counted from the unfiltered scan so the Favorites tab can tell "you have no
            // favorites" apart from "your favorites are not installed right now".
            val installedFavorites = (library as? GameLibraryState.Content)
                ?.games
                ?.count { game -> game.packageName in favoritePackages }
                ?: 0
            base.copy(
                favoriteState = favorites,
                selectedTab = controls.tab,
                installedFavoriteCount = installedFavorites,
                games = when (controls.tab) {
                    GameSpaceTab.AllGames -> base.games
                    GameSpaceTab.Favorites ->
                        base.games.filter { game -> game.packageName in favoritePackages }

                    GameSpaceTab.Collections -> emptyList()
                },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = GameSpaceUiState(),
        )

    private val _candidates = MutableStateFlow<GameCandidatesUiState>(GameCandidatesUiState.Closed)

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

    /** Selects one of the three reference library views. */
    fun onTabSelect(tab: GameSpaceTab) {
        controls.update { it.copy(tab = tab) }
    }

    /** Selects the only library source the current discovery pipeline actually provides. */
    fun onSourceSelect(source: GameSpaceSource) {
        controls.update { it.copy(source = source) }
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
    ): GameSpaceUiState {
        val base = GameSpaceUiState(
            query = controls.query,
            sortOrder = controls.sortOrder,
            filter = controls.filter,
            selectedSource = controls.source,
            message = message,
        )
        return when (this) {
            GameLibraryState.Loading -> base

            is GameLibraryState.Content -> base.copy(
                phase = GameSpacePhase.Content,
                discoveredCount = games.size,
                games = games.applyControls(controls),
            )

            is GameLibraryState.DiscoveryFailed ->
                base.copy(phase = GameSpacePhase.DiscoveryFailed(reason))

            GameLibraryState.OverridesFailed ->
                base.copy(phase = GameSpacePhase.OverridesFailed)
        }
    }

    companion object {
        /** Keeps the last state across a short screen transition without a new scan. */
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        /** Factory for the application container; the screen never builds dependencies itself. */
        fun factory(
            libraryRepository: GameLibraryRepository,
            overridesRepository: UserGameOverridesRepository,
            candidateSource: GameCandidateSource,
            favoritesRepository: GameFavoritesRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GameSpaceViewModel(
                    libraryRepository = libraryRepository,
                    overridesRepository = overridesRepository,
                    candidateSource = candidateSource,
                    favoritesRepository = favoritesRepository,
                )
            }
        }
    }
}
