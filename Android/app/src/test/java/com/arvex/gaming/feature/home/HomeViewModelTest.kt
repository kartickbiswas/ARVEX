package com.arvex.gaming.feature.home

import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedCatalog
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameActivitySummary
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchCoordinator
import com.arvex.gaming.core.domain.GameLaunchEvent
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameLaunchTarget
import com.arvex.gaming.core.domain.GameLauncher
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.SuggestedGameCatalog
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.domain.limitRecent
import com.arvex.gaming.core.domain.resolveRecentGames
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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
 * Home's own presentation rules: real data order, independent section failures, honest suggestions,
 * the shared launch gate and the actions available from the management sheet.
 *
 * The fakes are deliberately dumb. They never derive Home state themselves, so each assertion proves
 * the ViewModel did the filtering, joining, ordering and failure mapping.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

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
    fun `initial state reports loading for every section without fake content`() = runTest(dispatcher) {
        val viewModel = newViewModel()
        val state = observe(viewModel)

        assertEquals(HomeRecentState.Loading, state.value.recent)
        assertEquals(HomeInstalledState.Loading, state.value.installed)
        assertEquals(HomePerformanceState.Loading, state.value.performance)
        assertEquals(HomeSuggestedState.Loading, state.value.suggested)
    }

    @Test
    fun `installed games keep available games in stable name order`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(library = library)
        val state = observe(viewModel)

        library.emit(
            content(
                game("Zenith", "com.example.zenith"),
                game("alpha Strike", "com.example.alpha"),
                game("Beta", "com.example.beta"),
                game("Disabled", "com.example.disabled", GameAvailability.DISABLED),
                game("No target", "com.example.notarget", GameAvailability.LAUNCH_TARGET_MISSING),
            ),
        )
        advanceUntilIdle()

        val installed = state.value.installed as HomeInstalledState.Content
        assertEquals(
            listOf("alpha Strike", "Beta", "Zenith"),
            installed.games.map { it.displayName },
        )
    }

    @Test
    fun `scan and decision failures stay distinct and do not become an empty library`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val viewModel = newViewModel(library = library)
            val state = observe(viewModel)

            library.emit(GameLibraryState.DiscoveryFailed(GameDiscoveryFailure.SECURITY_RESTRICTED))
            advanceUntilIdle()

            assertEquals(
                HomeInstalledState.Failed(
                    HomeLibraryFailure.Discovery(GameDiscoveryFailure.SECURITY_RESTRICTED),
                ),
                state.value.installed,
            )
            assertEquals(HomeRecentState.LibraryUnavailable, state.value.recent)
            assertEquals(HomeSuggestedState.LibraryUnavailable, state.value.suggested)

            library.emit(GameLibraryState.OverridesFailed)
            advanceUntilIdle()

            assertEquals(
                HomeInstalledState.Failed(HomeLibraryFailure.Overrides),
                state.value.installed,
            )
            assertEquals(HomeRecentState.LibraryUnavailable, state.value.recent)
        }

    @Test
    fun `recently played is newest first and limited to eight games`() = runTest(dispatcher) {
        val games = (1..10).map { index -> game("Game $index", "com.example.game$index") }
        val summaries = games.mapIndexed { index, game -> summary(game, minutesAgo = index.toLong()) }
        val library = FakeLibrary()
        val viewModel = newViewModel(
            library = library,
            activity = FakeActivity(recent = summaries),
        )
        val state = observe(viewModel)

        library.emit(content(*games.toTypedArray()))
        advanceUntilIdle()

        val recent = state.value.recent as HomeRecentState.Content
        assertEquals(HomeViewModel.HOME_RECENT_LIMIT, recent.games.size)
        assertEquals(games.take(HomeViewModel.HOME_RECENT_LIMIT), recent.games)
    }

    @Test
    fun `a history failure cannot hide the installed games`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(
            library = library,
            activity = FakeActivity(failReads = true),
        )
        val state = observe(viewModel)

        library.emit(content(amongUs))
        advanceUntilIdle()

        assertEquals(HomeRecentState.HistoryUnavailable, state.value.recent)
        assertEquals(
            HomeInstalledState.Content(listOf(amongUs)),
            state.value.installed,
        )
    }

    @Test
    fun `a performance failure leaves the game sections intact`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(
            library = library,
            performance = FakePerformance(fail = true),
        )
        val state = observe(viewModel)

        library.emit(content(amongUs))
        advanceUntilIdle()

        assertEquals(HomePerformanceState.Failed, state.value.performance)
        assertEquals(HomeInstalledState.Content(listOf(amongUs)), state.value.installed)
        assertTrue(state.value.suggested is HomeSuggestedState.Content)
    }

    @Test
    fun `a real performance snapshot is published unchanged`() = runTest(dispatcher) {
        val snapshot = performanceSnapshot()
        val viewModel = newViewModel(performance = FakePerformance(snapshot))
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(HomePerformanceState.Content(snapshot), state.value.performance)
    }

    @Test
    fun `suggestions exclude installed and hidden games but keep the catalog order`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val viewModel = newViewModel(
                library = library,
                overrides = FakeOverrides(
                    mapOf(clash.packageName!! to UserGameOverrides(hidden = true)),
                ),
                catalog = FakeCatalog(listOf(minecraft, amongUsSuggested, clash)),
            )
            val state = observe(viewModel)

            library.emit(content(amongUs))
            advanceUntilIdle()

            val suggested = state.value.suggested as HomeSuggestedState.Content
            assertEquals(listOf("minecraft"), suggested.games.map { it.id })
        }

    @Test
    fun `suggestions report everything installed instead of showing an empty row`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val viewModel = newViewModel(
                library = library,
                catalog = FakeCatalog(listOf(minecraft, amongUsSuggested)),
            )
            val state = observe(viewModel)

            library.emit(content(minecraftGame, amongUs))
            advanceUntilIdle()

            assertEquals(HomeSuggestedState.AllInstalled, state.value.suggested)
        }

    @Test
    fun `an empty catalog is reported as missing content, not as everything installed`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val viewModel = newViewModel(library = library, catalog = FakeCatalog(emptyList()))
            val state = observe(viewModel)

            library.emit(content())
            advanceUntilIdle()

            assertEquals(HomeSuggestedState.EmptyCatalog, state.value.suggested)
        }

    @Test
    fun `suggestions wait for installed games when decisions cannot be read`() =
        runTest(dispatcher) {
            val library = FakeLibrary()
            val viewModel = newViewModel(
                library = library,
                overrides = FakeOverrides(failReads = true),
            )
            val state = observe(viewModel)

            library.emit(content())
            advanceUntilIdle()

            assertEquals(HomeSuggestedState.LibraryUnavailable, state.value.suggested)
        }

    @Test
    fun `launch sends the stable target on Android and stays silent when accepted`() =
        runTest(dispatcher) {
            val launcher = FakeLauncher()
            val viewModel = newViewModel(launcher = launcher)
            val state = observe(viewModel)

            viewModel.launch(amongUs)
            advanceUntilIdle()

            assertEquals(
                listOf(PlatformId.Android to GameLaunchTarget.from(amongUs.packageName, null)),
                launcher.requests,
            )
            // A dispatched intent is not proof of gameplay, so no success message is shown.
            assertNull(state.value.message)
        }

    @Test
    fun `every launch failure reason becomes its own Home message`() = runTest(dispatcher) {
        val cases = mapOf(
            GameLaunchOutcome.NotInstalled to HomeMessageKind.LaunchNotInstalled,
            GameLaunchOutcome.Disabled to HomeMessageKind.LaunchDisabled,
            GameLaunchOutcome.LaunchTargetMissing to HomeMessageKind.LaunchTargetMissing,
            GameLaunchOutcome.UnsupportedPlatform to HomeMessageKind.LaunchUnsupportedPlatform,
            GameLaunchOutcome.SecurityRestricted to HomeMessageKind.LaunchRestricted,
            GameLaunchOutcome.ActivityNotFound to HomeMessageKind.LaunchFailed,
            GameLaunchOutcome.Failed to HomeMessageKind.LaunchFailed,
        )

        cases.forEach { (outcome, kind) ->
            val viewModel = newViewModel(launcher = FakeLauncher(outcome))
            val state = observe(viewModel)

            viewModel.launch(amongUs)
            advanceUntilIdle()

            assertEquals(HomeMessage(kind = kind, gameName = "Among Us"), state.value.message)
        }
    }

    @Test
    fun `a rapid duplicate launch is suppressed by the shared coordinator`() = runTest(dispatcher) {
        var now = 5_000L
        val launcher = FakeLauncher()
        val viewModel = newViewModel(launcher = launcher, clock = { now })

        viewModel.launch(amongUs)
        viewModel.launch(amongUs)
        advanceUntilIdle()

        assertEquals(1, launcher.requests.size)

        now += GameLaunchCoordinator.DUPLICATE_WINDOW_MILLIS
        viewModel.launch(amongUs)
        advanceUntilIdle()

        assertEquals(2, launcher.requests.size)
    }

    @Test
    fun `long press opens the shared management sheet and dismissal closes it`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val state = observe(viewModel)

            viewModel.onGameLongPress(amongUs)
            advanceUntilIdle()
            assertEquals(amongUs, state.value.managementGame)

            viewModel.dismissManagement()
            advanceUntilIdle()
            assertNull(state.value.managementGame)
        }

    @Test
    fun `hiding a game records the decision, closes the sheet and explains it`() =
        runTest(dispatcher) {
            val overrides = FakeOverrides()
            val viewModel = newViewModel(overrides = overrides)
            val state = observe(viewModel)
            viewModel.onGameLongPress(amongUs)

            viewModel.hide(amongUs)
            advanceUntilIdle()

            assertEquals(listOf(amongUs.packageName), overrides.hidden)
            assertNull(state.value.managementGame)
            assertEquals(
                HomeMessage(HomeMessageKind.GameHidden, "Among Us"),
                state.value.message,
            )

            viewModel.dismissMessage()
            advanceUntilIdle()
            assertNull(state.value.message)
        }

    @Test
    fun `a failed hide is reported and keeps the sheet open`() = runTest(dispatcher) {
        val overrides = FakeOverrides(failWrites = true)
        val viewModel = newViewModel(overrides = overrides)
        val state = observe(viewModel)
        viewModel.onGameLongPress(amongUs)

        viewModel.hide(amongUs)
        advanceUntilIdle()

        assertEquals(HomeMessage(HomeMessageKind.ActionFailed), state.value.message)
        assertEquals(amongUs, state.value.managementGame)
    }

    @Test
    fun `unavailable app info, uninstall and destination are announced honestly`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val state = observe(viewModel)

            viewModel.onAppInfoUnavailable()
            advanceUntilIdle()
            assertEquals(HomeMessage(HomeMessageKind.AppInfoUnavailable), state.value.message)

            viewModel.onUninstallUnavailable()
            advanceUntilIdle()
            assertEquals(HomeMessage(HomeMessageKind.UninstallUnavailable), state.value.message)

            viewModel.onDestinationUnavailable(minecraft)
            advanceUntilIdle()
            assertEquals(
                HomeMessage(HomeMessageKind.DestinationUnavailable, "Minecraft"),
                state.value.message,
            )
        }

    @Test
    fun `refresh asks the shared library for a new scan`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(library = library)

        viewModel.refresh()

        assertEquals(1, library.refreshes)
    }

    @Test
    fun `device sampling stops shortly after Home is no longer observed`() = runTest(dispatcher) {
        val performance = TrackingPerformance()
        val viewModel = newViewModel(performance = performance)
        val subscription = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        advanceUntilIdle()
        assertEquals(1, performance.activeCollectors)

        subscription.cancel()
        advanceTimeBy(HomeViewModel.STOP_TIMEOUT_MILLIS + 1)
        advanceUntilIdle()

        assertEquals(0, performance.activeCollectors)
    }

    private fun newViewModel(
        library: FakeLibrary = FakeLibrary(),
        overrides: FakeOverrides = FakeOverrides(),
        activity: FakeActivity = FakeActivity(),
        performance: DevicePerformanceRepository = FakePerformance(),
        catalog: SuggestedGameCatalog = FakeCatalog(listOf(minecraft, amongUsSuggested, clash)),
        featured: FeaturedCatalog = FakeFeatured(listOf(welcomeItem)),
        launcher: GameLauncher = FakeLauncher(),
        clock: () -> Long = { 0L },
    ) = HomeViewModel(
        libraryRepository = library,
        overridesRepository = overrides,
        activityRepository = activity,
        performanceRepository = performance,
        suggestedCatalog = catalog,
        featuredCatalog = featured,
        launchCoordinator = GameLaunchCoordinator(launcher, clock = clock),
    )

    @Test
    fun `only featured items inside their validity window are shown`() = runTest(dispatcher) {
        val expired = FeaturedItem(
            id = "expired",
            kind = FeaturedKind.Event,
            title = "Old event",
            action = FeaturedAction.None,
            validUntilEpochMillis = 10L,
        )
        val viewModel = newViewModel(featured = FakeFeatured(listOf(welcomeItem, expired)))
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(listOf("welcome"), state.value.featured.map { item -> item.id })
    }

    @Test
    fun `an empty featured catalog leaves the banner state empty`() = runTest(dispatcher) {
        val viewModel = newViewModel(featured = FakeFeatured(emptyList()))
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(emptyList<FeaturedItem>(), state.value.featured)
    }

    private fun TestScope.observe(viewModel: HomeViewModel): StateFlow<HomeUiState> {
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

    private fun summary(game: Game, minutesAgo: Long) = GameActivitySummary(
        identity = GameIdentity.android(game.packageName),
        firstLaunchAt = BASE_INSTANT.minusSeconds(minutesAgo * 60),
        lastLaunchAt = BASE_INSTANT.minusSeconds(minutesAgo * 60),
        launchCount = 1,
    )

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

    private class FakeOverrides(
        initial: Map<PackageName, UserGameOverrides> = emptyMap(),
        var failReads: Boolean = false,
        var failWrites: Boolean = false,
    ) : UserGameOverridesRepository {
        private val flow = MutableStateFlow(initial)
        override val overrides: Flow<Map<PackageName, UserGameOverrides>> = if (failReads) {
            flow { throw IOException("override store unavailable") }
        } else {
            flow
        }
        val hidden = mutableListOf<PackageName>()

        override suspend fun add(packageName: PackageName) {
            failIfAsked()
            flow.value = flow.value + (packageName to UserGameOverrides(added = true))
        }

        override suspend fun hide(packageName: PackageName) {
            failIfAsked()
            hidden += packageName
            flow.value = flow.value + (packageName to UserGameOverrides(hidden = true))
        }

        override suspend fun remove(packageName: PackageName) {
            failIfAsked()
            flow.value = flow.value - packageName
        }

        override suspend fun clear() {
            failIfAsked()
            flow.value = emptyMap()
        }

        private fun failIfAsked() {
            if (failWrites) throw IOException("override store unavailable")
        }
    }

    private class FakeActivity(
        recent: List<GameActivitySummary> = emptyList(),
        var failReads: Boolean = false,
    ) : GameActivityRepository {
        private val rows = MutableStateFlow(recent)

        override fun observeRecent(limit: Int): Flow<List<GameActivitySummary>> = if (failReads) {
            failing()
        } else {
            rows.map { it.take(limit) }
        }

        override fun observeVisibleRecent(
            library: List<Game>,
            limit: Int,
        ): Flow<List<GameActivitySummary>> = if (failReads) {
            failing()
        } else {
            rows.map { summaries ->
                summaries.resolveRecentGames(library).limitRecent(limit).map { it.activity }
            }
        }

        override fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?> =
            rows.map { summaries -> summaries.firstOrNull { it.identity == identity } }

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
            rows.value = rows.value.filterNot { it.identity == identity }
        }

        override suspend fun clearAll() {
            rows.value = emptyList()
        }

        private fun <T> failing(): Flow<T> = flow { throw IOException("activity unavailable") }
    }

    private class FakePerformance(
        private val reading: PerformanceSnapshot = performanceSnapshot(),
        fail: Boolean = false,
    ) : DevicePerformanceRepository {
        private val readings = MutableStateFlow(reading)
        override val snapshot: Flow<PerformanceSnapshot> = if (fail) {
            flow { throw IOException("performance unavailable") }
        } else {
            readings
        }
    }

    /**
     * Counts live collectors, so the test can prove that `WhileSubscribed` cancels the device flow
     * after Home stops being observed instead of polling in the background.
     */
    private class TrackingPerformance : DevicePerformanceRepository {
        private val collectors = MutableStateFlow(0)
        val activeCollectors: Int get() = collectors.value

        override val snapshot: Flow<PerformanceSnapshot> = flow {
            collectors.value += 1
            try {
                emit(performanceSnapshot())
                awaitCancellation()
            } finally {
                collectors.value -= 1
            }
        }
    }

    private class FakeCatalog(override val games: List<SuggestedGame>) : SuggestedGameCatalog

    private class FakeFeatured(override val items: List<FeaturedItem>) : FeaturedCatalog

    private class FakeLauncher(
        private val outcome: GameLaunchOutcome = GameLaunchOutcome.Dispatched,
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

    private companion object {
        val BASE_INSTANT: Instant = Instant.parse("2026-12-14T10:00:00Z")

        val welcomeItem = FeaturedItem(
            id = "welcome",
            kind = FeaturedKind.Announcement,
            title = "Welcome to ARVEX",
            action = FeaturedAction.OpenGameSpace,
        )

        val amongUs = game("Among Us", "com.innersloth.spacemafia")
        val minecraftGame = game("Minecraft", "com.mojang.minecraftpe")
        val minecraft = SuggestedGame(
            id = "minecraft",
            title = "Minecraft",
            platformId = PlatformId.Android,
            genre = "Sandbox",
            packageName = PackageName("com.mojang.minecraftpe"),
            officialUrl = "https://www.minecraft.net/en-us",
        )
        val clash = SuggestedGame(
            id = "clash-of-clans",
            title = "Clash of Clans",
            platformId = PlatformId.Android,
            genre = "Strategy",
            packageName = PackageName("com.supercell.clashofclans"),
            officialUrl = "https://supercell.com/en/games/clashofclans/",
        )
        val amongUsSuggested = SuggestedGame(
            id = "among-us",
            title = "Among Us",
            platformId = PlatformId.Android,
            genre = "Social deduction",
            packageName = amongUs.packageName,
            officialUrl = "https://www.innersloth.com/games/among-us/",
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

        fun performanceSnapshot(): PerformanceSnapshot = PerformanceSnapshot(
            memory = MetricReading.Available(
                MemoryReading(totalBytes = 8_000_000_000L, availableBytes = 3_000_000_000L),
            ),
            battery = MetricReading.Available(
                BatteryReading(percent = 80, isCharging = false, temperatureCelsius = 30f),
            ),
            storage = MetricReading.Available(
                StorageReading(
                    totalBytes = 100_000_000_000L,
                    availableBytes = 40_000_000_000L,
                ),
            ),
            cpu = MetricReading.Available(
                CpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a")),
            ),
            cpuUtilization = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            thermal = MetricReading.Available(ThermalStatus.LIGHT),
            sampledAt = BASE_INSTANT,
        )
    }
}
