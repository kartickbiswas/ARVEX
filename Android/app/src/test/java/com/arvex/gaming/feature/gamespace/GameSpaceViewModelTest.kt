package com.arvex.gaming.feature.gamespace

import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameCandidateResult
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The ViewModel is the only place that converts repository phases into screen state and forwards
 * actions, so it is verified against fakes with no Android framework and no real DataStore.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GameSpaceViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is loading`() = runTest(dispatcher) {
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites())
        assertEquals(GameSpacePhase.Loading, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.games.isEmpty())
    }

    @Test
    fun `content becomes a loaded state with the unfiltered count`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)

        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        assertEquals(GameSpacePhase.Content, state.value.phase)
        assertEquals(2, state.value.discoveredCount)
        assertEquals(listOf(amongUs, silver), state.value.games)
        assertTrue(state.value.isLoaded)
    }

    @Test
    fun `favorites join by package identity and never create library cards`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val favorites = FakeFavorites(setOf(amongUs.packageName, PackageName("com.removed.game")))
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites)
        val state = observe(viewModel)

        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        assertEquals(GameSpaceFavoritesUiState.Available(setOf(amongUs.packageName, PackageName("com.removed.game"))), state.value.favoriteState)
        assertEquals(listOf(amongUs, silver), state.value.games)
        assertEquals(2, state.value.discoveredCount)
        // Only the favorite that is actually installed counts toward the Favorites tab.
        assertEquals(1, state.value.installedFavoriteCount)
    }

    @Test
    fun `the favorites tab shows only favorite games and keeps the library count`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val favorites = FakeFavorites(setOf(amongUs.packageName))
            val viewModel =
                GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites)
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))
            advanceUntilIdle()

            viewModel.onTabSelect(GameSpaceTab.Favorites)
            advanceUntilIdle()

            assertEquals(GameSpaceTab.Favorites, state.value.selectedTab)
            assertEquals(listOf(amongUs), state.value.games)
            assertEquals(2, state.value.discoveredCount)

            viewModel.onTabSelect(GameSpaceTab.AllGames)
            advanceUntilIdle()

            assertEquals(listOf(amongUs, silver), state.value.games)
        }

    @Test
    fun `the favorites tab never invents a card for a favorite that is not installed`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val favorites = FakeFavorites(setOf(PackageName("com.removed.game")))
            val viewModel =
                GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites)
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))
            advanceUntilIdle()

            viewModel.onTabSelect(GameSpaceTab.Favorites)
            advanceUntilIdle()

            assertTrue(state.value.games.isEmpty())
            assertEquals(2, state.value.discoveredCount)
            assertEquals(0, state.value.installedFavoriteCount)
        }

    @Test
    fun `the collections tab is empty because no collection data exists`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel =
            GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        viewModel.onTabSelect(GameSpaceTab.Collections)
        advanceUntilIdle()

        assertEquals(GameSpaceTab.Collections, state.value.selectedTab)
        assertTrue(state.value.games.isEmpty())
        // The unfiltered library is still known, so the screen can say collections are missing
        // rather than claiming the phone has no games.
        assertEquals(2, state.value.discoveredCount)
    }

    @Test
    fun `favorite action toggles by game package`() = runTest(dispatcher) {
        val favorites = FakeFavorites()
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites)
        val state = observe(viewModel)
        viewModel.onToggleFavorite(amongUs)
        advanceUntilIdle()

        assertEquals(listOf(amongUs.packageName), favorites.toggled)
        assertEquals(
            GameSpaceFavoritesUiState.Available(setOf(amongUs.packageName)),
            state.value.favoriteState,
        )
    }

    @Test
    fun `favorite read failure is distinct from an empty favorite set`() = runTest(dispatcher) {
        val favorites = FakeFavorites(failReads = true)
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites)
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(GameSpaceFavoritesUiState.Failed, state.value.favoriteState)
    }

    @Test
    fun `favorite write failure reports existing inline action failure`() = runTest(dispatcher) {
        val favorites = FakeFavorites(failWrites = true)
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites)
        val state = observe(viewModel)
        viewModel.onToggleFavorite(amongUs)
        advanceUntilIdle()

        assertEquals(GameSpaceMessage(GameSpaceMessageKind.ActionFailed), state.value.message)
    }

    @Test
    fun `search narrows games without changing the discovered count`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        viewModel.onQueryChange("among")
        advanceUntilIdle()

        assertEquals(listOf(amongUs), state.value.games)
        assertEquals(2, state.value.discoveredCount)
        assertTrue(state.value.isSearchActive)

        viewModel.onClearQuery()
        advanceUntilIdle()

        assertEquals(2, state.value.games.size)
        assertTrue(state.value.query.isEmpty())
    }

    @Test
    fun `a search with no match is reported as no matches, not an empty library`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        viewModel.onQueryChange("nothing here")
        advanceUntilIdle()

        assertEquals(0, state.value.games.size)
        assertEquals(2, state.value.discoveredCount)
        assertTrue(state.value.hasNoMatches)
        assertEquals(false, state.value.isLibraryEmpty)
    }

    @Test
    fun `filter keeps only the matching availability`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        viewModel.onFilterChange(GameAvailabilityFilter.Unavailable)
        advanceUntilIdle()

        assertEquals(listOf(silver), state.value.games)
    }

    @Test
    fun `sort order is applied to the visible games`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        library.emit(content(amongUs, silver))
        advanceUntilIdle()

        viewModel.onSortOrderChange(GameSortOrder.NameDescending)
        advanceUntilIdle()

        assertEquals(listOf(silver, amongUs), state.value.games)
    }

    @Test
    fun `the only available source is the connected phone library`() = runTest(dispatcher) {
        val viewModel = GameSpaceViewModel(
            FakeLibrary(),
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
        )
        val state = observe(viewModel)

        assertEquals(listOf(GameSpaceSource.Phone), state.value.availableSources)
        assertEquals(GameSpaceSource.Phone, state.value.selectedSource)

        viewModel.onSourceSelect(GameSpaceSource.Phone)
        advanceUntilIdle()

        assertEquals(GameSpaceSource.Phone, state.value.selectedSource)
    }

    @Test
    fun `a discovery failure keeps its reason and is not a library`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)

        library.emit(GameLibraryState.DiscoveryFailed(GameDiscoveryFailure.SECURITY_RESTRICTED))
        advanceUntilIdle()

        assertEquals(
            GameSpacePhase.DiscoveryFailed(GameDiscoveryFailure.SECURITY_RESTRICTED),
            state.value.phase,
        )
        assertEquals(false, state.value.isLoaded)
        assertEquals(false, state.value.isLibraryEmpty)
    }

    @Test
    fun `an overrides failure is its own phase`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)

        library.emit(GameLibraryState.OverridesFailed)
        advanceUntilIdle()

        assertEquals(GameSpacePhase.OverridesFailed, state.value.phase)
    }

    @Test
    fun `refresh delegates to the repository exactly once per call`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites())

        viewModel.refresh()
        viewModel.refresh()

        assertEquals(2, library.refreshes)
    }

    @Test
    fun `hiding a game stores the decision and confirms it`() = runTest(dispatcher) {
        val overrides = FakeOverrides()
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)

        viewModel.hide(amongUs)
        advanceUntilIdle()

        assertEquals(listOf(amongUs.packageName), overrides.hidden)
        assertEquals(
            GameSpaceMessage(GameSpaceMessageKind.GameHidden, "Among Us"),
            state.value.message,
        )
    }

    @Test
    fun `a failed hide reports a failure instead of a confirmation`() = runTest(dispatcher) {
        val overrides = FakeOverrides().apply { failWrites = true }
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)

        viewModel.hide(amongUs)
        advanceUntilIdle()

        assertEquals(
            GameSpaceMessage(GameSpaceMessageKind.ActionFailed),
            state.value.message,
        )
    }

    @Test
    fun `dismissing a message clears it`() = runTest(dispatcher) {
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites())
        val state = observe(viewModel)
        viewModel.hide(amongUs)
        advanceUntilIdle()

        viewModel.dismissMessage()
        advanceUntilIdle()

        assertNull(state.value.message)
    }

    @Test
    fun `the picker excludes packages already in the library`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val candidates = FakeCandidates()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), candidates, FakeFavorites())
        observe(viewModel)
        library.emit(content(amongUs))
        advanceUntilIdle()

        viewModel.openAddGames()
        advanceUntilIdle()

        assertEquals(setOf(amongUs.packageName), candidates.lastExcluded)
        assertEquals(
            GameCandidatesUiState.Available(candidates.result.candidatesOrEmpty()),
            viewModel.candidates.value,
        )
    }

    @Test
    fun `a failed candidate scan is a failure, not an empty picker`() = runTest(dispatcher) {
        val candidates = FakeCandidates(
            result = GameCandidateResult.Failed(GameDiscoveryFailure.QUERY_FAILED),
        )
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), candidates, FakeFavorites())

        viewModel.openAddGames()
        advanceUntilIdle()

        assertEquals(
            GameCandidatesUiState.Failed(GameDiscoveryFailure.QUERY_FAILED),
            viewModel.candidates.value,
        )
    }

    @Test
    fun `adding a game stores the decision, confirms it and removes the candidate`() = runTest(dispatcher) {
        val overrides = FakeOverrides()
        val candidate = GameCandidate(
            packageName = PackageName("com.example.newgame"),
            displayName = "New Game",
            availability = GameAvailability.AVAILABLE,
        )
        val candidates = FakeCandidates(
            result = GameCandidateResult.Available(listOf(candidate)),
        )
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, candidates, FakeFavorites())
        val state = observe(viewModel)
        viewModel.openAddGames()
        advanceUntilIdle()

        viewModel.add(candidate)
        advanceUntilIdle()

        assertEquals(listOf(candidate.packageName), overrides.added)
        assertEquals(
            GameSpaceMessage(GameSpaceMessageKind.GameAdded, "New Game"),
            state.value.message,
        )
        assertEquals(
            GameCandidatesUiState.Available(emptyList()),
            viewModel.candidates.value,
        )
    }

    @Test
    fun `dismissing the picker closes it`() = runTest(dispatcher) {
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites())
        viewModel.openAddGames()
        advanceUntilIdle()

        viewModel.dismissAddGames()

        assertEquals(GameCandidatesUiState.Closed, viewModel.candidates.value)
    }

    /** Subscribes so the `WhileSubscribed` state actually starts, then returns it for assertions. */
    private fun TestScope.observe(viewModel: GameSpaceViewModel): StateFlow<GameSpaceUiState> {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        return viewModel.uiState
    }

    private fun content(vararg games: Game) = GameLibraryState.Content(
        games = games.toList(),
        excludedPackageCount = 0,
        invalidMetadataCount = 0,
    )

    private fun GameCandidateResult.candidatesOrEmpty(): List<GameCandidate> = when (this) {
        is GameCandidateResult.Available -> candidates
        is GameCandidateResult.Failed -> emptyList()
    }

    private class FakeLibrary(
        initial: GameLibraryState = GameLibraryState.Loading,
    ) : GameLibraryRepository {
        private val flow = MutableStateFlow(initial)
        override val library: Flow<GameLibraryState> = flow
        var refreshes = 0

        override fun refresh() {
            refreshes++
        }

        fun emit(state: GameLibraryState) {
            flow.value = state
        }
    }

    private class FakeOverrides : UserGameOverridesRepository {
        override val overrides = MutableStateFlow<Map<PackageName, UserGameOverrides>>(emptyMap())
        val added = mutableListOf<PackageName>()
        val hidden = mutableListOf<PackageName>()
        var failWrites = false

        override suspend fun add(packageName: PackageName) {
            failIfAsked()
            added += packageName
        }

        override suspend fun hide(packageName: PackageName) {
            failIfAsked()
            hidden += packageName
        }

        override suspend fun remove(packageName: PackageName) = failIfAsked()

        override suspend fun clear() = failIfAsked()

        private fun failIfAsked() {
            if (failWrites) throw IOException("override store unavailable")
        }
    }

    private class FakeFavorites(
        initial: Set<PackageName> = emptySet(),
        var failWrites: Boolean = false,
        var failReads: Boolean = false,
    ) : GameFavoritesRepository {
        private val mutableFavorites = MutableStateFlow(initial)
        override val favorites: Flow<Set<PackageName>> = if (failReads) {
            kotlinx.coroutines.flow.flow { throw IOException("favorites unavailable") }
        } else {
            mutableFavorites
        }
        val toggled = mutableListOf<PackageName>()

        override suspend fun add(packageName: PackageName) {
            mutableFavorites.value = mutableFavorites.value + packageName
        }

        override suspend fun remove(packageName: PackageName) {
            mutableFavorites.value = mutableFavorites.value - packageName
        }

        override suspend fun toggle(packageName: PackageName): Boolean {
            if (failWrites) throw IOException("favorite write unavailable")
            toggled += packageName
            val nowFavorite = packageName !in mutableFavorites.value
            mutableFavorites.value = if (nowFavorite) {
                mutableFavorites.value + packageName
            } else {
                mutableFavorites.value - packageName
            }
            return nowFavorite
        }
    }

    private class FakeCandidates(
        var result: GameCandidateResult = GameCandidateResult.Available(emptyList()),
    ) : GameCandidateSource {
        var lastExcluded: Set<PackageName>? = null

        override suspend fun candidates(excluding: Set<PackageName>): GameCandidateResult {
            lastExcluded = excluding
            return result
        }
    }

    private companion object {
        val amongUs = game("Among Us", "com.innersloth.spacemafia")
        val silver = game(
            name = "Silver Palace",
            packageName = "com.elementagames.silverpalace.google",
            availability = GameAvailability.DISABLED,
        )

        fun game(
            name: String,
            packageName: String,
            availability: GameAvailability = GameAvailability.AVAILABLE,
        ) = Game(
            packageName = PackageName(packageName),
            displayName = name,
            launchComponent = null,
            category = GameCategory.GAME,
            classificationSource = GameClassificationSource.ANDROID_CATEGORY,
            userOverride = UserOverrideState.NONE,
            availability = availability,
        )
    }
}
