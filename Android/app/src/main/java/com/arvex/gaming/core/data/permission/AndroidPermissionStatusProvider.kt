package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionAccessType
import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionEvidence
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import kotlinx.coroutines.CancellationException

/**
 * Classifies live Android permission and special-access state from [PermissionPlatformProbe].
 *
 * It reads only. It never queries usage history, creates a notification channel, creates an
 * overlay, starts a service, requests a permission, or opens Settings. A missing service or a
 * failed read maps to [PermissionState.Unknown], never to a guessed grant or denial.
 */
class AndroidPermissionStatusProvider(
    private val probe: PermissionPlatformProbe,
    private val monotonicMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) : PermissionStatusProvider {

    override suspend fun read(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> {
        if (ids.isEmpty()) return emptyMap()
        val observedAt = monotonicMillis()
        return ids.associateWith { id -> readOne(id, observedAt) }
    }

    private fun readOne(id: PermissionId, observedAt: Long): PermissionStatus {
        val descriptor = PermissionCatalog.descriptor(id)
        val source = descriptor.detectionSource
        val outcome: Pair<PermissionState, PermissionReason> = try {
            if (probe.apiLevel < descriptor.minimumApiLevel &&
                descriptor.accessType != PermissionAccessType.RUNTIME_PERMISSION
            ) {
                PermissionState.Unsupported to PermissionReason.ApiLevelTooLow(descriptor.minimumApiLevel)
            } else {
                classify(id)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            PermissionState.Unknown to PermissionReason.DetectionFailed
        }
        return PermissionStatus(
            id = id,
            state = outcome.first,
            reason = outcome.second,
            evidence = PermissionEvidence(source, observedAt),
        )
    }

    private fun classify(id: PermissionId): Pair<PermissionState, PermissionReason> = when (id) {
        PermissionId.USAGE_ACCESS -> classifyUsageAccess()
        PermissionId.DRAW_OVER_OTHER_APPS -> classifyOverlay()
        PermissionId.POST_NOTIFICATIONS -> classifyRuntimeNotifications()
        PermissionId.APP_NOTIFICATIONS -> classifyAppNotifications()
        PermissionId.BATTERY_OPTIMIZATION_EXEMPTION -> classifyBatteryOptimization()
    }

    private fun classifyUsageAccess(): Pair<PermissionState, PermissionReason> =
        when (val mode = probe.usageAccessMode()) {
            is ProbeResult.Observed -> when (mode.value) {
                UsageAccessMode.ALLOWED ->
                    PermissionState.Granted to PermissionReason.GrantedBySystem
                UsageAccessMode.IGNORED,
                UsageAccessMode.ERRORED,
                -> PermissionState.NotGranted to PermissionReason.NotGrantedByAppOp
                UsageAccessMode.DEFAULT -> when (val granted = probe.isUsageStatsPermissionGranted()) {
                    is ProbeResult.Observed -> if (granted.value) {
                        PermissionState.Granted to PermissionReason.GrantedByManifestPermission
                    } else {
                        PermissionState.NotGranted to PermissionReason.NotGrantedBySystem
                    }
                    ProbeResult.ServiceUnavailable ->
                        PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
                    ProbeResult.Failed ->
                        PermissionState.Unknown to PermissionReason.DetectionFailed
                }
                UsageAccessMode.OTHER ->
                    PermissionState.Unknown to PermissionReason.AmbiguousAppOpMode
            }
            ProbeResult.ServiceUnavailable ->
                PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
            ProbeResult.Failed ->
                PermissionState.Unknown to PermissionReason.DetectionFailed
        }

    private fun classifyOverlay(): Pair<PermissionState, PermissionReason> =
        when (val result = probe.canDrawOverlays()) {
            is ProbeResult.Observed -> if (result.value) {
                PermissionState.Granted to PermissionReason.GrantedBySystem
            } else {
                PermissionState.NotGranted to PermissionReason.NotGrantedBySystem
            }
            ProbeResult.ServiceUnavailable ->
                PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
            ProbeResult.Failed ->
                PermissionState.Unknown to PermissionReason.DetectionFailed
        }

    private fun classifyRuntimeNotifications(): Pair<PermissionState, PermissionReason> {
        if (probe.apiLevel < 33) {
            return PermissionState.NotRequired to PermissionReason.NotRequiredByPlatform
        }
        return when (val result = probe.isRuntimePermissionGranted(PermissionCatalog.MANIFEST_POST_NOTIFICATIONS)) {
            is ProbeResult.Observed -> if (result.value) {
                PermissionState.Granted to PermissionReason.GrantedBySystem
            } else {
                PermissionState.NotGranted to PermissionReason.NotGrantedBySystem
            }
            ProbeResult.ServiceUnavailable ->
                PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
            ProbeResult.Failed ->
                PermissionState.Unknown to PermissionReason.DetectionFailed
        }
    }

    private fun classifyAppNotifications(): Pair<PermissionState, PermissionReason> =
        when (val result = probe.areNotificationsEnabled()) {
            is ProbeResult.Observed -> if (result.value) {
                PermissionState.Granted to PermissionReason.GrantedBySystem
            } else {
                PermissionState.NotGranted to PermissionReason.AppNotificationsDisabled
            }
            ProbeResult.ServiceUnavailable ->
                PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
            ProbeResult.Failed ->
                PermissionState.Unknown to PermissionReason.DetectionFailed
        }

    private fun classifyBatteryOptimization(): Pair<PermissionState, PermissionReason> =
        when (val result = probe.isIgnoringBatteryOptimizations()) {
            is ProbeResult.Observed -> if (result.value) {
                PermissionState.Granted to PermissionReason.GrantedBySystem
            } else {
                PermissionState.NotGranted to PermissionReason.NotGrantedBySystem
            }
            ProbeResult.ServiceUnavailable ->
                PermissionState.Unknown to PermissionReason.SystemServiceUnavailable
            ProbeResult.Failed ->
                PermissionState.Unknown to PermissionReason.DetectionFailed
        }
}
