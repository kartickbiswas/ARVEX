package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import java.io.IOException
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Repository tests on the host JVM with fakes only.
 *
 * They never read the real installed-app inventory. Coroutines use a real IO dispatcher and
 * latches, so the tests observe real ordering instead of a virtual clock.
 */
class DefaultGameLibraryRepositoryTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableListOf<Job>()

    private val packageA = PackageName("com.example.alpha")
    private val packageB = PackageName("com.example.beta")
    private val packageC = PackageName("com.example.gamma")

    @After
    fun tearDown() {
        jobs.forEach(Job::cancel)
        scope.cancel()
        runBlocking { scope.coroutineContext[Job]?.join() }
    }

    private fun newRepository(
        discovery: InstalledGameDiscovery,
        overrides: UserGameOverridesRepository = FakeOverrides(),
    ): GameLibraryRepository = DefaultGameLibraryRepository(
        discovery = discovery,
        overridesRepository = overrides,
        scope = scope,
    )

    /** Keeps one collector alive so the shared flow stays subscribed during the test. */
    private fun collectInBackground(repository: GameLibraryRepository): List<GameLibraryState> {
        val states = Collections.synchronizedList(mutableListOf<GameLibraryState>())
        jobs += scope.launch { repository.library.collect { state -> states += state } }
        return states
    }

    private fun snapshot(
        packageName: PackageName,
        label: String = packageName.value.substringAfterLast('.'),
        category: GameCategory = GameCategory.GAME,
        activityEnabled: Boolean = true,
    ) = LauncherAppSnapshot(
        packageName = packageName.value,
        activityName = "${packageName.value}.MainActivity",
        label = label,
        category = category,
        applicationEnabled = true,
        activityEnabled = activityEnabled,
    )

    private suspend fun awaitUntil(message: String, condition: () -> Boolean) {
        withTimeout(5_000) {
            while (!condition()) delay(10)
        }
        assertTrue(message, condition())
    }

    @Test
    fun `the first state is loading and the scan follows`() = runBlocking {
        val gate = CountDownLatch(1)
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(listOf(game(packageA, "Alpha")), 1, 0),
            gate = gate,
        )
        val repository = newRepository(discovery)

        assertEquals(GameLibraryState.Loading, withTimeout(5_000) { repository.library.first() })
        gate.countDown()

        val content = withTimeout(5_000) {
            repository.library.first { it is GameLibraryState.Content }
        }
        assertEquals(1, (content as GameLibraryState.Content).games.size)
        assertEquals(1, discovery.calls.get())
    }

    @Test
    fun `a successful scan with no games is content with an empty list`() = runBlocking {
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(emptyList(), 12, 0),
        )
        val repository = newRepository(discovery)

        val content = withTimeout(5_000) {
            repository.library.first { it is GameLibraryState.Content }
        } as GameLibraryState.Content

        assertTrue(content.games.isEmpty())
        assertEquals(12, content.excludedPackageCount)
        assertEquals(0, content.invalidMetadataCount)
    }

    @Test
    fun `a failed scan is reported as a discovery failure`() = runBlocking {
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Failed(GameDiscoveryFailure.SECURITY_RESTRICTED),
        )
        val repository = newRepository(discovery)

        val state = withTimeout(5_000) {
            repository.library.first { it is GameLibraryState.DiscoveryFailed }
        } as GameLibraryState.DiscoveryFailed

        assertEquals(GameDiscoveryFailure.SECURITY_RESTRICTED, state.reason)
    }

    @Test
    fun `a scan that throws is a discovery failure and not an empty library`() = runBlocking {
        val discovery = ControlledDiscovery(failWith = IllegalStateException("boom"))
        val repository = newRepository(discovery)

        val state = withTimeout(5_000) {
            repository.library.first { it is GameLibraryState.DiscoveryFailed }
        } as GameLibraryState.DiscoveryFailed

        assertEquals(GameDiscoveryFailure.QUERY_FAILED, state.reason)
    }

    @Test
    fun `an unreadable override store is not reported as an empty library`() = runBlocking {
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(emptyList(), 0, 0),
        )
        val overrides = FakeOverrides(failReads = true)
        val repository = newRepository(discovery, overrides)

        val state = withTimeout(5_000) {
            repository.library.first { it !is GameLibraryState.Loading }
        }

        assertEquals(GameLibraryState.OverridesFailed, state)
        assertEquals(0, discovery.calls.get())
    }

    @Test
    fun `classification uses the current override snapshot`() = runBlocking {
        val snapshots = listOf(
            snapshot(packageA),
            snapshot(packageB, category = GameCategory.UNDEFINED),
            snapshot(packageC),
        )
        val overrides = FakeOverrides(
            mapOf(
                packageB to UserGameOverrides(added = true),
                packageC to UserGameOverrides(hidden = true),
            ),
        )
        val repository = newRepository(MapperDiscovery(snapshots), overrides)

        val content = withTimeout(5_000) {
            repository.library.first { it is GameLibraryState.Content }
        } as GameLibraryState.Content

        assertEquals(listOf(packageA, packageB), content.games.map { it.packageName })
        assertEquals(GameClassificationSource.USER_ADDED, content.games[1].classificationSource)
        assertEquals(GameAvailability.AVAILABLE, content.games[1].availability)
    }

    @Test
    fun `an override change triggers a new scan`() = runBlocking {
        val snapshots = listOf(snapshot(packageA))
        val overrides = FakeOverrides()
        val repository = newRepository(MapperDiscovery(snapshots), overrides)
        val states = collectInBackground(repository)

        awaitUntil("the first scan must find the game") {
            states.lastOrNull()?.let { it is GameLibraryState.Content && it.games.size == 1 } == true
        }

        overrides.set(mapOf(packageA to UserGameOverrides(hidden = true)))

        awaitUntil("hiding the package must remove it") {
            states.lastOrNull()?.let { it is GameLibraryState.Content && it.games.isEmpty() } == true
        }
    }

    @Test
    fun `a refresh scans again`() = runBlocking {
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(listOf(game(packageA, "Alpha")), 0, 0),
        )
        val repository = newRepository(discovery)
        val states = collectInBackground(repository)

        awaitUntil("the first scan must finish") {
            states.lastOrNull() is GameLibraryState.Content
        }
        repository.refresh()

        awaitUntil("refresh must scan again") { discovery.calls.get() >= 2 }
    }

    @Test
    fun `repeated refreshes never run two scans at the same time`() = runBlocking {
        val gate = CountDownLatch(1)
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(emptyList(), 0, 0),
            gate = gate,
        )
        val repository = newRepository(discovery)
        collectInBackground(repository)

        awaitUntil("the first scan must start") { discovery.calls.get() == 1 }
        repository.refresh()
        repository.refresh()
        gate.countDown()

        awaitUntil("one more scan must run") { discovery.calls.get() >= 2 }
        assertEquals("scans must be serialised", 1, discovery.maxConcurrent.get())
    }

    @Test
    fun `only the newest override snapshot is scanned`() = runBlocking {
        val gate = CountDownLatch(1)
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Discovered(emptyList(), 0, 0),
            gate = gate,
        )
        val overrides = FakeOverrides()
        val repository = newRepository(discovery, overrides)
        collectInBackground(repository)

        awaitUntil("the first scan must start") { discovery.calls.get() == 1 }

        overrides.set(mapOf(packageA to UserGameOverrides(hidden = true)))
        overrides.set(mapOf(packageB to UserGameOverrides(added = true)))
        gate.countDown()

        awaitUntil("the newest snapshot must be scanned") {
            discovery.lastOverrides.keys == setOf(packageB)
        }
        assertEquals(setOf(packageB), discovery.lastOverrides.keys)
    }

    @Test
    fun `a discovery failure recovers after a refresh`() = runBlocking {
        val discovery = ControlledDiscovery(
            result = GameDiscoveryResult.Failed(GameDiscoveryFailure.QUERY_FAILED),
        )
        val repository = newRepository(discovery)
        val states = collectInBackground(repository)

        awaitUntil("the failure must be reported") {
            states.lastOrNull() is GameLibraryState.DiscoveryFailed
        }

        discovery.result = GameDiscoveryResult.Discovered(emptyList(), 2, 0)
        repository.refresh()

        awaitUntil("a later scan must recover") {
            states.lastOrNull()?.let { it is GameLibraryState.Content && it.excludedPackageCount == 2 } == true
        }
    }

    @Test
    fun `an override read failure recovers after the store returns`() = runBlocking {
        val overrides = FakeOverrides(failReads = true)
        val repository = newRepository(
            ControlledDiscovery(result = GameDiscoveryResult.Discovered(emptyList(), 0, 0)),
            overrides,
        )
        val states = collectInBackground(repository)

        awaitUntil("the storage failure must be reported") {
            states.lastOrNull() == GameLibraryState.OverridesFailed
        }

        overrides.failReads = false
        overrides.set(mapOf(packageA to UserGameOverrides(added = true)))
        // A failed read ends that pipeline run, so the next scan needs an explicit refresh.
        repository.refresh()

        awaitUntil("the library must recover") { states.lastOrNull() is GameLibraryState.Content }
    }

    private fun game(packageName: PackageName, label: String) =
        MapperDiscovery(listOf(snapshot(packageName, label)))
            .discover(emptyMap())
            .let { (it as GameDiscoveryResult.Discovered).games.single() }

    /** Runs the real mapper over fixed launcher snapshots; no Android classes are involved. */
    private class MapperDiscovery(
        private val snapshots: List<LauncherAppSnapshot>,
    ) : InstalledGameDiscovery {
        private val mapper = LauncherGameMapper(GameAllowlist.Empty)

        override fun discover(overrides: Map<PackageName, UserGameOverrides>): GameDiscoveryResult =
            mapper.map(snapshots, overrides)
    }

    /** In-memory override store. Writes are allowed, so tests can change decisions. */
    private class FakeOverrides(
        initial: Map<PackageName, UserGameOverrides> = emptyMap(),
        @Volatile var failReads: Boolean = false,
    ) : UserGameOverridesRepository {

        private val state = MutableStateFlow(initial)

        override val overrides: Flow<Map<PackageName, UserGameOverrides>>
            get() = if (failReads) flow { throw IOException("simulated read failure") } else state

        override suspend fun add(packageName: PackageName) = update(
            packageName,
            UserGameOverrides(added = true),
        )

        override suspend fun hide(packageName: PackageName) = update(
            packageName,
            UserGameOverrides(hidden = true),
        )

        override suspend fun remove(packageName: PackageName) {
            state.update { it - packageName }
        }

        override suspend fun clear() {
            state.value = emptyMap()
        }

        fun set(value: Map<PackageName, UserGameOverrides>) {
            state.value = value
        }

        private fun update(packageName: PackageName, value: UserGameOverrides) {
            state.update { it + (packageName to value) }
        }
    }

    /**
     * Discovery that counts calls, tracks overlap and can block. The counters are atomics because
     * `discover` runs on an IO thread while the test thread reads them.
     */
    private class ControlledDiscovery(
        @Volatile var result: GameDiscoveryResult = GameDiscoveryResult.Discovered(emptyList(), 0, 0),
        private val gate: CountDownLatch? = null,
        @Volatile private var failWith: Exception? = null,
    ) : InstalledGameDiscovery {

        val calls = AtomicInteger()
        val active = AtomicInteger()
        val maxConcurrent = AtomicInteger()

        @Volatile
        var lastOverrides: Map<PackageName, UserGameOverrides> = emptyMap()

        override fun discover(overrides: Map<PackageName, UserGameOverrides>): GameDiscoveryResult {
            val running = active.incrementAndGet()
            maxConcurrent.updateAndGet { maxOf(it, running) }
            calls.incrementAndGet()
            lastOverrides = overrides
            try {
                gate?.await(5, TimeUnit.SECONDS)
                failWith?.let { throw it }
                return result
            } finally {
                active.decrementAndGet()
            }
        }
    }
}
