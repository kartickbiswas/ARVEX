package com.arvex.gaming.core.data.permission

import com.arvex.gaming.core.domain.permission.PermissionAccessType
import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionDescriptor
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionRequestDeferredReason
import com.arvex.gaming.core.domain.permission.PermissionRequestMechanism
import com.arvex.gaming.core.domain.permission.PermissionRequestPlan
import com.arvex.gaming.core.domain.permission.PermissionRequestUnavailableReason
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionRequestPlannerTest {

    private fun status(id: PermissionId, state: PermissionState) = PermissionStatus(
        id = id,
        state = state,
        reason = PermissionReason.NotYetChecked,
    )

    private fun descriptor(
        id: PermissionId,
        accessType: PermissionAccessType = PermissionAccessType.APP_OPS,
        mechanism: PermissionRequestMechanism = PermissionRequestMechanism.APP_OPS_SETTINGS,
        minApi: Int = 1,
        manifest: String? = null,
        requestEnabled: Boolean = true,
    ) = PermissionDescriptor(
        id = id,
        definition = "test",
        accessType = accessType,
        purpose = "test",
        minimumApiLevel = minApi,
        requiredManifestPermission = manifest,
        detectionSource = "test",
        requestMechanism = mechanism,
        requestEnabled = requestEnabled,
        optional = true,
        knownLimitations = null,
    )

    private fun planner(
        apiLevel: Int = 37,
        declared: Set<String> = emptySet(),
        destinationAvailable: Boolean = true,
        descriptors: Map<PermissionId, PermissionDescriptor>? = null,
    ) = PermissionRequestPlanner(
        apiLevel = apiLevel,
        declaredPermissions = declared,
        settingsDestinationAvailable = { destinationAvailable },
        descriptorLookup = { id ->
            descriptors?.get(id) ?: PermissionCatalog.descriptor(id)
        },
    )

    @Test
    fun `runtime permission plan is produced only with the manifest declaration`() {
        val custom = mapOf(
            PermissionId.POST_NOTIFICATIONS to descriptor(
                PermissionId.POST_NOTIFICATIONS,
                accessType = PermissionAccessType.RUNTIME_PERMISSION,
                mechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
                minApi = 33,
                manifest = PermissionCatalog.MANIFEST_POST_NOTIFICATIONS,
            ),
        )
        val plan = planner(
            declared = setOf(PermissionCatalog.MANIFEST_POST_NOTIFICATIONS),
            descriptors = custom,
        ).plan(
            PermissionId.POST_NOTIFICATIONS,
            status(PermissionId.POST_NOTIFICATIONS, PermissionState.NotGranted),
        )
        assertEquals(
            PermissionRequestPlan.RuntimePermissionRequest(PermissionCatalog.MANIFEST_POST_NOTIFICATIONS),
            plan,
        )
    }

    @Test
    fun `settings mechanisms produce the matching destination`() {
        val descriptors = mapOf(
            PermissionId.APP_NOTIFICATIONS to descriptor(
                PermissionId.APP_NOTIFICATIONS,
                accessType = PermissionAccessType.APP_NOTIFICATION_SETTING,
                mechanism = PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS,
            ),
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION to descriptor(
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
                accessType = PermissionAccessType.BATTERY_OPTIMIZATION_EXEMPTION,
                mechanism = PermissionRequestMechanism.BATTERY_SETTINGS,
            ),
            PermissionId.USAGE_ACCESS to descriptor(
                PermissionId.USAGE_ACCESS,
                mechanism = PermissionRequestMechanism.APP_OPS_SETTINGS,
            ),
            PermissionId.DRAW_OVER_OTHER_APPS to descriptor(
                PermissionId.DRAW_OVER_OTHER_APPS,
                accessType = PermissionAccessType.OVERLAY_SPECIAL_ACCESS,
                mechanism = PermissionRequestMechanism.OVERLAY_SETTINGS,
            ),
        )
        val requestPlanner = planner(descriptors = descriptors)
        assertEquals(
            PermissionRequestPlan.OpenSettings(PermissionSettingsDestination.APP_NOTIFICATIONS),
            requestPlanner.plan(
                PermissionId.APP_NOTIFICATIONS,
                status(PermissionId.APP_NOTIFICATIONS, PermissionState.NotGranted),
            ),
        )
        assertEquals(
            PermissionRequestPlan.OpenSettings(PermissionSettingsDestination.BATTERY_OPTIMIZATION),
            requestPlanner.plan(
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
                status(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION, PermissionState.NotGranted),
            ),
        )
        assertEquals(
            PermissionRequestPlan.OpenSettings(PermissionSettingsDestination.USAGE_ACCESS),
            requestPlanner.plan(
                PermissionId.USAGE_ACCESS,
                status(PermissionId.USAGE_ACCESS, PermissionState.NotGranted),
            ),
        )
        assertEquals(
            PermissionRequestPlan.OpenSettings(PermissionSettingsDestination.OVERLAY),
            requestPlanner.plan(
                PermissionId.DRAW_OVER_OTHER_APPS,
                status(PermissionId.DRAW_OVER_OTHER_APPS, PermissionState.NotGranted),
            ),
        )
    }

    @Test
    fun `missing manifest declaration makes the request unavailable`() {
        val plan = planner(declared = emptySet())
            .plan(PermissionId.USAGE_ACCESS, status(PermissionId.USAGE_ACCESS, PermissionState.NotGranted))
        assertEquals(
            PermissionRequestPlan.Unavailable(
                PermissionId.USAGE_ACCESS,
                PermissionRequestUnavailableReason.MANIFEST_DECLARATION_MISSING,
            ),
            plan,
        )
    }

    @Test
    fun `unsupported android version makes the request unavailable`() {
        val custom = mapOf(
            PermissionId.APP_NOTIFICATIONS to descriptor(
                PermissionId.APP_NOTIFICATIONS,
                accessType = PermissionAccessType.APP_NOTIFICATION_SETTING,
                mechanism = PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS,
                minApi = 34,
            ),
        )
        val plan = planner(apiLevel = 33, descriptors = custom)
            .plan(PermissionId.APP_NOTIFICATIONS, status(PermissionId.APP_NOTIFICATIONS, PermissionState.NotGranted))
        assertEquals(
            PermissionRequestPlan.Unavailable(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestUnavailableReason.API_LEVEL_TOO_LOW,
            ),
            plan,
        )
    }

    @Test
    fun `already granted or not required access needs no request`() {
        val plan = planner().plan(
            PermissionId.POST_NOTIFICATIONS,
            status(PermissionId.POST_NOTIFICATIONS, PermissionState.Granted),
        )
        assertEquals(
            PermissionRequestPlan.NoRequestRequired(PermissionId.POST_NOTIFICATIONS, PermissionState.Granted),
            plan,
        )
        val legacy = planner(apiLevel = 29).plan(
            PermissionId.POST_NOTIFICATIONS,
            status(PermissionId.POST_NOTIFICATIONS, PermissionState.NotRequired),
        )
        assertEquals(
            PermissionRequestPlan.NoRequestRequired(
                PermissionId.POST_NOTIFICATIONS,
                PermissionState.NotRequired,
            ),
            legacy,
        )
    }

    @Test
    fun `registered access without an implemented feature is deferred`() {
        val plan = planner().plan(
            PermissionId.APP_NOTIFICATIONS,
            status(PermissionId.APP_NOTIFICATIONS, PermissionState.NotGranted),
        )
        assertEquals(
            PermissionRequestPlan.Deferred(
                PermissionId.APP_NOTIFICATIONS,
                PermissionRequestDeferredReason.FEATURE_NOT_IMPLEMENTED,
            ),
            plan,
        )
    }

    @Test
    fun `unavailable settings destination makes the request unavailable`() {
        val descriptors = mapOf(
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION to descriptor(
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
                accessType = PermissionAccessType.BATTERY_OPTIMIZATION_EXEMPTION,
                mechanism = PermissionRequestMechanism.BATTERY_SETTINGS,
            ),
        )
        val plan = planner(destinationAvailable = false, descriptors = descriptors).plan(
            PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
            status(PermissionId.BATTERY_OPTIMIZATION_EXEMPTION, PermissionState.NotGranted),
        )
        assertEquals(
            PermissionRequestPlan.Unavailable(
                PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
                PermissionRequestUnavailableReason.NO_SETTINGS_DESTINATION,
            ),
            plan,
        )
    }

    @Test
    fun `runtime request without a manifest permission is unavailable`() {
        val descriptors = mapOf(
            PermissionId.POST_NOTIFICATIONS to descriptor(
                PermissionId.POST_NOTIFICATIONS,
                accessType = PermissionAccessType.RUNTIME_PERMISSION,
                mechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
                minApi = 33,
                manifest = null,
            ),
        )
        val plan = planner(descriptors = descriptors).plan(
            PermissionId.POST_NOTIFICATIONS,
            status(PermissionId.POST_NOTIFICATIONS, PermissionState.NotGranted),
        )
        assertEquals(
            PermissionRequestPlan.Unavailable(
                PermissionId.POST_NOTIFICATIONS,
                PermissionRequestUnavailableReason.MANIFEST_DECLARATION_MISSING,
            ),
            plan,
        )
    }
}
