package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionAccessType
import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionDescriptor
import com.arvex.gaming.core.domain.permission.PermissionEvidence
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionRequestFailure
import com.arvex.gaming.core.domain.permission.PermissionRequestMechanism
import com.arvex.gaming.core.domain.permission.PermissionRequestOutcome
import com.arvex.gaming.core.domain.permission.PermissionRequestPlan
import com.arvex.gaming.core.domain.permission.PermissionRequestUnavailableReason
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination
import com.arvex.gaming.core.domain.permission.PermissionSnapshot
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultPermissionManagerTest {

    private class FakeProvider : PermissionStatusProvider {
        val calls = mutableListOf<Set<PermissionId>>()
        var handler: suspend (Set<PermissionId>, Int) -> Map<PermissionId, PermissionStatus> =
            { ids, _ -> ids.associateWith { granted(it) } }

        override suspend fun read(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> {
            calls += ids
            return handler(ids, calls.size)
        }
    }

    private companion object {
        fun granted(id: PermissionId) = PermissionStatus(
            id = id,
            state = PermissionState.Granted,
            reason = PermissionReason.GrantedBySystem,
            evidence = PermissionEvidence("test", 7L),
        )

        fun notGranted(id: PermissionId) = PermissionStatus(
            id = id,
            state = PermissionState.NotGranted,
            reason = PermissionReason.NotGrantedBySystem,
            evidence = PermissionEvidence("test", 7L),
        )
    }

    private fun productionPlanner() = PermissionRequestPlanner(
        apiLevel = 37,
        declaredPermissions = emptySet(),
        settingsDestinationAvailable = { true },
    )

    private fun descriptor(
        id: PermissionId,
        accessType: PermissionAccessType = PermissionAccessType.APP_OPS,
        mechanism: PermissionRequestMechanism = PermissionRequestMechanism.APP_OPS_SETTINGS,
        manifest: String? = null,
    ) = PermissionDescriptor(
        id = id,
        definition = "test",
        accessType = accessType,
        purpose = "test",
        minimumApiLevel = 1,
        requiredManifestPermission = manifest,
        detectionSource = "test-source",
        requestMechanism = mechanism,
        requestEnabled = true,
        optional = true,
        knownLimitations = null,
    )

    private fun planner(
        descriptors: Map<PermissionId, PermissionDescriptor>,
        destinationAvailable: Boolean = true,
    ) = PermissionRequestPlanner(
        apiLevel = 37,
        declaredPermissions = setOf(PermissionCatalog.MANIFEST_POST_NOTIFICATIONS),
        settingsDestinationAvailable = { destinationAvailable },
        descriptorLookup = { id -> descriptors[id] ?: PermissionCatalog.descriptor(id) },
    )

    @Test
    fun `construction is lazy and initial snapshot is unknown`() = runTest {
        val provider = FakeProvider()
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        assertEquals(PermissionSnapshot.initial(), manager.snapshot.value)
        for (id in PermissionId.entries) {
            assertEquals(PermissionReason.NotYetChecked, manager.status(id).reason)
            assertNull(manager.status(id).evidence)
        }
        assertEquals(0, provider.calls.size)
    }

    @Test
    fun `targeted refresh reads only selected access and publishes to stateflow`() = runTest {
        val provider = FakeProvider()
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        val seen = mutableListOf<PermissionSnapshot>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            manager.snapshot.collect { seen += it }
        }
        runCurrent()

        val result = manager.refresh(PermissionId.USAGE_ACCESS)

        assertEquals(PermissionState.Granted, result.state)
        assertEquals(setOf(PermissionId.USAGE_ACCESS), provider.calls.single())
        assertEquals(PermissionState.Granted, manager.status(PermissionId.USAGE_ACCESS).state)
        assertEquals(PermissionReason.NotYetChecked, manager.status(PermissionId.APP_NOTIFICATIONS).reason)
        assertEquals(2, seen.size)
        job.cancel()
    }

    @Test
    fun `external revocation is seen on the next refresh without persistent grants`() = runTest {
        var grant = true
        val provider = FakeProvider().apply {
            handler = { ids, _ ->
                ids.associateWith { id ->
                    if (grant) granted(id) else notGranted(id)
                }
            }
        }
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        assertEquals(PermissionState.Granted, manager.refresh(PermissionId.DRAW_OVER_OTHER_APPS).state)

        grant = false
        val revoked = manager.refresh(PermissionId.DRAW_OVER_OTHER_APPS)
        assertEquals(PermissionState.NotGranted, revoked.state)
        assertEquals(2, provider.calls.size)
    }

    @Test
    fun `independent failures do not corrupt unrelated access states`() = runTest {
        val provider = FakeProvider().apply {
            handler = { ids, _ ->
                if (PermissionId.APP_NOTIFICATIONS in ids) {
                    throw IllegalStateException("failed")
                }
                ids.associateWith { granted(it) }
            }
        }
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        val result = manager.refresh(
            setOf(PermissionId.USAGE_ACCESS, PermissionId.APP_NOTIFICATIONS),
        )
        assertEquals(PermissionState.Granted, result.getValue(PermissionId.USAGE_ACCESS).state)
        val failed = result.getValue(PermissionId.APP_NOTIFICATIONS)
        assertEquals(PermissionState.Unknown, failed.state)
        assertEquals(PermissionReason.DetectionFailed, failed.reason)
        assertEquals(PermissionState.Granted, manager.status(PermissionId.USAGE_ACCESS).state)
    }

    @Test
    fun `cancellation propagates and leaves status retryable`() = runTest {
        val provider = FakeProvider().apply {
            handler = { _, _ -> throw CancellationException("cancelled") }
        }
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        val error = runCatching { manager.refresh(PermissionId.USAGE_ACCESS) }.exceptionOrNull()
        assertTrue(error is CancellationException)
        assertEquals(PermissionReason.NotYetChecked, manager.status(PermissionId.USAGE_ACCESS).reason)

        provider.handler = { ids, _ -> ids.associateWith { granted(it) } }
        assertEquals(
            PermissionState.Granted,
            manager.refresh(PermissionId.USAGE_ACCESS).state,
        )
    }

    @Test
    fun `concurrent lifecycle refreshes coalesce into one read and survive caller cancellation`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val provider = FakeProvider().apply {
                handler = { ids, _ ->
                    gate.await()
                    ids.associateWith { granted(it) }
                }
            }
            val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
            val first = backgroundScope.async {
                manager.refreshOnResume(setOf(PermissionId.USAGE_ACCESS))
            }
            val second = backgroundScope.async {
                manager.refreshOnResume(setOf(PermissionId.USAGE_ACCESS))
            }
            runCurrent()
            assertEquals(1, provider.calls.size)

            first.cancel()
            gate.complete(Unit)
            advanceUntilIdle()
            val error = runCatching { first.await() }.exceptionOrNull()
            assertTrue(error is CancellationException)
            val result = second.await()
            assertEquals(
                PermissionState.Granted,
                result.getValue(PermissionId.USAGE_ACCESS).state,
            )
            assertEquals(PermissionState.Granted, manager.status(PermissionId.USAGE_ACCESS).state)
            assertEquals(1, provider.calls.size)
        }

    @Test
    fun `later lifecycle resume reads live state again and detects an external change`() = runTest {
        var grantedNow = false
        val provider = FakeProvider().apply {
            handler = { ids, _ ->
                ids.associateWith { id ->
                    if (grantedNow) granted(id) else notGranted(id)
                }
            }
        }
        val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
        val first = manager.refreshOnResume(setOf(PermissionId.APP_NOTIFICATIONS))
        assertEquals(
            PermissionState.NotGranted,
            first.getValue(PermissionId.APP_NOTIFICATIONS).state,
        )

        grantedNow = true
        val second = manager.refreshOnResume(setOf(PermissionId.APP_NOTIFICATIONS))
        assertEquals(
            PermissionState.Granted,
            second.getValue(PermissionId.APP_NOTIFICATIONS).state,
        )
        assertEquals(PermissionState.Granted, manager.status(PermissionId.APP_NOTIFICATIONS).state)
        assertEquals(2, provider.calls.size)
    }

    @Test
    fun `older concurrent refresh result is rejected and never overwrites newer evidence`() =
        runTest {
            val gate1 = CompletableDeferred<Unit>()
            val gate2 = CompletableDeferred<Unit>()
            val provider = FakeProvider().apply {
                handler = { ids, call ->
                    when (call) {
                        1 -> {
                            gate1.await()
                            ids.associateWith { notGranted(it) }
                        }
                        else -> {
                            gate2.await()
                            ids.associateWith { granted(it) }
                        }
                    }
                }
            }
            val manager = DefaultPermissionManager(provider, backgroundScope, productionPlanner())
            val first = backgroundScope.async {
                manager.refresh(setOf(PermissionId.USAGE_ACCESS))
            }
            runCurrent()
            val second = backgroundScope.async {
                manager.refresh(setOf(PermissionId.USAGE_ACCESS))
            }
            runCurrent()
            assertEquals(2, provider.calls.size)

            gate2.complete(Unit)
            val secondResult = second.await()
            assertEquals(
                PermissionState.Granted,
                secondResult.getValue(PermissionId.USAGE_ACCESS).state,
            )
            assertEquals(PermissionState.Granted, manager.status(PermissionId.USAGE_ACCESS).state)

            gate1.complete(Unit)
            val stale = first.await().getValue(PermissionId.USAGE_ACCESS)
            assertEquals(PermissionState.Unknown, stale.state)
            assertEquals(PermissionReason.Invalidated, stale.reason)
            assertNull(stale.evidence)
            assertEquals(PermissionState.Granted, manager.status(PermissionId.USAGE_ACCESS).state)
        }

    @Test
    fun `no request is prepared or launched unless a caller asks`() = runTest {
        var descriptorLookups = 0
        val provider = FakeProvider()
        val planner = PermissionRequestPlanner(
            apiLevel = 37,
            declaredPermissions = emptySet(),
            settingsDestinationAvailable = { true },
            descriptorLookup = { id ->
                descriptorLookups++
                PermissionCatalog.descriptor(id)
            },
        )
        val manager = DefaultPermissionManager(provider, backgroundScope, planner)
        manager.refresh()
        assertEquals(0, descriptorLookups)

        manager.prepareRequest(PermissionId.USAGE_ACCESS)
        assertEquals(1, descriptorLookups)
    }

    @Test
    fun `prepare claims one request slot and complete re-reads actual state`() = runTest {
        val provider = FakeProvider().apply {
            handler = { ids, _ -> ids.associateWith { notGranted(it) } }
        }
        val descriptors = mapOf(
            PermissionId.POST_NOTIFICATIONS to descriptor(
                PermissionId.POST_NOTIFICATIONS,
                accessType = PermissionAccessType.RUNTIME_PERMISSION,
                mechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
                manifest = PermissionCatalog.MANIFEST_POST_NOTIFICATIONS,
            ),
        )
        val manager = DefaultPermissionManager(
            provider,
            backgroundScope,
            planner(descriptors),
        )
        val first = manager.prepareRequest(PermissionId.POST_NOTIFICATIONS)
        assertEquals(
            PermissionRequestPlan.RuntimePermissionRequest(PermissionCatalog.MANIFEST_POST_NOTIFICATIONS),
            first,
        )
        val second = manager.prepareRequest(PermissionId.APP_NOTIFICATIONS)
        assertEquals(
            PermissionRequestPlan.Unavailable(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestUnavailableReason.REQUEST_ALREADY_IN_FLIGHT,
            ),
            second,
        )
        // A granted result code is never trusted: the live read still says NotGranted.
        val fresh = manager.completeRequest(
            PermissionId.POST_NOTIFICATIONS,
            PermissionRequestOutcome.RuntimePermissionGranted,
        )
        assertEquals(PermissionState.NotGranted, fresh.state)
        assertEquals(PermissionReason.NotGrantedBySystem, fresh.reason)
        // The slot was released.
        assertEquals(
            first,
            manager.prepareRequest(PermissionId.POST_NOTIFICATIONS),
        )
    }

    @Test
    fun `reliable runtime denial is reported as denied while passive refresh stays not granted`() =
        runTest {
            val provider = FakeProvider().apply {
                handler = { ids, _ -> ids.associateWith { notGranted(it) } }
            }
            val descriptors = mapOf(
                PermissionId.POST_NOTIFICATIONS to descriptor(
                    PermissionId.POST_NOTIFICATIONS,
                    accessType = PermissionAccessType.RUNTIME_PERMISSION,
                    mechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
                    manifest = PermissionCatalog.MANIFEST_POST_NOTIFICATIONS,
                ),
            )
            val manager = DefaultPermissionManager(
                provider,
                backgroundScope,
                planner(descriptors),
            )
            manager.prepareRequest(PermissionId.POST_NOTIFICATIONS)
            val denied = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.RuntimePermissionDenied,
            )
            assertEquals(PermissionState.Denied, denied.state)
            assertEquals(PermissionReason.DeniedByUserRequest, denied.reason)
            assertEquals(PermissionState.Denied, manager.status(PermissionId.POST_NOTIFICATIONS).state)

            val afterRead = manager.refresh(PermissionId.POST_NOTIFICATIONS)
            assertEquals(PermissionState.NotGranted, afterRead.state)
            assertEquals(PermissionReason.NotGrantedBySystem, afterRead.reason)
        }

    @Test
    fun `return from settings refreshes actual authorization and cancel releases slot`() = runTest {
        var enabled = false
        val provider = FakeProvider().apply {
            handler = { ids, _ ->
                ids.associateWith { id ->
                    if (enabled) granted(id) else notGranted(id)
                }
            }
        }
        val descriptors = mapOf(
            PermissionId.APP_NOTIFICATIONS to descriptor(
                PermissionId.APP_NOTIFICATIONS,
                accessType = PermissionAccessType.APP_NOTIFICATION_SETTING,
                mechanism = PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS,
            ),
        )
        val manager = DefaultPermissionManager(
            provider,
            backgroundScope,
            planner(descriptors),
        )
        assertEquals(
            PermissionRequestPlan.OpenSettings(PermissionSettingsDestination.APP_NOTIFICATIONS),
            manager.prepareRequest(PermissionId.APP_NOTIFICATIONS),
        )
        enabled = true
        val status = manager.completeRequest(
            PermissionId.APP_NOTIFICATIONS,
            PermissionRequestOutcome.ReturnedFromSettings,
        )
        assertEquals(PermissionState.Granted, status.state)

        val descriptorsForBattery = descriptors + (
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION to descriptor(
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
                accessType = PermissionAccessType.BATTERY_OPTIMIZATION_EXEMPTION,
                mechanism = PermissionRequestMechanism.BATTERY_SETTINGS,
            )
            )
        val secondManager = DefaultPermissionManager(
            provider,
            backgroundScope,
            planner(descriptorsForBattery),
        )
        val cancelled = secondManager.prepareRequest(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION)
        assertTrue(cancelled is PermissionRequestPlan.OpenSettings)
        secondManager.cancelRequest(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION)
        assertEquals(
            cancelled,
            secondManager.prepareRequest(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION),
        )
    }

    private fun requestDescriptors(): Map<PermissionId, PermissionDescriptor> = mapOf(
        PermissionId.POST_NOTIFICATIONS to descriptor(
            PermissionId.POST_NOTIFICATIONS,
            accessType = PermissionAccessType.RUNTIME_PERMISSION,
            mechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
            manifest = PermissionCatalog.MANIFEST_POST_NOTIFICATIONS,
        ),
        PermissionId.APP_NOTIFICATIONS to descriptor(
            PermissionId.APP_NOTIFICATIONS,
            accessType = PermissionAccessType.APP_NOTIFICATION_SETTING,
            mechanism = PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS,
        ),
    )

    @Test
    fun `slot is released after cancellation settings failure runtime denial and read failure`() =
        runTest {
            var throwOnRead = false
            val provider = FakeProvider().apply {
                handler = { ids, _ ->
                    if (throwOnRead) throw IllegalStateException("read failed")
                    ids.associateWith { notGranted(it) }
                }
            }
            val manager = DefaultPermissionManager(
                provider,
                backgroundScope,
                planner(requestDescriptors()),
            )

            assertTrue(
                manager.prepareRequest(PermissionId.APP_NOTIFICATIONS) is
                    PermissionRequestPlan.OpenSettings,
            )
            val afterCancel = manager.completeRequest(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestOutcome.Cancelled,
            )
            assertEquals(PermissionState.NotGranted, afterCancel.state)
            assertTrue(
                manager.prepareRequest(PermissionId.APP_NOTIFICATIONS) is
                    PermissionRequestPlan.OpenSettings,
            )
            manager.cancelRequest(PermissionId.APP_NOTIFICATIONS)

            assertTrue(
                manager.prepareRequest(PermissionId.APP_NOTIFICATIONS) is
                    PermissionRequestPlan.OpenSettings,
            )
            val afterSettingsFailure = manager.completeRequest(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestOutcome.Failed(PermissionRequestFailure.SETTINGS_UNAVAILABLE),
            )
            assertEquals(PermissionState.NotGranted, afterSettingsFailure.state)
            assertEquals(
                PermissionState.NotGranted,
                manager.status(PermissionId.APP_NOTIFICATIONS).state,
            )

            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )
            val denied = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.RuntimePermissionDenied,
            )
            assertEquals(PermissionState.Denied, denied.state)
            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )

            throwOnRead = true
            val failedRead = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.Failed(PermissionRequestFailure.OTHER),
            )
            assertEquals(PermissionState.Unknown, failedRead.state)
            assertEquals(PermissionReason.DetectionFailed, failedRead.reason)
            throwOnRead = false
            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )
            manager.cancelRequest(PermissionId.POST_NOTIFICATIONS)
        }

    @Test
    fun `duplicate and stale completions never republish denial or release another slot`() =
        runTest {
            val provider = FakeProvider().apply {
                handler = { ids, _ -> ids.associateWith { notGranted(it) } }
            }
            val manager = DefaultPermissionManager(
                provider,
                backgroundScope,
                planner(requestDescriptors()),
            )
            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )
            val denied = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.RuntimePermissionDenied,
            )
            assertEquals(PermissionState.Denied, denied.state)

            // Duplicate completion after release only re-reads; it does not republish Denied.
            val duplicate = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.RuntimePermissionDenied,
            )
            assertEquals(PermissionState.NotGranted, duplicate.state)
            assertEquals(
                PermissionState.NotGranted,
                manager.status(PermissionId.POST_NOTIFICATIONS).state,
            )

            // An abandoned request releases its slot; a late denial result is stale.
            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )
            manager.cancelRequest(PermissionId.POST_NOTIFICATIONS)
            val late = manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.RuntimePermissionDenied,
            )
            assertEquals(PermissionState.NotGranted, late.state)

            // A completion for another id leaves the active request slot untouched.
            assertTrue(
                manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                    PermissionRequestPlan.RuntimePermissionRequest,
            )
            val other = manager.completeRequest(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestOutcome.Failed(PermissionRequestFailure.SETTINGS_UNAVAILABLE),
            )
            assertEquals(PermissionState.NotGranted, other.state)
            assertEquals(
                PermissionRequestPlan.Unavailable(
                    PermissionId.APP_NOTIFICATIONS,
                    PermissionRequestUnavailableReason.REQUEST_ALREADY_IN_FLIGHT,
                ),
                manager.prepareRequest(PermissionId.APP_NOTIFICATIONS),
            )
            manager.cancelRequest(PermissionId.POST_NOTIFICATIONS)
            assertTrue(
                manager.prepareRequest(PermissionId.APP_NOTIFICATIONS) is
                    PermissionRequestPlan.OpenSettings,
            )
            manager.cancelRequest(PermissionId.APP_NOTIFICATIONS)
        }

    @Test
    fun `cancelled completion re-read leaves the request slot released`() = runTest {
        var cancelled = false
        val provider = FakeProvider().apply {
            handler = { ids, _ ->
                if (cancelled) throw CancellationException("cancelled")
                ids.associateWith { notGranted(it) }
            }
        }
        val manager = DefaultPermissionManager(
            provider,
            backgroundScope,
            planner(requestDescriptors()),
        )
        assertTrue(
            manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                PermissionRequestPlan.RuntimePermissionRequest,
        )
        cancelled = true
        val error = runCatching {
            manager.completeRequest(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestOutcome.ReturnedFromSettings,
            )
        }.exceptionOrNull()
        assertTrue(error is CancellationException)
        cancelled = false
        assertTrue(
            manager.prepareRequest(PermissionId.POST_NOTIFICATIONS) is
                PermissionRequestPlan.RuntimePermissionRequest,
        )
        manager.cancelRequest(PermissionId.POST_NOTIFICATIONS)
    }
}
