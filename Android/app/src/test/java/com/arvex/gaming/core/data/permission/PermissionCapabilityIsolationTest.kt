package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.data.capability.AndroidCapabilityDetector
import com.arvex.gaming.core.data.capability.DefaultCapabilityRegistry
import com.arvex.gaming.core.data.capability.StandardCapabilityProbe
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.domain.capability.CapabilityDetection
import com.arvex.gaming.core.domain.capability.CapabilityDetector
import com.arvex.gaming.core.domain.capability.CapabilityId
import com.arvex.gaming.core.domain.capability.CapabilityReason
import com.arvex.gaming.core.domain.capability.CapabilityRegistry
import com.arvex.gaming.core.domain.capability.CapabilitySupport
import com.arvex.gaming.core.domain.capability.DeviceInfo
import com.arvex.gaming.core.domain.capability.DeviceInfoProvider
import com.arvex.gaming.core.domain.capability.DeviceInfoRead
import com.arvex.gaming.core.domain.capability.DeviceInfoSection
import com.arvex.gaming.core.domain.permission.PermissionEvidence
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PermissionCapabilityIsolationTest {

    private class FakePermissionProvider : PermissionStatusProvider {
        override suspend fun read(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> =
            ids.associateWith { id ->
                PermissionStatus(
                    id = id,
                    state = PermissionState.Granted,
                    reason = PermissionReason.GrantedBySystem,
                    evidence = PermissionEvidence("test", 1L),
                )
            }
    }

    private class FakeDetector : CapabilityDetector {
        var calls = 0
        override suspend fun detect(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityDetection> {
            calls++
            return ids.associateWith {
                CapabilityDetection(CapabilitySupport.Available, CapabilityReason.SupportedByEvidence)
            }
        }

        override fun invalidate(ids: Set<CapabilityId>) = Unit
    }

    private class CountingDeviceInfoProvider : DeviceInfoProvider {
        var invocations = 0
        override suspend fun getDeviceInfo(): DeviceInfo = error("must not be called")
        override suspend fun readSections(sections: Set<DeviceInfoSection>): DeviceInfoRead {
            invocations++
            error("must not be called")
        }

        override fun invalidate() = Unit
        override fun invalidate(sections: Set<DeviceInfoSection>) = Unit
    }

    private class FakeCapabilityProbe : StandardCapabilityProbe {
        override suspend fun batteryInfo(): MetricReading<BatteryReading> =
            MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)

        override suspend fun thermalStatus(): MetricReading<ThermalStatus> =
            MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED)

        override suspend fun inputDeviceNames(): List<String>? = null
    }

    @Test
    fun `permission refresh never touches capability detection or device info`() = runTest {
        val permissionProvider = FakePermissionProvider()
        val manager = DefaultPermissionManager(
            provider = permissionProvider,
            scope = backgroundScope,
            planner = PermissionRequestPlanner(apiLevel = 37, declaredPermissions = emptySet()),
        )
        val detector = FakeDetector()
        val registry = DefaultCapabilityRegistry(detector, backgroundScope)

        manager.refresh()

        assertEquals(0, detector.calls)
        val registrySnapshot = registry.snapshot.value
        for (id in CapabilityId.entries) {
            assertEquals(CapabilitySupport.Unknown, registrySnapshot.status(id).support)
            assertEquals(CapabilityReason.NotYetChecked, registrySnapshot.status(id).reason)
        }

        val deviceInfo = CountingDeviceInfoProvider()
        val realDetector = AndroidCapabilityDetector(deviceInfo, FakeCapabilityProbe())
        val realRegistry: CapabilityRegistry = DefaultCapabilityRegistry(realDetector, backgroundScope)
        manager.refresh(PermissionId.entries.toSet())
        assertEquals(0, deviceInfo.invocations)
        assertTrue(realRegistry.snapshot.value.statuses.values.all {
            it.support is CapabilitySupport.Unknown
        })
    }
}
