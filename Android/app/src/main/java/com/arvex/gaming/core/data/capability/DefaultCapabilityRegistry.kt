package com.arvex.gaming.core.data.capability

import com.arvex.gaming.core.domain.capability.CapabilityCachePolicy
import com.arvex.gaming.core.domain.capability.CapabilityCatalog
import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityDetector
import com.arvex.gaming.core.domain.capability.CapabilityEvidence
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityInvalidationScope
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilityRegistry
import com.arvex.gaming.core.domain.capability.CapabilitySnapshot
import com.arvex.gaming.core.domain.capability.CapabilityStatus
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Application-scoped capability registry with in-memory evidence caching.
 *
 * **Cache ownership:** the registry caches capability support evidence only. It never stores live
 * metric values; metrics stay in [com.arvex.gaming.core.domain.DevicePerformanceRepository]. The
 * underlying hardware facts stay owned by [com.arvex.gaming.core.domain.capability.DeviceInfoProvider].
 * When an affected capability is invalidated or refreshed, [CapabilityDetector.invalidate] forwards
 * that to the detector so stale hardware facts are dropped there too.
 *
 * **Caching:** descriptors with [CapabilityCachePolicy.STATIC] keep evidence until invalidated or
 * refreshed. Descriptors with [CapabilityCachePolicy.DYNAMIC] are detected fresh on every request.
 * A result whose support is [CapabilitySupport.Unknown] is never cached, so the next request retries.
 *
 * **Concurrency:** state changes use a short in-memory lock and never hold it across detection. One
 * shared coroutine per detection batch runs in [scope]; concurrent requests for the same capability
 * join that coroutine. Cancelling one caller cancels only its wait, not the shared work. A
 * per-capability version token rejects stale results after invalidation or a newer refresh.
 * CancellationException always propagates and is never published as Unsupported.
 *
 * **Invalidation:** [invalidate] immediately publishes Unknown/[CapabilityReason.NotYetChecked] for
 * the selected ids. A detection that was already running is not published or cached; its caller
 * receives Unknown/[CapabilityReason.Invalidated] with no evidence instead of a stale result. The
 * next detect request retries with a bounded single attempt.
 */
class DefaultCapabilityRegistry(
    private val detector: CapabilityDetector,
    private val scope: CoroutineScope,
    private val monotonicMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) : CapabilityRegistry {

    private val lock = Any()
    private val snapshotFlow = MutableStateFlow(CapabilitySnapshot.initial())
    private val versions = mutableMapOf<CapabilityId, Long>()
    private val cachedStatic = mutableSetOf<CapabilityId>()
    private val inFlight = mutableMapOf<CapabilityId, InFlight>()
    private var tokenCounter = 0L

    override val snapshot: StateFlow<CapabilitySnapshot> = snapshotFlow.asStateFlow()

    override fun status(id: CapabilityId): CapabilityStatus = snapshotFlow.value.status(id)

    override suspend fun detect(id: CapabilityId): CapabilityStatus =
        detect(setOf(id)).getValue(id)

    override suspend fun detect(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityStatus> {
        if (ids.isEmpty()) return emptyMap()
        var started: Deferred<Map<CapabilityId, CapabilityStatus>>? = null
        var joined: List<Deferred<Map<CapabilityId, CapabilityStatus>>> = emptyList()
        val immediate = mutableMapOf<CapabilityId, CapabilityStatus>()
        synchronized(lock) {
            val current = snapshotFlow.value
            val toStart = mutableSetOf<CapabilityId>()
            val toJoin = mutableSetOf<CapabilityId>()
            for (id in ids) {
                if (inFlight.containsKey(id)) {
                    toJoin += id
                } else if (id in cachedStatic) {
                    immediate[id] = current.status(id)
                } else {
                    toStart += id
                }
            }
            if (toStart.isNotEmpty()) {
                started = createBatchLocked(toStart, forceRefresh = false)
            }
            joined = toJoin.mapNotNull { inFlight[it]?.deferred }.distinct()
        }

        val result = immediate.toMutableMap()
        val startedDeferred = started
        if (startedDeferred != null) {
            startedDeferred.start()
            result.putAll(startedDeferred.await())
        }
        for (deferred in joined) {
            val map = deferred.await()
            for (id in ids) {
                if (map.containsKey(id)) result[id] = map.getValue(id)
            }
        }
        return result
    }

    override suspend fun refresh(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityStatus> {
        if (ids.isEmpty()) return emptyMap()
        detector.invalidate(ids)
        var deferred: Deferred<Map<CapabilityId, CapabilityStatus>>? = null
        synchronized(lock) {
            deferred = createBatchLocked(ids, forceRefresh = true)
        }
        val batch = deferred ?: error("Refresh batch was not created")
        batch.start()
        return batch.await()
    }

    override fun invalidate(ids: Set<CapabilityId>) {
        if (ids.isEmpty()) return
        detector.invalidate(ids)
        synchronized(lock) {
            val statuses = snapshotFlow.value.statuses.toMutableMap()
            for (id in ids) {
                versions[id] = (versions[id] ?: 0L) + 1L
                cachedStatic.remove(id)
                inFlight.remove(id)
                statuses[id] = CapabilityStatus.notChecked(id)
            }
            snapshotFlow.value = CapabilitySnapshot(statuses.toMap())
        }
    }

    override fun invalidateScope(scope: CapabilityInvalidationScope) {
        val ids = CapabilityId.entries
            .filter { scope in CapabilityCatalog.descriptor(it).invalidationScopes }
            .toSet()
        invalidate(ids)
    }

    override suspend fun retryUnknown(
        ids: Set<CapabilityId>,
    ): Map<CapabilityId, CapabilityStatus> {
        if (ids.isEmpty()) return emptyMap()
        val current = snapshotFlow.value
        val unknown = ids.filter { current.status(it).support is CapabilitySupport.Unknown }.toSet()
        val detected = if (unknown.isEmpty()) emptyMap() else detect(unknown)
        val latest = snapshotFlow.value
        return ids.associateWith { id -> detected[id] ?: latest.status(id) }
    }

    /** Must be called while holding [lock]. */
    private fun createBatchLocked(
        ids: Set<CapabilityId>,
        forceRefresh: Boolean,
    ): Deferred<Map<CapabilityId, CapabilityStatus>> {
        val token = ++tokenCounter
        val startVersions = mutableMapOf<CapabilityId, Long>()
        for (id in ids) {
            if (forceRefresh) {
                val next = (versions[id] ?: 0L) + 1L
                versions[id] = next
                cachedStatic.remove(id)
                startVersions[id] = next
            } else {
                startVersions[id] = versions[id] ?: 0L
            }
        }
        val batch = ids.toSet()
        val capturedVersions = startVersions.toMap()
        val deferred = scope.async(start = CoroutineStart.LAZY) {
            runDetection(token, batch, capturedVersions)
        }
        for (id in batch) {
            inFlight[id] = InFlight(token, deferred)
        }
        deferred.invokeOnCompletion {
            synchronized(lock) { removeInFlightLocked(token) }
        }
        return deferred
    }

    private suspend fun runDetection(
        token: Long,
        ids: Set<CapabilityId>,
        startVersions: Map<CapabilityId, Long>,
    ): Map<CapabilityId, CapabilityStatus> {
        val observedAt = monotonicMillis()
        val detections: Map<CapabilityId, CapabilityDetection> = try {
            detector.detect(ids)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            ids.associateWith {
                CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.DetectionFailed)
            }
        }

        val statuses = ids.associateWith { id ->
            val detection = detections[id]
                ?: CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.DetectionFailed)
            CapabilityStatus(
                id = id,
                support = detection.support,
                reason = detection.reason,
                evidence = CapabilityEvidence(
                    source = CapabilityCatalog.descriptor(id).detectionSource,
                    observedAtMonotonicMillis = observedAt,
                ),
            )
        }

        val accepted = mutableSetOf<CapabilityId>()
        synchronized(lock) {
            val statusesMap = snapshotFlow.value.statuses.toMutableMap()
            for ((id, status) in statuses) {
                if ((versions[id] ?: 0L) != startVersions[id]) continue
                accepted += id
                statusesMap[id] = status
                val descriptor = CapabilityCatalog.descriptor(id)
                if (descriptor.cachePolicy == CapabilityCachePolicy.STATIC &&
                    status.support !is CapabilitySupport.Unknown
                ) {
                    cachedStatic.add(id)
                }
            }
            snapshotFlow.value = CapabilitySnapshot(statusesMap.toMap())
            removeInFlightLocked(token)
        }
        return ids.associateWith { id ->
            if (id in accepted) statuses.getValue(id) else CapabilityStatus.invalidated(id)
        }
    }

    /** Must be called while holding [lock]. */
    private fun removeInFlightLocked(token: Long) {
        val iterator = inFlight.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.token == token) iterator.remove()
        }
    }

    private data class InFlight(
        val token: Long,
        val deferred: Deferred<Map<CapabilityId, CapabilityStatus>>,
    )
}
