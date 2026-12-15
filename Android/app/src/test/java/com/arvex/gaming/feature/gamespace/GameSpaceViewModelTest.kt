package com.arvex.gaming.feature.gamespace

import com.arvex.gaming.core.domain.AvailablePlatform
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameActivitySummary
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameCandidateResult
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchEvent
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLaunchCoordinator
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameLaunchTarget
import com.arvex.gaming.core.domain.GameLauncher
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.GamePlatform
import com.arvex.gaming.core.domain.GamePlatformRegistry
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.resolveRecentGames
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        assertEquals(GameSpacePhase.Loading, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.games.isEmpty())
    }

    @Test
    fun `content becomes a loaded state with the unfiltered count`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
    fun `the favorites filter shows only favorite games and keeps the library count`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val favorites = FakeFavorites(setOf(amongUs.packageName))
            val viewModel =
                GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))
            advanceUntilIdle()

            viewModel.onFavoritesOnlyChange(true)
            advanceUntilIdle()

            assertTrue(state.value.favoritesOnly)
            assertEquals(listOf(amongUs), state.value.games)
            assertEquals(2, state.value.discoveredCount)

            viewModel.onFavoritesOnlyChange(false)
            advanceUntilIdle()

            assertEquals(listOf(amongUs, silver), state.value.games)
        }

    @Test
    fun `the favorites filter never invents a card for a favorite that is not installed`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val favorites = FakeFavorites(setOf(PackageName("com.removed.game")))
            val viewModel =
                GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))
            advanceUntilIdle()

            viewModel.onFavoritesOnlyChange(true)
            advanceUntilIdle()

            assertTrue(state.value.games.isEmpty())
            assertEquals(2, state.value.discoveredCount)
            assertEquals(0, state.value.installedFavoriteCount)
        }

    @Test
    fun `selecting another configured platform shows an honest empty library`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val platforms = FakePlatforms(
                listOf(
                    AvailablePlatform(FakePlatform(PlatformId.Android), null),
                    AvailablePlatform(FakePlatform(PlatformId.Steam), 5),
                ),
            )
            val viewModel =
                GameSpaceViewModel(
                    library,
                    FakeOverrides(),
                    FakeCandidates(),
                    FakeFavorites(),
                    platforms,
                    GameLaunchCoordinator(FakeLauncher()),
                    FakeActivity(),
                )
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))
            advanceUntilIdle()

            viewModel.onPlatformSelect(PlatformId.Steam)
            advanceUntilIdle()

            assertEquals(PlatformId.Steam, state.value.selectedPlatformId)
            assertTrue(state.value.games.isEmpty())
            // Android games are not Steam games; the screen shows the platform empty state.
            assertEquals(0, state.value.discoveredCount)
            assertEquals(false, state.value.isLibraryEmpty)
            assertTrue(state.value.isPlatformEmpty)
        }

    @Test
    fun `removing the selected platform falls back to Android`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val platforms = FakePlatforms(
            listOf(
                AvailablePlatform(FakePlatform(PlatformId.Android), null),
                AvailablePlatform(FakePlatform(PlatformId.Steam), 5),
            ),
        )
        val viewModel =
            GameSpaceViewModel(
                library,
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                platforms,
                GameLaunchCoordinator(FakeLauncher()),
                FakeActivity(),
            )
        val state = observe(viewModel)
        library.emit(content(silver, amongUs))
        advanceUntilIdle()
        viewModel.onPlatformSelect(PlatformId.Steam)
        advanceUntilIdle()

        platforms.emit(listOf(AvailablePlatform(FakePlatform(PlatformId.Android), null)))
        advanceUntilIdle()

        assertEquals(PlatformId.Android, state.value.selectedPlatformId)
        assertEquals(listOf(amongUs, silver), state.value.games)
        assertEquals(2, state.value.discoveredCount)
    }

    @Test
    fun `favorite action toggles by game package`() = runTest(dispatcher) {
        val favorites = FakeFavorites()
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(GameSpaceFavoritesUiState.Failed, state.value.favoriteState)
    }

    @Test
    fun `favorite write failure reports existing inline action failure`() = runTest(dispatcher) {
        val favorites = FakeFavorites(failWrites = true)
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), favorites, FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        val state = observe(viewModel)
        viewModel.onToggleFavorite(amongUs)
        advanceUntilIdle()

        assertEquals(GameSpaceMessage(GameSpaceMessageKind.ActionFailed), state.value.message)
    }

    @Test
    fun `search narrows games without changing the discovered count`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        val state = observe(viewModel)
        library.emit(content(amongUs, silver))
        advanceUntilIdle()

        viewModel.onSortOrderChange(GameSortOrder.NameDescending)
        advanceUntilIdle()

        assertEquals(listOf(silver, amongUs), state.value.games)
    }

    @Test
    fun `only Android is offered before any integration is configured`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val platforms = FakePlatforms()
        val viewModel = GameSpaceViewModel(
            library,
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            platforms,
            GameLaunchCoordinator(FakeLauncher()),
            FakeActivity(),
        )
        val state = observe(viewModel)

        assertEquals(PlatformId.Android, state.value.selectedPlatformId)
        assertEquals(
            listOf(PlatformId.Android),
            state.value.platforms.map { it.id },
        )
        // No scan has completed yet, so the Android count is unknown, not zero.
        assertEquals(null, state.value.platforms.single().gameCount)

        library.emit(content(silver, amongUs))
        advanceUntilIdle()

        // The fake registry snapshot keeps null until it emits a scan-based count.
        platforms.emit(
            listOf(AvailablePlatform(FakePlatform(PlatformId.Android), gameCount = 2)),
        )
        advanceUntilIdle()

        assertEquals(2, state.value.platforms.single().gameCount)
                assertEquals(listOf(amongUs, silver), state.value.games)
    }

    @Test
    fun `a discovery failure keeps its reason and is not a library`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        val state = observe(viewModel)

        library.emit(GameLibraryState.OverridesFailed)
        advanceUntilIdle()

        assertEquals(GameSpacePhase.OverridesFailed, state.value.phase)
    }

    @Test
    fun `refresh delegates to the repository exactly once per call`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())

        viewModel.refresh()
        viewModel.refresh()

        assertEquals(2, library.refreshes)
    }

    @Test
    fun `hiding a game stores the decision and confirms it`() = runTest(dispatcher) {
        val overrides = FakeOverrides()
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(library, FakeOverrides(), candidates, FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), candidates, FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())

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
        val viewModel = GameSpaceViewModel(FakeLibrary(), overrides, candidates, FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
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
        val viewModel = GameSpaceViewModel(FakeLibrary(), FakeOverrides(), FakeCandidates(), FakeFavorites(), FakePlatforms(), GameLaunchCoordinator(FakeLauncher()), FakeActivity())
        viewModel.openAddGames()
        advanceUntilIdle()

        viewModel.dismissAddGames()

        assertEquals(GameCandidatesUiState.Closed, viewModel.candidates.value)
    }

    @Test
    fun `launch sends the stable package and platform, and stays silent when Android accepts`() =
        runTest(dispatcher) {
            val launcher = FakeLauncher()
            val viewModel = GameSpaceViewModel(
                FakeLibrary(),
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                FakePlatforms(),
                GameLaunchCoordinator(launcher),
                FakeActivity(),
            )
            val state = observe(viewModel)

            viewModel.launch(amongUs)
            advanceUntilIdle()

            assertEquals(
                listOf(PlatformId.Android to GameLaunchTarget(amongUs.packageName, null)),
                launcher.requests,
            )
            // A dispatched intent is not proof of gameplay, so no success message is shown.
            assertNull(state.value.message)
        }

    @Test
    fun `a repeated launch request is dropped and the window expires`() = runTest(dispatcher) {
        var now = 1_000L
        val launcher = FakeLauncher()
        val viewModel = GameSpaceViewModel(
            FakeLibrary(),
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            FakePlatforms(),
            GameLaunchCoordinator(launcher, clock = { now }),
            FakeActivity(),
        )
        viewModel.launch(amongUs)
        viewModel.launch(amongUs)
        advanceUntilIdle()
        assertEquals(1, launcher.requests.size)

        now += 500L
        viewModel.launch(amongUs)
        advanceUntilIdle()
        assertEquals(1, launcher.requests.size)

        now += 1_000L
        viewModel.launch(amongUs)
        advanceUntilIdle()
        assertEquals(2, launcher.requests.size)
    }

    @Test
    fun `each launch failure reason becomes its own message`() = runTest(dispatcher) {
        val cases = mapOf(
            GameLaunchOutcome.NotInstalled to GameSpaceMessageKind.LaunchNotInstalled,
            GameLaunchOutcome.Disabled to GameSpaceMessageKind.LaunchDisabled,
            GameLaunchOutcome.LaunchTargetMissing to GameSpaceMessageKind.LaunchTargetMissing,
            GameLaunchOutcome.UnsupportedPlatform to GameSpaceMessageKind.LaunchUnsupportedPlatform,
            GameLaunchOutcome.SecurityRestricted to GameSpaceMessageKind.LaunchRestricted,
            GameLaunchOutcome.ActivityNotFound to GameSpaceMessageKind.LaunchFailed,
        )

        cases.forEach { (outcome, kind) ->
            val launcher = FakeLauncher(outcome)
            val viewModel = GameSpaceViewModel(
                FakeLibrary(),
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                FakePlatforms(),
                GameLaunchCoordinator(launcher),
                FakeActivity(),
            )
            val state = observe(viewModel)

            viewModel.launch(amongUs)
            advanceUntilIdle()

            assertEquals(GameSpaceMessage(kind, "Among Us"), state.value.message)
        }
    }

    @Test
    fun `a thrown launcher error becomes a recoverable failure, not a crash`() =
        runTest(dispatcher) {
            val launcher = object : GameLauncher {
                override suspend fun launch(
                    platformId: PlatformId,
                    target: GameLaunchTarget,
                ): GameLaunchOutcome = throw IllegalStateException("launcher broke")
            }
            val viewModel = GameSpaceViewModel(
                FakeLibrary(),
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                FakePlatforms(),
                GameLaunchCoordinator(launcher),
                FakeActivity(),
            )
            val state = observe(viewModel)

            viewModel.launch(amongUs)
            advanceUntilIdle()

            assertEquals(
                GameSpaceMessage(GameSpaceMessageKind.LaunchFailed, "Among Us"),
                state.value.message,
            )
        }

    @Test
    fun `favorite actions never launch the game`() = runTest(dispatcher) {
        val launcher = FakeLauncher()
        val viewModel = GameSpaceViewModel(
            FakeLibrary(),
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            FakePlatforms(),
            GameLaunchCoordinator(launcher),
            FakeActivity(),
        )

        viewModel.onToggleFavorite(amongUs)
        advanceUntilIdle()

        assertTrue(launcher.requests.isEmpty())
        assertNull(viewModel.managementGame.value)
    }

    @Test
    fun `long press selects a game and dismissal clears it`() = runTest(dispatcher) {
        val viewModel = GameSpaceViewModel(
            FakeLibrary(),
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            FakePlatforms(),
            GameLaunchCoordinator(FakeLauncher()),
            FakeActivity(),
        )

        viewModel.onGameLongPress(amongUs)
        assertEquals(amongUs, viewModel.managementGame.value)

        viewModel.dismissManagement()
        assertNull(viewModel.managementGame.value)
    }

    @Test
    fun `hiding a game closes its sheet`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = GameSpaceViewModel(
            library,
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            FakePlatforms(),
            GameLaunchCoordinator(FakeLauncher()),
            FakeActivity(),
        )
        observe(viewModel)
        library.emit(content(amongUs, silver))
        advanceUntilIdle()
        viewModel.onGameLongPress(amongUs)

        viewModel.hide(amongUs)
        advanceUntilIdle()

        assertNull(viewModel.managementGame.value)
    }

    @Test
    fun `recently launched puts the newest dispatch first and never launched games last`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val wuthering = game("Wuthering Waves", "com.kurogame.wutheringwaves.global")
            val activity = FakeActivity(
                listOf(
                    summary(amongUs, Instant.parse("2026-12-13T10:05:00Z"), launchCount = 3),
                    summary(wuthering, Instant.parse("2026-12-13T10:00:00Z"), launchCount = 1),
                ),
            )
            val viewModel = GameSpaceViewModel(
                library,
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                FakePlatforms(),
                GameLaunchCoordinator(FakeLauncher()),
                activity,
            )
            val state = observe(viewModel)
            library.emit(content(silver, amongUs, wuthering))

            viewModel.onSortOrderChange(GameSortOrder.RecentlyLaunched)
            advanceUntilIdle()

            assertEquals(listOf(amongUs, wuthering, silver), state.value.games)
        }

    @Test
    fun `recently launched uses name order when timestamps are equal`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val wuthering = game("Wuthering Waves", "com.kurogame.wutheringwaves.global")
        val sameInstant = Instant.parse("2026-12-13T10:00:00Z")
        val activity = FakeActivity(
            listOf(
                summary(wuthering, sameInstant, launchCount = 1),
                summary(amongUs, sameInstant, launchCount = 1),
            ),
        )
        val viewModel = GameSpaceViewModel(
            library,
            FakeOverrides(),
            FakeCandidates(),
            FakeFavorites(),
            FakePlatforms(),
            GameLaunchCoordinator(FakeLauncher()),
            activity,
        )
        val state = observe(viewModel)
        library.emit(content(wuthering, amongUs, silver))

        viewModel.onSortOrderChange(GameSortOrder.RecentlyLaunched)
        advanceUntilIdle()

        // Among Us < Wuthering Waves alphabetically; Silver Palace was never launched.
        assertEquals(listOf(amongUs, wuthering, silver), state.value.games)
    }

    @Test
    fun `an activity read failure falls back to name order without breaking the library`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val activity = FakeActivity(failReads = true)
            val viewModel = GameSpaceViewModel(
                library,
                FakeOverrides(),
                FakeCandidates(),
                FakeFavorites(),
                FakePlatforms(),
                GameLaunchCoordinator(FakeLauncher()),
                activity,
            )
            val state = observe(viewModel)
            library.emit(content(silver, amongUs))

            viewModel.onSortOrderChange(GameSortOrder.RecentlyLaunched)
            advanceUntilIdle()

            // Name order: Among Us, then Silver Palace. History is unknown, not claimed empty.
            assertEquals(listOf(amongUs, silver), state.value.games)
        }

    private fun summary(
        game: Game,
        lastLaunchAt: Instant,
        launchCount: Int,
    ) = GameActivitySummary(
        identity = GameIdentity.android(game.packageName),
        firstLaunchAt = lastLaunchAt,
        lastLaunchAt = lastLaunchAt,
        launchCount = launchCount,
    )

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

    private class FakeLauncher(
        var outcome: GameLaunchOutcome = GameLaunchOutcome.Dispatched,
    ) : GameLauncher {
        val requests = mutableListOf<Pair<PlatformId, GameLaunchTarget>>()

        override suspend fun launch(
            platformId: PlatformId,
            target: GameLaunchTarget,
        ): GameLaunchOutcome {
            requests += platformId to target
            return outcome
        }
    }

    private class FakeActivity(
        initial: List<GameActivitySummary> = emptyList(),
        var failReads: Boolean = false,
    ) : GameActivityRepository {
        private val recent = MutableStateFlow(initial)

        override fun observeRecent(limit: Int): Flow<List<GameActivitySummary>> = if (failReads) {
            flow { throw IOException("activity database unavailable") }
        } else {
            recent
        }

        override fun observeVisibleRecent(
            library: List<Game>,
            limit: Int,
        ): Flow<List<GameActivitySummary>> = if (failReads) {
            flow { throw IOException("activity database unavailable") }
        } else {
            recent.map { rows ->
                rows.resolveRecentGames(library).take(limit.coerceAtLeast(1)).map { it.activity }
            }
        }

        override fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?> =
            recent.map { rows -> rows.firstOrNull { it.identity == identity } }

        override fun observeLastLaunch(identity: GameIdentity): Flow<Instant?> =
            observeActivity(identity).map { it?.lastLaunchAt }

        override fun observeLaunchCount(identity: GameIdentity): Flow<Int> =
            observeActivity(identity).map { it?.launchCount ?: 0 }

        override fun observeLaunchEvents(
            identity: GameIdentity,
            limit: Int,
        ): Flow<List<GameLaunchEvent>> = flow { emit(emptyList()) }

        override suspend fun recordSuccessfulDispatch(
            identity: GameIdentity,
            dispatchedAt: Instant,
        ) = Unit

        override suspend fun clearGame(identity: GameIdentity) {
            recent.value = recent.value.filterNot { it.identity == identity }
        }

        override suspend fun clearAll() {
            recent.value = emptyList()
        }
    }

    private class FakePlatform(override val id: PlatformId) : GamePlatform {
        override val gameCount = MutableStateFlow<Int?>(null)
        override val isConfigured = MutableStateFlow(false)
    }

    private class FakePlatforms(
        initial: List<AvailablePlatform> = listOf(
            AvailablePlatform(FakePlatform(PlatformId.Android), null),
        ),
    ) : GamePlatformRegistry {
        private val flow = MutableStateFlow(initial)
        override val availablePlatforms: Flow<List<AvailablePlatform>> = flow

        override fun register(integration: com.arvex.gaming.core.domain.PlatformIntegration) = Unit

        override fun unregister(id: PlatformId) = Unit

        fun emit(platforms: List<AvailablePlatform>) {
            flow.value = platforms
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
