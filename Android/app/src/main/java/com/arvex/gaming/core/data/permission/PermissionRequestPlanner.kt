package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionDescriptor
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionRequestDeferredReason
import com.arvex.gaming.core.domain.permission.PermissionRequestMechanism
import com.arvex.gaming.core.domain.permission.PermissionRequestPlan
import com.arvex.gaming.core.domain.permission.PermissionRequestUnavailableReason
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus

/**
 * Pure request planner. It decides what user-initiated action is safe for one access from its
 * current status, the Android API level, current manifest declarations, whether the descriptor
 * allows requests yet, and whether a settings destination resolves on this device.
 *
 * It launches nothing and never reports success. The production catalog keeps `requestEnabled`
 * false until an implemented feature consumes the access; a missing manifest declaration and an
 * unsupported API level make the plan unavailable even when a feature later enables it.
 */
class PermissionRequestPlanner(
    private val apiLevel: Int,
    private val declaredPermissions: Set<String>,
    private val settingsDestinationAvailable: (PermissionSettingsDestination) -> Boolean = { true },
    private val descriptorLookup: (PermissionId) -> PermissionDescriptor = PermissionCatalog::descriptor,
) {

    fun plan(id: PermissionId, current: PermissionStatus): PermissionRequestPlan {
        val descriptor = descriptorLookup(id)
        if (current.state is PermissionState.Granted || current.state is PermissionState.NotRequired) {
            return PermissionRequestPlan.NoRequestRequired(id, current.state)
        }
        if (apiLevel < descriptor.minimumApiLevel) {
            return PermissionRequestPlan.Unavailable(
                id,
                PermissionRequestUnavailableReason.API_LEVEL_TOO_LOW,
            )
        }
        val manifestPermission = descriptor.requiredManifestPermission
        if (manifestPermission != null && manifestPermission !in declaredPermissions) {
            return PermissionRequestPlan.Unavailable(
                id,
                PermissionRequestUnavailableReason.MANIFEST_DECLARATION_MISSING,
            )
        }
        if (!descriptor.requestEnabled) {
            return PermissionRequestPlan.Deferred(
                id,
                PermissionRequestDeferredReason.FEATURE_NOT_IMPLEMENTED,
            )
        }
        return when (descriptor.requestMechanism) {
            PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST -> {
                if (manifestPermission == null) {
                    PermissionRequestPlan.Unavailable(
                        id,
                        PermissionRequestUnavailableReason.MANIFEST_DECLARATION_MISSING,
                    )
                } else {
                    PermissionRequestPlan.RuntimePermissionRequest(manifestPermission)
                }
            }
            PermissionRequestMechanism.APP_OPS_SETTINGS ->
                settingsPlan(id, PermissionSettingsDestination.USAGE_ACCESS)
            PermissionRequestMechanism.OVERLAY_SETTINGS ->
                settingsPlan(id, PermissionSettingsDestination.OVERLAY)
            PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS ->
                settingsPlan(id, PermissionSettingsDestination.APP_NOTIFICATIONS)
            PermissionRequestMechanism.BATTERY_SETTINGS ->
                settingsPlan(id, PermissionSettingsDestination.BATTERY_OPTIMIZATION)
        }
    }

    private fun settingsPlan(
        id: PermissionId,
        destination: PermissionSettingsDestination,
    ): PermissionRequestPlan =
        if (settingsDestinationAvailable(destination)) {
            PermissionRequestPlan.OpenSettings(destination)
        } else {
            PermissionRequestPlan.Unavailable(
                id,
                PermissionRequestUnavailableReason.NO_SETTINGS_DESTINATION,
            )
        }
}
