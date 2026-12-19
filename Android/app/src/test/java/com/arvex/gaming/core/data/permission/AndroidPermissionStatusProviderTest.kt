package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AndroidPermissionStatusProviderTest {

    private class FakeProbe(
        override var apiLevel: Int = 37,
        var usageMode: ProbeResult<UsageAccessMode> =
            ProbeResult.Observed(UsageAccessMode.DEFAULT),
        var usagePermission: ProbeResult<Boolean> = ProbeResult.Observed(false),
        var overlay: ProbeResult<Boolean> = ProbeResult.Observed(false),
        var runtimePermission: ProbeResult<Boolean> = ProbeResult.Observed(false),
        var notificationsEnabled: ProbeResult<Boolean> = ProbeResult.Observed(true),
        var batteryExempt: ProbeResult<Boolean> = ProbeResult.Observed(false),
        var throwOnUsage: Boolean = false,
    ) : PermissionPlatformProbe {
        var runtimeChecks = 0
        var overlayChecks = 0
        var notificationChecks = 0
        var batteryChecks = 0

        override fun usageAccessMode(): ProbeResult<UsageAccessMode> {
            if (throwOnUsage) throw IllegalStateException("appops failed")
            return usageMode
        }

        override fun isUsageStatsPermissionGranted(): ProbeResult<Boolean> = usagePermission

        override fun canDrawOverlays(): ProbeResult<Boolean> {
            overlayChecks++
            return overlay
        }

        override fun isRuntimePermissionGranted(permission: String): ProbeResult<Boolean> {
            runtimeChecks++
            return runtimePermission
        }

        override fun areNotificationsEnabled(): ProbeResult<Boolean> {
            notificationChecks++
            return notificationsEnabled
        }

        override fun isIgnoringBatteryOptimizations(): ProbeResult<Boolean> {
            batteryChecks++
            return batteryExempt
        }
    }

    private suspend fun one(probe: FakeProbe, id: PermissionId): PermissionStatus =
        AndroidPermissionStatusProvider(probe) { 42L }.read(setOf(id)).getValue(id)

    @Test
    fun `usage access allowed and not granted map honestly`() = runTest {
        val allowed = one(
            FakeProbe(usageMode = ProbeResult.Observed(UsageAccessMode.ALLOWED)),
            PermissionId.USAGE_ACCESS,
        )
        assertEquals(PermissionState.Granted, allowed.state)
        assertEquals(PermissionReason.GrantedBySystem, allowed.reason)
        assertEquals(42L, allowed.evidence?.observedAtMonotonicMillis)
        assertNotNull(allowed.evidence?.source)

        val ignored = one(
            FakeProbe(usageMode = ProbeResult.Observed(UsageAccessMode.IGNORED)),
            PermissionId.USAGE_ACCESS,
        )
        assertEquals(PermissionState.NotGranted, ignored.state)
        assertEquals(PermissionReason.NotGrantedByAppOp, ignored.reason)

        val errored = one(
            FakeProbe(usageMode = ProbeResult.Observed(UsageAccessMode.ERRORED)),
            PermissionId.USAGE_ACCESS,
        )
        assertEquals(PermissionState.NotGranted, errored.state)
        assertEquals(PermissionReason.NotGrantedByAppOp, errored.reason)
    }

    @Test
    fun `usage access default mode falls back to the manifest permission check`() = runTest {
        val granted = one(
            FakeProbe(
                usageMode = ProbeResult.Observed(UsageAccessMode.DEFAULT),
                usagePermission = ProbeResult.Observed(true),
            ),
            PermissionId.USAGE_ACCESS,
        )
        assertEquals(PermissionState.Granted, granted.state)
        assertEquals(PermissionReason.GrantedByManifestPermission, granted.reason)

        val notGranted = one(
            FakeProbe(
                usageMode = ProbeResult.Observed(UsageAccessMode.DEFAULT),
                usagePermission = ProbeResult.Observed(false),
            ),
            PermissionId.USAGE_ACCESS,
        )
        assertEquals(PermissionState.NotGranted, notGranted.state)
        assertEquals(PermissionReason.NotGrantedBySystem, notGranted.reason)
    }

    @Test
    fun `ambiguous appops mode stays unknown and refreshable`() = runTest {
        val probe = FakeProbe(usageMode = ProbeResult.Observed(UsageAccessMode.OTHER))
        val first = one(probe, PermissionId.USAGE_ACCESS)
        assertEquals(PermissionState.Unknown, first.state)
        assertEquals(PermissionReason.AmbiguousAppOpMode, first.reason)

        probe.usageMode = ProbeResult.Observed(UsageAccessMode.ALLOWED)
        assertEquals(PermissionState.Granted, one(probe, PermissionId.USAGE_ACCESS).state)
    }

    @Test
    fun `overlay follows canDrawOverlays`() = runTest {
        val granted = one(
            FakeProbe(overlay = ProbeResult.Observed(true)),
            PermissionId.DRAW_OVER_OTHER_APPS,
        )
        assertEquals(PermissionState.Granted, granted.state)
        val notGranted = one(
            FakeProbe(overlay = ProbeResult.Observed(false)),
            PermissionId.DRAW_OVER_OTHER_APPS,
        )
        assertEquals(PermissionState.NotGranted, notGranted.state)
        assertEquals(PermissionReason.NotGrantedBySystem, notGranted.reason)
    }

    @Test
    fun `runtime notifications are checked on api 33 and later only`() = runTest {
        val grantedProbe = FakeProbe(
            apiLevel = 33,
            runtimePermission = ProbeResult.Observed(true),
        )
        assertEquals(
            PermissionState.Granted,
            one(grantedProbe, PermissionId.POST_NOTIFICATIONS).state,
        )
        assertEquals(1, grantedProbe.runtimeChecks)

        val deniedProbe = FakeProbe(
            apiLevel = 34,
            runtimePermission = ProbeResult.Observed(false),
        )
        val denied = one(deniedProbe, PermissionId.POST_NOTIFICATIONS)
        assertEquals(PermissionState.NotGranted, denied.state)
        assertEquals(PermissionReason.NotGrantedBySystem, denied.reason)
        assertEquals(1, deniedProbe.runtimeChecks)
    }

    @Test
    fun `runtime notifications are not required on api 29 through 32`() = runTest {
        for (api in listOf(29, 30, 31, 32)) {
            val probe = FakeProbe(apiLevel = api)
            val status = one(probe, PermissionId.POST_NOTIFICATIONS)
            assertEquals(PermissionState.NotRequired, status.state)
            assertEquals(PermissionReason.NotRequiredByPlatform, status.reason)
            assertEquals(0, probe.runtimeChecks)
        }
    }

    @Test
    fun `app notifications disabled is reported despite a runtime grant`() = runTest {
        val probe = FakeProbe(
            apiLevel = 37,
            runtimePermission = ProbeResult.Observed(true),
            notificationsEnabled = ProbeResult.Observed(false),
        )
        val result = AndroidPermissionStatusProvider(probe).read(
            setOf(PermissionId.POST_NOTIFICATIONS, PermissionId.APP_NOTIFICATIONS),
        )
        assertEquals(
            PermissionState.Granted,
            result.getValue(PermissionId.POST_NOTIFICATIONS).state,
        )
        val appWide = result.getValue(PermissionId.APP_NOTIFICATIONS)
        assertEquals(PermissionState.NotGranted, appWide.state)
        assertEquals(PermissionReason.AppNotificationsDisabled, appWide.reason)
    }

    @Test
    fun `app notifications can be disabled on legacy api levels where runtime is not required`() =
        runTest {
            val probe = FakeProbe(
                apiLevel = 29,
                notificationsEnabled = ProbeResult.Observed(false),
            )
            val result = AndroidPermissionStatusProvider(probe).read(
                setOf(PermissionId.POST_NOTIFICATIONS, PermissionId.APP_NOTIFICATIONS),
            )
            assertEquals(
                PermissionState.NotRequired,
                result.getValue(PermissionId.POST_NOTIFICATIONS).state,
            )
            assertEquals(
                PermissionState.NotGranted,
                result.getValue(PermissionId.APP_NOTIFICATIONS).state,
            )
            assertEquals(0, probe.runtimeChecks)
        }

    @Test
    fun `battery optimization exemption maps both answers and is optional`() = runTest {
        val exempt = one(
            FakeProbe(batteryExempt = ProbeResult.Observed(true)),
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
        )
        assertEquals(PermissionState.Granted, exempt.state)
        val notExempt = one(
            FakeProbe(batteryExempt = ProbeResult.Observed(false)),
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
        )
        assertEquals(PermissionState.NotGranted, notExempt.state)
        assertEquals(PermissionReason.NotGrantedBySystem, notExempt.reason)
    }

    @Test
    fun `missing system services become unknown not denied`() = runTest {
        val probe = FakeProbe(
            usageMode = ProbeResult.ServiceUnavailable,
            notificationsEnabled = ProbeResult.ServiceUnavailable,
            batteryExempt = ProbeResult.ServiceUnavailable,
        )
        val result = AndroidPermissionStatusProvider(probe).read(
            setOf(
                PermissionId.USAGE_ACCESS,
                PermissionId.APP_NOTIFICATIONS,
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
            ),
        )
        for (status in result.values) {
            assertEquals(PermissionState.Unknown, status.state)
            assertEquals(PermissionReason.SystemServiceUnavailable, status.reason)
        }
    }

    @Test
    fun `unsupported mechanism below its api level is unsupported`() = runTest {
        val probe = FakeProbe(apiLevel = 22)
        val status = one(probe, PermissionId.DRAW_OVER_OTHER_APPS)
        assertEquals(PermissionState.Unsupported, status.state)
        assertEquals(PermissionReason.ApiLevelTooLow(23), status.reason)
        assertEquals(0, probe.overlayChecks)
    }

    @Test
    fun `read exception becomes unknown detection failed and recovers`() = runTest {
        val probe = FakeProbe(throwOnUsage = true)
        val provider = AndroidPermissionStatusProvider(probe)
        val failed = provider.read(setOf(PermissionId.USAGE_ACCESS)).getValue(PermissionId.USAGE_ACCESS)
        assertEquals(PermissionState.Unknown, failed.state)
        assertEquals(PermissionReason.DetectionFailed, failed.reason)

        probe.throwOnUsage = false
        probe.usageMode = ProbeResult.Observed(UsageAccessMode.ALLOWED)
        val recovered = provider.read(setOf(PermissionId.USAGE_ACCESS))
            .getValue(PermissionId.USAGE_ACCESS)
        assertEquals(PermissionState.Granted, recovered.state)
    }

    @Test
    fun `passive reads never fabricate denied or restricted`() = runTest {
        val probe = FakeProbe(
            usageMode = ProbeResult.Observed(UsageAccessMode.IGNORED),
            overlay = ProbeResult.Observed(false),
            runtimePermission = ProbeResult.Observed(false),
            notificationsEnabled = ProbeResult.Observed(false),
            batteryExempt = ProbeResult.Observed(false),
        )
        val result = AndroidPermissionStatusProvider(probe).read(PermissionId.entries.toSet())
        assertTrue(
            result.values.none {
                it.state is PermissionState.Denied || it.state is PermissionState.Restricted
            },
        )
        assertEquals(5, result.size)
    }
}
