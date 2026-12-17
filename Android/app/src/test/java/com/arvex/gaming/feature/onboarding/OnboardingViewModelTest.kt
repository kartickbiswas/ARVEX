package com.arvex.gaming.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.DevicePerformanceRepository
import com.arvex.gaming.core.domain.GameActivityRepository
import com.arvex.gaming.core.domain.GameActivitySummary
import com.arvex.gaming.core.domain.GameFavoritesRepository
import com.arvex.gaming.core.domain.GameIdentity
import com.arvex.gaming.core.domain.GameLaunchEvent
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.OnboardingCompletion
import com.arvex.gaming.core.domain.OnboardingRepository
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.domain.PermissionStatus
import com.arvex.gaming.core.domain.PermissionStatusSource
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Onboarding rules: steps, live permission reads, honest preparation, one completion write. */
@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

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
    fun `starts on welcome and reads real permission states`() = runTest(dispatcher) {
        val viewModel = newViewModel()
        val state = observe(viewModel)

        advanceUntilIdle()

        assertEquals(OnboardingStep.Welcome, state.value.step)
        assertEquals(
            listOf(
                PermissionKind.USAGE_ACCESS to PermissionState.NotGranted,
                PermissionKind.DRAW_OVER_OTHER_APPS to PermissionState.Granted,
                PermissionKind.NOTIFICATIONS to PermissionState.Unsupported,
            ),
            state.value.permissions.map { it.kind to it.state },
        )
    }

    @Test
    fun `production flow omits optional setup and moves welcome to preparation to ready`() =
        runTest(dispatcher) {
            val viewModel = newViewModel()
            val state = observe(viewModel)
            advanceUntilIdle()

            assertEquals(
                listOf(OnboardingStep.Welcome, OnboardingStep.Preparation, OnboardingStep.Ready),
                state.value.visibleSteps,
            )

            viewModel.onGetStarted()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Preparation, state.value.step)
            assertEquals(PrepGamesResult.Scanning, state.value.games)

            viewModel.onContinuePreparation()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Ready, state.value.step)

            viewModel.onBack()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Preparation, state.value.step)
            viewModel.onBack()
            assertEquals(OnboardingStep.Welcome, state.value.step)
            viewModel.onBack()
            assertEquals(OnboardingStep.Welcome, state.value.step)
        }

    @Test
    fun `four screen configuration includes optional setup only when a permission is actionable`() =
        runTest(dispatcher) {
            val viewModel = newViewModel(
                actionablePermissions = setOf(
                    PermissionKind.USAGE_ACCESS,
                    PermissionKind.DRAW_OVER_OTHER_APPS,
                ),
            )
            val state = observe(viewModel)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    OnboardingStep.Welcome,
                    OnboardingStep.Permissions,
                    OnboardingStep.Preparation,
                    OnboardingStep.Ready,
                ),
                state.value.visibleSteps,
            )
            assertEquals(
                mapOf(
                    PermissionKind.USAGE_ACCESS to true,
                    PermissionKind.DRAW_OVER_OTHER_APPS to false,
                    PermissionKind.NOTIFICATIONS to false,
                ),
                state.value.permissions.associate { it.kind to it.actionable },
            )

            viewModel.onGetStarted()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Permissions, state.value.step)

            viewModel.onContinueFromPermissions()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Preparation, state.value.step)
            assertEquals(PrepGamesResult.Scanning, state.value.games)

            viewModel.onContinuePreparation()
            assertEquals(OnboardingStep.Ready, state.value.step)
            viewModel.onBack()
            assertEquals(OnboardingStep.Preparation, state.value.step)
            viewModel.onBack()
            assertEquals(OnboardingStep.Permissions, state.value.step)
            viewModel.onBack()
            assertEquals(OnboardingStep.Welcome, state.value.step)
        }

    @Test
    fun `a granted permission is not actionable and hides optional setup`() = runTest(dispatcher) {
        val source = FakePermissionSource(
            states = listOf(
                PermissionStatus(PermissionKind.USAGE_ACCESS, PermissionState.Granted),
                PermissionStatus(PermissionKind.DRAW_OVER_OTHER_APPS, PermissionState.NotGranted),
                PermissionStatus(PermissionKind.NOTIFICATIONS, PermissionState.Unsupported),
            ),
        )
        val viewModel = newViewModel(
            permissions = source,
            actionablePermissions = setOf(PermissionKind.USAGE_ACCESS),
        )
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(
            listOf(OnboardingStep.Welcome, OnboardingStep.Preparation, OnboardingStep.Ready),
            state.value.visibleSteps,
        )
        viewModel.onGetStarted()
        advanceUntilIdle()
        assertEquals(OnboardingStep.Preparation, state.value.step)
    }

    @Test
    fun `optional setup hides while open when its last actionable permission becomes handled`() =
        runTest(dispatcher) {
            val source = FakePermissionSource()
            val viewModel = newViewModel(
                permissions = source,
                actionablePermissions = setOf(PermissionKind.USAGE_ACCESS),
            )
            val state = observe(viewModel)
            advanceUntilIdle()

            viewModel.onGetStarted()
            advanceUntilIdle()
            assertEquals(OnboardingStep.Permissions, state.value.step)

            source.states = source.states.map {
                if (it.kind == PermissionKind.USAGE_ACCESS) {
                    it.copy(state = PermissionState.Granted)
                } else {
                    it
                }
            }
            viewModel.refreshPermissions()
            advanceUntilIdle()

            assertEquals(OnboardingStep.Preparation, state.value.step)
            assertTrue(
                state.value.visibleSteps.none { it == OnboardingStep.Permissions },
            )
        }

    @Test
    fun `preparation reports the real discovered games and device counts`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(library = library)
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onGetStarted()
        viewModel.onContinueFromPermissions()
        advanceUntilIdle()

        assertEquals(PrepGamesResult.Scanning, state.value.games)
        assertEquals(PrepStepState.Done, state.value.preferencesLoaded)

        val games = listOf(
            game("Alpha", "com.example.alpha"),
            game("Beta", "com.example.beta"),
            game("Off", "com.example.off", GameAvailability.DISABLED),
        )
        library.emit(GameLibraryState.Content(games, 0, 0))
        advanceUntilIdle()

        val found = state.value.games as PrepGamesResult.Found
        assertEquals(listOf("Alpha", "Beta"), found.games.map { it.displayName })
        assertEquals(PrepDeviceResult.Checked(5, 6), state.value.device)
    }

    @Test
    fun `a zero game scan is a real result, not a failure`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(library = library)
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onGetStarted()
        viewModel.onContinueFromPermissions()
        library.emit(GameLibraryState.Content(emptyList(), 3, 1))
        advanceUntilIdle()

        assertEquals(PrepGamesResult.Found(emptyList()), state.value.games)
        assertTrue(state.value.discoveredGames.isEmpty())
    }

    @Test
    fun `discovery failure is reported honestly and keeps the other rows`() = runTest(dispatcher) {
        val library = FakeLibrary()
        val viewModel = newViewModel(library = library)
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onGetStarted()
        viewModel.onContinueFromPermissions()
        library.emit(GameLibraryState.DiscoveryFailed(com.arvex.gaming.core.domain.GameDiscoveryFailure.QUERY_FAILED))
        advanceUntilIdle()

        assertEquals(PrepGamesResult.Failed, state.value.games)
        assertEquals(PrepStepState.Done, state.value.preferencesLoaded)
    }

    @Test
    fun `skip preparation stops waiting and lands on ready with skipped results`() = runTest(dispatcher) {
        val viewModel = newViewModel()
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onGetStarted()
        viewModel.onContinueFromPermissions()
        advanceUntilIdle()
        viewModel.onSkipPreparation()
        advanceUntilIdle()

        assertEquals(OnboardingStep.Ready, state.value.step)
        assertEquals(PrepGamesResult.Skipped, state.value.games)
        // The device read may already have finished before Skip; a real result is never downgraded.
        assertTrue(
            state.value.device is PrepDeviceResult.Skipped ||
                state.value.device is PrepDeviceResult.Checked,
        )
    }

    @Test
    fun `back walks one step at a time and never leaves welcome`() = runTest(dispatcher) {
        val viewModel = newViewModel(
            actionablePermissions = setOf(PermissionKind.USAGE_ACCESS),
        )
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onBack()
        assertEquals(OnboardingStep.Welcome, state.value.step)

        viewModel.onGetStarted()
        viewModel.onContinueFromPermissions()
        advanceUntilIdle()
        viewModel.onBack()
        assertEquals(OnboardingStep.Permissions, state.value.step)
        viewModel.onBack()
        assertEquals(OnboardingStep.Welcome, state.value.step)
    }

    @Test
    fun `enter writes completion once and emits the event`() = runTest(dispatcher) {
        val repository = FakeOnboardingRepository()
        val viewModel = newViewModel(onboarding = repository)
        val state = observe(viewModel)
        var entered = 0
        val collection = launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.completed.collect { entered++ }
        }
        advanceUntilIdle()

        viewModel.onEnterArvex()
        advanceUntilIdle()
        viewModel.onEnterArvex()
        advanceUntilIdle()

        assertEquals(listOf(FIXED_MILLIS), repository.marks)
        assertEquals(1, entered)
        assertFalse(state.value.isCompleting)
        collection.cancel()
    }

    @Test
    fun `a failed completion write is reported and can be retried`() = runTest(dispatcher) {
        val repository = FakeOnboardingRepository(failWrites = true)
        val viewModel = newViewModel(onboarding = repository)
        val state = observe(viewModel)
        advanceUntilIdle()

        viewModel.onEnterArvex()
        advanceUntilIdle()

        assertTrue(repository.marks.isEmpty())
        assertTrue(state.value.completionFailed)
        assertFalse(state.value.isCompleting)

        repository.failWrites = false
        viewModel.onEnterArvex()
        advanceUntilIdle()
        assertEquals(listOf(FIXED_MILLIS), repository.marks)
        assertFalse(state.value.completionFailed)
    }

    @Test
    fun `refresh re-reads statuses from the source`() = runTest(dispatcher) {
        val source = FakePermissionSource()
        val viewModel = newViewModel(permissions = source)
        val state = observe(viewModel)
        advanceUntilIdle()

        source.states = source.states.map {
            if (it.kind == PermissionKind.USAGE_ACCESS) {
                it.copy(state = PermissionState.Granted)
            } else {
                it
            }
        }
        viewModel.refreshPermissions()
        advanceUntilIdle()

        assertEquals(
            PermissionState.Granted,
            state.value.permissions.first { it.kind == PermissionKind.USAGE_ACCESS }.state,
        )
    }

    @Test
    fun `the step restores from saved state but permissions are re-read`() = runTest(dispatcher) {
        val handle = SavedStateHandle(mapOf(OnboardingViewModel.KEY_STEP to OnboardingStep.Preparation.name))
        val viewModel = newViewModel(savedStateHandle = handle)
        val state = observe(viewModel)
        advanceUntilIdle()

        assertEquals(OnboardingStep.Preparation, state.value.step)
        assertTrue(state.value.permissions.all { it.state != null })

        viewModel.onContinueFromPermissions()
        assertEquals(OnboardingStep.Preparation, state.value.step)
        assertEquals(
            OnboardingStep.Preparation.name,
            handle.get<String>(OnboardingViewModel.KEY_STEP),
        )
    }

    private fun newViewModel(
        onboarding: FakeOnboardingRepository = FakeOnboardingRepository(),
        permissions: FakePermissionSource = FakePermissionSource(),
        library: FakeLibrary = FakeLibrary(),
        overrides: FakeOverrides = FakeOverrides(),
        favorites: FakeFavorites = FakeFavorites(),
        activity: FakeActivity = FakeActivity(),
        performance: FakePerformance = FakePerformance(),
        actionablePermissions: Set<PermissionKind> = emptySet(),
        savedStateHandle: SavedStateHandle = SavedStateHandle(),
    ) = OnboardingViewModel(
        onboardingRepository = onboarding,
        permissionStatusSource = permissions,
        libraryRepository = library,
        overridesRepository = overrides,
        favoritesRepository = favorites,
        activityRepository = activity,
        performanceRepository = performance,
        actionablePermissions = actionablePermissions,
        clock = Clock.fixed(Instant.ofEpochMilli(FIXED_MILLIS), ZoneOffset.UTC),
        savedStateHandle = savedStateHandle,
    )

    private fun TestScope.observe(viewModel: OnboardingViewModel): StateFlow<OnboardingUiState> {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { }
        }
        return viewModel.uiState
    }

    private class FakeOnboardingRepository(var failWrites: Boolean = false) : OnboardingRepository {
        val marks = mutableListOf<Long>()
        private val completion = MutableStateFlow(
            OnboardingCompletion(completed = false, completedAtEpochMillis = null),
        )

        override fun observeCompletion(): Flow<OnboardingCompletion> = completion

        override suspend fun markCompleted(nowEpochMillis: Long) {
            if (failWrites) throw IOException("store unavailable")
            marks += nowEpochMillis
            completion.value = OnboardingCompletion(true, nowEpochMillis)
        }
    }

    private class FakePermissionSource(
        var states: List<PermissionStatus> = listOf(
            PermissionStatus(PermissionKind.USAGE_ACCESS, PermissionState.NotGranted),
            PermissionStatus(PermissionKind.DRAW_OVER_OTHER_APPS, PermissionState.Granted),
            PermissionStatus(PermissionKind.NOTIFICATIONS, PermissionState.Unsupported),
        ),
    ) : PermissionStatusSource {
        override suspend fun status(kind: PermissionKind): PermissionStatus =
            states.first { it.kind == kind }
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
        override val overrides: Flow<Map<PackageName, UserGameOverrides>> =
            flowOf(emptyMap())

        override suspend fun add(packageName: PackageName) = Unit
        override suspend fun hide(packageName: PackageName) = Unit
        override suspend fun remove(packageName: PackageName) = Unit
        override suspend fun clear() = Unit
    }

    private class FakeFavorites : GameFavoritesRepository {
        override val favorites: Flow<Set<PackageName>> = flowOf(emptySet())

        override suspend fun add(packageName: PackageName) = Unit
        override suspend fun remove(packageName: PackageName) = Unit
        override suspend fun toggle(packageName: PackageName): Boolean = true
    }

    private class FakeActivity : GameActivityRepository {
        override fun observeRecent(limit: Int): Flow<List<GameActivitySummary>> = flowOf(emptyList())

        override fun observeVisibleRecent(
            library: List<Game>,
            limit: Int,
        ): Flow<List<GameActivitySummary>> = flowOf(emptyList())

        override fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?> =
            flowOf(null)

        override fun observeLastLaunch(identity: GameIdentity): Flow<Instant?> =
            flowOf(null)

        override fun observeLaunchCount(identity: GameIdentity): Flow<Int> = flowOf(0)

        override fun observeLaunchEvents(
            identity: GameIdentity,
            limit: Int,
        ): Flow<List<GameLaunchEvent>> = flowOf(emptyList())

        override suspend fun recordSuccessfulDispatch(
            identity: GameIdentity,
            dispatchedAt: Instant,
        ) = Unit

        override suspend fun clearGame(identity: GameIdentity) = Unit
        override suspend fun clearAll() = Unit
    }

    private class FakePerformance : DevicePerformanceRepository {
        override val snapshot: Flow<PerformanceSnapshot> = flowOf(snapshot())
    }

    private companion object {
        const val FIXED_MILLIS = 1_700_000_000_000L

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

        fun snapshot() = PerformanceSnapshot(
            memory = MetricReading.Available(
                MemoryReading(totalBytes = 8_000_000_000L, availableBytes = 3_000_000_000L),
            ),
            battery = MetricReading.Available(
                BatteryReading(percent = 80, isCharging = false, temperatureCelsius = 30f),
            ),
            storage = MetricReading.Available(
                StorageReading(totalBytes = 100_000_000_000L, availableBytes = 40_000_000_000L),
            ),
            cpu = MetricReading.Available(
                CpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a")),
            ),
            cpuUtilization = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            thermal = MetricReading.Available(ThermalStatus.LIGHT),
            sampledAt = Instant.ofEpochMilli(FIXED_MILLIS),
        )
    }
}
