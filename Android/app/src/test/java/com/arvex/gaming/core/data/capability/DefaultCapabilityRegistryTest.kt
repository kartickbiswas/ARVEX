package com.arvex.gaming.core.data.capability

import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityDetector
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityInvalidationScope
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilitySnapshot
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultCapabilityRegistryTest {

    private class FakeDetector : CapabilityDetector {
        val calls = mutableListOf<Set<CapabilityId>>()
        val invalidated = mutableListOf<Set<CapabilityId>>()
        var handler: suspend (Set<CapabilityId>, Int) -> Map<CapabilityId, CapabilityDetection> =
            { ids, _ ->
                ids.associateWith {
                    CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)
                }
            }

        override suspend fun detect(
            ids: Set<CapabilityId>,
        ): Map<CapabilityId, CapabilityDetection> {
            calls += ids
            return handler(ids, calls.size)
        }

        override fun invalidate(ids: Set<CapabilityId>) {
            invalidated += ids
        }
    }

    private fun supported(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityDetection> =
        ids.associateWith {
            CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)
        }

    @Test
    fun initial_snapshot_is_unknown_and_construction_starts_no_detection() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val snapshot = registry.snapshot.value
        for (id in CapabilityId.entries) {
            assertEquals(CapabilitySupport.Unknown, snapshot.status(id).support)
            assertEquals(CapabilityReason.NotYetChecked, snapshot.status(id).reason)
        }
        assertEquals(CapabilitySnapshot.initial(), snapshot)
        assertEquals(0, detector.calls.size)
        assertEquals(snapshot, registry.snapshot.value)
    }

    @Test
    fun detect_success_publishes_evidence_and_reuses_cached_static_evidence() = runTest {
        val detector = FakeDetector()
        var now = 5L
        val registry = DefaultCapabilityRegistry(detector, backgroundScope) { now }
        val first = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Available, first.support)
        assertEquals(CapabilityReason.SupportedByEvidence, first.reason)
        assertEquals(5L, first.evidence?.observedAtMonotonicMillis)
        assertEquals(
            "ActivityManager.MemoryInfo via DeviceInfoProvider.memory.totalRamBytes",
            first.evidence?.source,
        )
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)

        now = 9L
        val second = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(1, detector.calls.size)
        assertEquals(5L, second.evidence?.observedAtMonotonicMillis)
    }

    @Test
    fun confirmed_unsupported_is_published_and_cached() = runTest {
        val detector = FakeDetector().apply {
            handler = { ids, _ ->
                ids.associateWith {
                    CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
                }
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val status = registry.detect(CapabilityId.AMBIENT_TEMPERATURE_SENSOR)
        assertEquals(CapabilitySupport.Unsupported, status.support)
        assertEquals(CapabilityReason.NotSupportedByDevice, status.reason)
        registry.detect(CapabilityId.AMBIENT_TEMPERATURE_SENSOR)
        assertEquals(1, detector.calls.size)
    }

    @Test
    fun unknown_detection_failure_is_not_cached_and_recovers_on_retry() = runTest {
        val detector = FakeDetector()
        var attempt = 0
        detector.handler = { ids, _ ->
            attempt += 1
            if (attempt == 1) {
                ids.associateWith {
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.DetectionFailed)
                }
            } else {
                supported(ids)
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val first = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, first.support)
        assertEquals(CapabilityReason.DetectionFailed, first.reason)
        assertEquals(
            CapabilityReason.DetectionFailed,
            registry.status(CapabilityId.SYSTEM_MEMORY).reason,
        )

        val second = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Available, second.support)
        assertEquals(2, detector.calls.size)
    }

    @Test
    fun retry_unknown_only_rechecks_unknown_capabilities() = runTest {
        val detector = FakeDetector()
        val attempts = mutableMapOf<CapabilityId, Int>()
        detector.handler = { ids, _ ->
            ids.associateWith { id ->
                val attempt = (attempts[id] ?: 0) + 1
                attempts[id] = attempt
                if (id == CapabilityId.GYROSCOPE && attempt == 1) {
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.SystemServiceUnavailable)
                } else {
                    CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)
                }
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        registry.detect(CapabilityId.GYROSCOPE)
        assertEquals(2, detector.calls.size)

        val result = registry.retryUnknown(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.GYROSCOPE),
        )
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.GYROSCOPE).support)
        assertEquals(3, detector.calls.size)
        assertEquals(setOf(CapabilityId.GYROSCOPE), detector.calls.last())
    }

    @Test
    fun dynamic_capability_is_detected_fresh_on_every_request() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION)
        registry.detect(CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION)
        assertEquals(2, detector.calls.size)
    }

    @Test
    fun logical_processors_are_detected_fresh_on_every_request() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.LOGICAL_PROCESSORS)
        registry.detect(CapabilityId.LOGICAL_PROCESSORS)
        assertEquals(2, detector.calls.size)
    }

    @Test
    fun battery_temperature_and_thermal_failure_are_not_cached_and_retry() = runTest {
        val detector = FakeDetector()
        var calls = 0
        detector.handler = { ids, _ ->
            calls += 1
            ids.associateWith {
                if (calls <= 2) {
                    CapabilityDetection(CapabilitySupport.Unknown, CapabilityReason.InsufficientEvidence)
                } else {
                    CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)
                }
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        assertEquals(
            CapabilitySupport.Unknown,
            registry.detect(CapabilityId.BATTERY_TEMPERATURE_READING).support,
        )
        assertEquals(
            CapabilitySupport.Unknown,
            registry.detect(CapabilityId.BATTERY_TEMPERATURE_READING).support,
        )
        assertEquals(
            CapabilitySupport.Available,
            registry.detect(CapabilityId.BATTERY_TEMPERATURE_READING).support,
        )
        assertEquals(3, detector.calls.size)
    }

    @Test
    fun related_capabilities_requested_together_share_one_detector_call() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val ids = setOf(
            CapabilityId.DISPLAY_MODE_ENUMERATION,
            CapabilityId.SUPPORTED_DISPLAY_RESOLUTIONS,
            CapabilityId.SUPPORTED_REFRESH_RATES,
            CapabilityId.ACTIVE_DISPLAY_MODE_INFORMATION,
        )
        val result = registry.detect(ids)
        assertEquals(ids, result.keys)
        assertEquals(1, detector.calls.size)
        assertEquals(ids, detector.calls.single())
    }

    @Test
    fun mixed_detect_uses_cache_and_detects_only_missing_ids() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        val result = registry.detect(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.BATTERY_INFORMATION),
        )
        assertEquals(2, result.size)
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, result.getValue(CapabilityId.BATTERY_INFORMATION).support)
        assertEquals(2, detector.calls.size)
        assertEquals(setOf(CapabilityId.BATTERY_INFORMATION), detector.calls.last())
    }

    @Test
    fun targeted_refresh_re_detects_only_selected_and_invalidates_provider_evidence() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.APP_VOLUME_STORAGE))
        assertEquals(1, detector.calls.size)

        detector.handler = { ids, _ ->
            ids.associateWith {
                CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
            }
        }
        val result = registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY))
        assertEquals(setOf(CapabilityId.SYSTEM_MEMORY), result.keys)
        assertEquals(CapabilitySupport.Unsupported, registry.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.APP_VOLUME_STORAGE).support)
        assertTrue(detector.invalidated.any { it == setOf(CapabilityId.SYSTEM_MEMORY) })
        assertEquals(2, detector.calls.size)
        assertEquals(setOf(CapabilityId.SYSTEM_MEMORY), detector.calls.last())
    }

    @Test
    fun targeted_invalidation_publishes_unknown_and_keeps_other_capabilities() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.APP_VOLUME_STORAGE))
        val before = registry.snapshot.value

        registry.invalidate(setOf(CapabilityId.SYSTEM_MEMORY))
        val after = registry.snapshot.value
        assertEquals(CapabilitySupport.Unknown, after.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilityReason.NotYetChecked, after.status(CapabilityId.SYSTEM_MEMORY).reason)
        assertEquals(CapabilitySupport.Available, after.status(CapabilityId.APP_VOLUME_STORAGE).support)
        // The earlier immutable snapshot does not change.
        assertEquals(CapabilitySupport.Available, before.status(CapabilityId.SYSTEM_MEMORY).support)

        registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(2, detector.calls.size)
        registry.detect(CapabilityId.APP_VOLUME_STORAGE)
        assertEquals(2, detector.calls.size)
    }

    @Test
    fun invalidate_scope_only_affects_capabilities_with_that_scope() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(
            setOf(CapabilityId.SYSTEM_MEMORY, CapabilityId.DISPLAY_MODE_ENUMERATION),
        )
        registry.invalidateScope(CapabilityInvalidationScope.DISPLAY_CONFIGURATION)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(
            CapabilityReason.NotYetChecked,
            registry.status(CapabilityId.DISPLAY_MODE_ENUMERATION).reason,
        )
    }

    @Test
    fun concurrent_requests_for_same_capability_deduplicate_detection() = runTest {
        val gate = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, _ ->
            gate.await()
            supported(ids)
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val jobs = (1..8).map {
            backgroundScope.async { registry.detect(CapabilityId.GPU_VENDOR_AND_RENDERER) }
        }
        runCurrent()
        assertEquals(1, detector.calls.size)
        gate.complete(Unit)
        advanceUntilIdle()
        val results = jobs.awaitAll()
        for (result in results) {
            assertEquals(CapabilitySupport.Available, result.support)
        }
        assertEquals(1, detector.calls.size)
    }

    @Test
    fun independent_capability_detections_do_not_block_one_another() = runTest {
        val slowGate = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, _ ->
            if (CapabilityId.BATTERY_INFORMATION in ids) slowGate.await()
            supported(ids)
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val slow = backgroundScope.async { registry.detect(CapabilityId.BATTERY_INFORMATION) }
        runCurrent()
        val fast = registry.detect(CapabilityId.ACCELEROMETER)
        assertEquals(CapabilitySupport.Available, fast.support)
        assertFalse(slow.isCompleted)
        slowGate.complete(Unit)
        advanceUntilIdle()
        assertEquals(CapabilitySupport.Available, slow.await().support)
    }

    @Test
    fun concurrent_detections_preserve_unrelated_snapshot_states() = runTest {
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, _ ->
            if (CapabilityId.BATTERY_INFORMATION in ids) gateA.await()
            if (CapabilityId.THERMAL_STATUS_API in ids) gateB.await()
            supported(ids)
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        val a = backgroundScope.async { registry.detect(CapabilityId.BATTERY_INFORMATION) }
        val b = backgroundScope.async { registry.detect(CapabilityId.THERMAL_STATUS_API) }
        runCurrent()
        gateA.complete(Unit)
        advanceUntilIdle()
        gateB.complete(Unit)
        advanceUntilIdle()
        a.await()
        b.await()
        val snapshot = registry.snapshot.value
        assertEquals(CapabilitySupport.Available, snapshot.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilitySupport.Available, snapshot.status(CapabilityId.BATTERY_INFORMATION).support)
        assertEquals(CapabilitySupport.Available, snapshot.status(CapabilityId.THERMAL_STATUS_API).support)
    }

    @Test
    fun invalidation_during_detection_returns_invalidated_and_prevents_publication() = runTest {
        val gate = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, _ ->
            gate.await()
            supported(ids)
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val job = backgroundScope.async { registry.detect(CapabilityId.SYSTEM_MEMORY) }
        runCurrent()
        registry.invalidate(setOf(CapabilityId.SYSTEM_MEMORY))
        gate.complete(Unit)
        advanceUntilIdle()
        val result = job.await()
        assertEquals(CapabilitySupport.Unknown, result.support)
        assertEquals(CapabilityReason.Invalidated, result.reason)
        assertNull(result.evidence)
        val snapshot = registry.snapshot.value
        assertEquals(CapabilitySupport.Unknown, snapshot.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(CapabilityReason.NotYetChecked, snapshot.status(CapabilityId.SYSTEM_MEMORY).reason)

        registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(2, detector.calls.size)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
    }

    @Test
    fun older_concurrent_refresh_result_is_not_published_and_returns_invalidated() = runTest {
        val gate1 = CompletableDeferred<Unit>()
        val gate2 = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, call ->
            when (call) {
                1 -> {
                    gate1.await()
                    ids.associateWith {
                        CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
                    }
                }
                else -> {
                    gate2.await()
                    supported(ids)
                }
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val first = backgroundScope.async { registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY)) }
        runCurrent()
        val second = backgroundScope.async { registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY)) }
        runCurrent()
        assertEquals(2, detector.calls.size)

        gate2.complete(Unit)
        val secondResult = second.await()
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(
            CapabilitySupport.Available,
            secondResult.getValue(CapabilityId.SYSTEM_MEMORY).support,
        )

        gate1.complete(Unit)
        val firstResult = first.await()
        val stale = firstResult.getValue(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, stale.support)
        assertEquals(CapabilityReason.Invalidated, stale.reason)
        assertNull(stale.evidence)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
    }

    @Test
    fun refresh_during_detection_supersedes_stale_detect_result() = runTest {
        val detectGate = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, call ->
            if (call == 1) {
                detectGate.await()
                ids.associateWith {
                    CapabilityDetection(CapabilitySupport.Unsupported, CapabilityReason.NotSupportedByDevice)
                }
            } else {
                supported(ids)
            }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val stale = backgroundScope.async { registry.detect(CapabilityId.SYSTEM_MEMORY) }
        runCurrent()
        val refreshed = registry.refresh(setOf(CapabilityId.SYSTEM_MEMORY))
        assertEquals(CapabilitySupport.Available, refreshed.getValue(CapabilityId.SYSTEM_MEMORY).support)
        detectGate.complete(Unit)
        advanceUntilIdle()
        val staleResult = stale.await()
        assertEquals(CapabilitySupport.Unknown, staleResult.support)
        assertEquals(CapabilityReason.Invalidated, staleResult.reason)
        assertNull(staleResult.evidence)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
    }

    @Test
    fun detect_after_invalidation_retries_once_without_unbounded_loop() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        registry.invalidate(setOf(CapabilityId.SYSTEM_MEMORY))
        registry.invalidate(setOf(CapabilityId.SYSTEM_MEMORY))
        assertEquals(CapabilitySupport.Unknown, registry.status(CapabilityId.SYSTEM_MEMORY).support)
        val callsBefore = detector.calls.size
        val result = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Available, result.support)
        assertEquals(callsBefore + 1, detector.calls.size)
    }

    @Test
    fun detector_cancellation_propagates_and_is_not_published_as_unsupported() = runTest {
        val detector = FakeDetector()
        detector.handler = { _, _ -> throw CancellationException("cancelled") }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val error = runCatching { registry.detect(CapabilityId.SYSTEM_MEMORY) }.exceptionOrNull()
        assertTrue(error is CancellationException)
        val status = registry.snapshot.value.status(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, status.support)
        assertEquals(CapabilityReason.NotYetChecked, status.reason)

        detector.handler = { ids, _ -> supported(ids) }
        assertEquals(CapabilitySupport.Available, registry.detect(CapabilityId.SYSTEM_MEMORY).support)
    }

    @Test
    fun cancelling_one_caller_does_not_corrupt_shared_detection() = runTest {
        val gate = CompletableDeferred<Unit>()
        val detector = FakeDetector()
        detector.handler = { ids, _ ->
            gate.await()
            supported(ids)
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val first = backgroundScope.async { registry.detect(CapabilityId.SYSTEM_MEMORY) }
        val second = backgroundScope.async { registry.detect(CapabilityId.SYSTEM_MEMORY) }
        runCurrent()
        assertEquals(1, detector.calls.size)

        first.cancel()
        gate.complete(Unit)
        advanceUntilIdle()
        val error = runCatching { first.await() }.exceptionOrNull()
        assertTrue(error is CancellationException)
        val result = second.await()
        assertEquals(CapabilitySupport.Available, result.support)
        assertEquals(CapabilitySupport.Available, registry.status(CapabilityId.SYSTEM_MEMORY).support)
        assertEquals(1, detector.calls.size)
    }

    @Test
    fun stateflow_publishes_initial_and_updated_snapshots() = runTest {
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val seen = mutableListOf<CapabilitySnapshot>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            registry.snapshot.collect { seen += it }
        }
        runCurrent()
        registry.detect(CapabilityId.SYSTEM_MEMORY)
        advanceUntilIdle()
        assertEquals(2, seen.size)
        assertEquals(
            CapabilityReason.NotYetChecked,
            seen.first().status(CapabilityId.SYSTEM_MEMORY).reason,
        )
        assertEquals(
            CapabilitySupport.Available,
            seen.last().status(CapabilityId.SYSTEM_MEMORY).support,
        )
        job.cancel()
    }

    @Test
    fun detector_exception_becomes_unknown_detection_failed_and_stays_retryable() = runTest {
        val detector = FakeDetector()
        detector.handler = { _, _ -> throw IllegalStateException("boom") }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val result = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, result.support)
        assertEquals(CapabilityReason.DetectionFailed, result.reason)

        detector.handler = { ids, _ -> supported(ids) }
        assertEquals(CapabilitySupport.Available, registry.detect(CapabilityId.SYSTEM_MEMORY).support)
    }

    @Test
    fun missing_detector_result_becomes_unknown_detection_failed() = runTest {
        val detector = FakeDetector().apply {
            handler = { _, _ -> emptyMap() }
        }
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)
        val result = registry.detect(CapabilityId.SYSTEM_MEMORY)
        assertEquals(CapabilitySupport.Unknown, result.support)
        assertEquals(CapabilityReason.DetectionFailed, result.reason)
    }
}
