package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionAccessType
import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionEvidence
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionManager
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionRequestOutcome
import com.arvex.gaming.core.domain.permission.PermissionRequestPlan
import com.arvex.gaming.core.domain.permission.PermissionRequestUnavailableReason
import com.arvex.gaming.core.domain.permission.PermissionSnapshot
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application-scoped permission manager with live reads and no persisted authorization.
 *
 * **No cache:** granted or denied state is never persisted or trusted across requests; every
 * refresh reads the platform provider again.
 *
 * **Concurrency:** state changes use a short in-memory lock that is never held across a read.
 * Each read runs in [scope] as a per-access coroutine. Explicit [refresh] supersedes an older
 * in-flight read with a newer version token, so an old result is never published (its caller gets
 * Unknown/Invalidated with no evidence). [refreshOnResume] joins an existing in-flight read for
 * the same access, coalescing duplicate lifecycle resumes. Cancelling a caller cancels only that
 * caller's wait, never the shared read; a provider cancellation propagates and publishes nothing.
 *
 * **Failures:** each access is read and published independently. A missing or failed result
 * becomes Unknown/DetectionFailed for that access only and stays refreshable.
 *
 * **Requests:** [prepareRequest] plans from current status and claims one request slot for an
 * executable plan, preventing overlapping runtime requests or duplicate settings launches. It
 * never launches anything. [completeRequest] releases the slot and always re-reads live state.
 */
class DefaultPermissionManager(
    private val provider: PermissionStatusProvider,
    private val scope: CoroutineScope,
    private val planner: PermissionRequestPlanner,
    private val monotonicMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) : PermissionManager {

    private val lock = Any()
    private val snapshotFlow = MutableStateFlow(PermissionSnapshot.initial())
    private val versions = mutableMapOf<PermissionId, Long>()
    private val inFlight = mutableMapOf<PermissionId, InFlight>()
    private var tokenCounter = 0L
    private var activeRequest: PermissionId? = null

    override val snapshot: StateFlow<PermissionSnapshot> = snapshotFlow.asStateFlow()

    override fun status(id: PermissionId): PermissionStatus = snapshotFlow.value.status(id)

    override suspend fun refresh(id: PermissionId): PermissionStatus =
        refresh(setOf(id)).getValue(id)

    override suspend fun refresh(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> {
        if (ids.isEmpty()) return emptyMap()
        val starts = mutableListOf<Pair<PermissionId, Deferred<PermissionStatus>>>()
        synchronized(lock) {
            for (id in ids) {
                starts += id to createReadLocked(id)
            }
        }
        val results = mutableMapOf<PermissionId, PermissionStatus>()
        for ((id, deferred) in starts) {
            deferred.start()
            results[id] = deferred.await()
        }
        return results
    }

    override suspend fun refreshOnResume(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> {
        if (ids.isEmpty()) return emptyMap()
        val reads = mutableListOf<Pair<PermissionId, Deferred<PermissionStatus>>>()
        synchronized(lock) {
            for (id in ids) {
                val existing = inFlight[id]
                reads += id to (existing?.deferred ?: createReadLocked(id))
            }
        }
        val results = mutableMapOf<PermissionId, PermissionStatus>()
        for ((id, deferred) in reads) {
            deferred.start()
            results[id] = deferred.await()
        }
        return results
    }

    override fun prepareRequest(id: PermissionId): PermissionRequestPlan = synchronized(lock) {
        if (activeRequest != null) {
            return PermissionRequestPlan.Unavailable(
                id,
                PermissionRequestUnavailableReason.REQUEST_ALREADY_IN_FLIGHT,
            )
        }
        val plan = planner.plan(id, snapshotFlow.value.status(id))
        if (plan is PermissionRequestPlan.RuntimePermissionRequest ||
            plan is PermissionRequestPlan.OpenSettings
        ) {
            activeRequest = id
        }
        plan
    }

    override suspend fun completeRequest(
        id: PermissionId,
        outcome: PermissionRequestOutcome,
    ): PermissionStatus {
        val wasActive = synchronized(lock) {
            if (activeRequest == id) {
                activeRequest = null
                true
            } else {
                false
            }
        }
        val fresh = refresh(id)
        // A duplicate or stale completion for a request that no longer owns the slot only
        // re-reads live state. It never releases another request's slot and never publishes
        // denial evidence from an old result.
        if (!wasActive) return fresh
        val descriptor = PermissionCatalog.descriptor(id)
        val canReportDenial = outcome is PermissionRequestOutcome.RuntimePermissionDenied &&
            descriptor.accessType == PermissionAccessType.RUNTIME_PERMISSION &&
            fresh.state is PermissionState.NotGranted &&
            fresh.reason != PermissionReason.Invalidated
        if (!canReportDenial) return fresh

        val denied = PermissionStatus(
            id = id,
            state = PermissionState.Denied,
            reason = PermissionReason.DeniedByUserRequest,
            evidence = PermissionEvidence(
                source = "${descriptor.detectionSource} + runtime permission request result",
                observedAtMonotonicMillis = monotonicMillis(),
            ),
        )
        synchronized(lock) {
            if (snapshotFlow.value.status(id) == fresh) {
                publishLocked(denied)
            } else {
                return snapshotFlow.value.status(id)
            }
        }
        return denied
    }

    override fun cancelRequest(id: PermissionId) {
        synchronized(lock) {
            if (activeRequest == id) activeRequest = null
        }
    }

    /** Must be called while holding [lock]. Starts a fresh read and supersedes an older one. */
    private fun createReadLocked(id: PermissionId): Deferred<PermissionStatus> {
        val token = ++tokenCounter
        val version = (versions[id] ?: 0L) + 1L
        versions[id] = version
        val observedAt = monotonicMillis()
        val deferred = scope.async(start = CoroutineStart.LAZY) {
            runRead(token, id, version, observedAt)
        }
        inFlight[id] = InFlight(token, deferred)
        deferred.invokeOnCompletion {
            synchronized(lock) {
                if (inFlight[id]?.token == token && versions[id] == version) {
                    inFlight.remove(id)
                } else if (inFlight[id]?.token == token) {
                    inFlight.remove(id)
                }
            }
        }
        return deferred
    }

    private suspend fun runRead(
        token: Long,
        id: PermissionId,
        version: Long,
        observedAt: Long,
    ): PermissionStatus {
        val status: PermissionStatus = try {
            val read = provider.read(setOf(id))[id]
            read ?: failedStatus(id, observedAt)
        } catch (cancellation: CancellationException) {
            removeInFlight(token, id)
            throw cancellation
        } catch (_: Exception) {
            failedStatus(id, observedAt)
        }
        synchronized(lock) {
            if (versions[id] != version) {
                return PermissionStatus.invalidated(id)
            }
            publishLocked(status)
            if (inFlight[id]?.token == token) inFlight.remove(id)
        }
        return status
    }

    private fun failedStatus(id: PermissionId, observedAt: Long): PermissionStatus =
        PermissionStatus(
            id = id,
            state = PermissionState.Unknown,
            reason = PermissionReason.DetectionFailed,
            evidence = PermissionEvidence(
                source = PermissionCatalog.descriptor(id).detectionSource,
                observedAtMonotonicMillis = observedAt,
            ),
        )

    private fun publishLocked(status: PermissionStatus) {
        val statuses = snapshotFlow.value.statuses.toMutableMap()
        statuses[status.id] = status
        snapshotFlow.value = PermissionSnapshot(statuses.toMap())
    }

    private fun removeInFlight(token: Long, id: PermissionId) {
        synchronized(lock) {
            if (inFlight[id]?.token == token) inFlight.remove(id)
        }
    }

    private data class InFlight(
        val token: Long,
        val deferred: Deferred<PermissionStatus>,
    )
}
