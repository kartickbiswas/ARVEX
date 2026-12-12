package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.domain.GameLibraryRepository
import com.arvex.gaming.core.domain.GameLibraryState
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.domain.UserGameOverridesRepository
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Joins persisted user decisions and installed-game discovery into one library flow.
 *
 * **Reactive, latest wins.** Override snapshots are conflated: a scan that is still running finishes,
 * then the newest snapshot is scanned. Older snapshots are dropped, so a burst of changes costs one
 * extra scan, not one scan per change.
 *
 * **One scan at a time.** [scanLock] serialises the Android call. Cancellation cannot stop a binder
 * transaction that is already in progress, so the next scan waits for the old one to return instead
 * of running a second `PackageManager` query in parallel.
 *
 * **Refresh.** `refresh()` increments one request counter and restarts the pipeline with a fresh
 * override subscription, so a failed read can recover. Requests that arrive during a scan are
 * conflated, and the counter keeps its value while nobody observes the flow.
 *
 * **Ownership.** [scope] must live as long as the application; [AppContainer] creates it. The class
 * stores no `Context` and no UI reference. [discoveryDispatcher] keeps the scan off the main thread.
 */
class DefaultGameLibraryRepository(
    private val discovery: InstalledGameDiscovery,
    private val overridesRepository: UserGameOverridesRepository,
    scope: CoroutineScope,
    private val discoveryDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : GameLibraryRepository {

    private val refreshRequests = MutableStateFlow(0L)
    private val scanLock = Mutex()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val library: Flow<GameLibraryState> =
        refreshRequests
            .flatMapLatest { observeOverrides() }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = GameLibraryState.Loading,
            )

    override fun refresh() {
        refreshRequests.update { it + 1 }
    }

    /**
     * One pipeline run: current decisions, then a scan. A storage failure ends this run with
     * [GameLibraryState.OverridesFailed], so the flow never invents an empty override set.
     */
    private fun observeOverrides(): Flow<GameLibraryState> =
        overridesRepository.overrides
            .conflate()
            .map { overrides -> scan(overrides) }
            .catch { error ->
                // Cancellation is normal flow replacement, not a storage failure.
                if (error is CancellationException) throw error
                emit(GameLibraryState.OverridesFailed)
            }

    private suspend fun scan(
        overrides: Map<PackageName, UserGameOverrides>,
    ): GameLibraryState {
        val result = try {
            scanLock.withLock {
                withContext(discoveryDispatcher) { discovery.discover(overrides) }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            // A scan that throws is a failed scan. It must not look like an empty library.
            return GameLibraryState.DiscoveryFailed(GameDiscoveryFailure.QUERY_FAILED)
        }

        // A cancelled collector must not emit a result that is already obsolete.
        currentCoroutineContext().ensureActive()

        return when (result) {
            is GameDiscoveryResult.Discovered -> GameLibraryState.Content(
                games = result.games,
                excludedPackageCount = result.excludedPackageCount,
                invalidMetadataCount = result.invalidMetadataCount,
            )

            is GameDiscoveryResult.Failed -> GameLibraryState.DiscoveryFailed(result.reason)
        }
    }

    private companion object {
        /** Keeps the last state for a short screen transition without a new scan. */
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
