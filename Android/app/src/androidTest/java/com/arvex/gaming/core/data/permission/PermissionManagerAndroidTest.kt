package com.arvex.gaming.core.data.permission

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.arvex.gaming.app.ArvexApplication
import com.arvex.gaming.core.data.onboarding.PermissionManagerStatusSource
import com.arvex.gaming.core.domain.permission.PermissionCatalog
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionRequestPlan
import com.arvex.gaming.core.domain.permission.PermissionRequestUnavailableReason
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination
import com.arvex.gaming.core.domain.permission.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import com.arvex.gaming.core.domain.permission.PermissionSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Device checks for the shared permission manager on the real Android process.
 *
 * The test reads only. It never requests a permission, opens Settings, starts a service, creates
 * an overlay or notification channel, or changes battery settings. Actual observed states are
 * logged with tag ARVEX_PERMISSION.
 */
@RunWith(AndroidJUnit4::class)
class PermissionManagerAndroidTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun manager(provider: PermissionStatusProvider) = DefaultPermissionManager(
        provider = provider,
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        planner = PermissionRequestPlanner(
            apiLevel = Build.VERSION.SDK_INT,
            declaredPermissions = PermissionManifest.declaredPermissions(context),
            settingsDestinationAvailable = { destination ->
                AndroidPermissionSettings.canOpen(context, destination)
            },
        ),
    )

    @Test
    fun construction_is_lazy_and_initial_snapshot_is_unknown() {
        var reads = 0
        val counting = object : PermissionStatusProvider {
            override suspend fun read(
                ids: Set<PermissionId>,
            ): Map<PermissionId, com.arvex.gaming.core.domain.permission.PermissionStatus> {
                reads++
                return emptyMap()
            }
        }
        val manager = manager(counting)
        assertEquals(PermissionSnapshot.initial(), manager.snapshot.value)
        for (id in PermissionId.entries) {
            assertEquals(PermissionReason.NotYetChecked, manager.status(id).reason)
        }
        assertEquals(0, reads)
    }

    @Test
    fun app_container_exposes_one_shared_manager_and_manifest_has_no_new_permission() {
        val app = context.applicationContext as ArvexApplication
        assertNotNull(app.container.permissionManager)
        assertNotNull(app.container.permissionStatuses)
        assertTrue(app.container.permissionManager === app.container.permissionManager)

        val declared = PermissionManifest.declaredPermissions(context)
        Log.i("ARVEX_PERMISSION", "manifestPermissions=$declared")
        assertTrue(declared.contains("android.permission.REQUEST_DELETE_PACKAGES"))
        assertFalse(declared.contains("android.permission.PACKAGE_USAGE_STATS"))
        assertFalse(declared.contains("android.permission.SYSTEM_ALERT_WINDOW"))
        assertFalse(declared.contains("android.permission.POST_NOTIFICATIONS"))
        assertFalse(declared.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"))
    }

    @Test
    fun refresh_records_actual_device_states_and_is_consistent() = runBlocking<Unit> {
        val probe = AndroidContextPermissionProbe(context)
        val provider = AndroidPermissionStatusProvider(probe)
        val manager = manager(provider)

        val refreshed = withTimeout(15_000) { manager.refresh() }
        assertEquals(PermissionId.entries.toSet(), refreshed.keys)
        for (id in PermissionId.entries) {
            val status = refreshed.getValue(id)
            Log.i(
                "ARVEX_PERMISSION",
                "ARVEX_PERMISSION id=$id state=${status.state} reason=${status.reason} " +
                    "evidence=${status.evidence?.source}",
            )
            assertEquals(id, status.id)
            assertNotNull("refresh must attach evidence: $id", status.evidence)
            assertTrue(
                "device reads must not guess denied/restricted: $id",
                status.state != PermissionState.Denied &&
                    status.state != PermissionState.Restricted,
            )
            assertTrue(
                "supported device mechanism should answer: $id",
                status.state != PermissionState.Unknown &&
                    status.state != PermissionState.Unsupported,
            )
            assertEquals(status, manager.status(id))
        }

        // A second refresh must see live system truth again and keep the same authorization.
        // Evidence timestamps are fresh on every read, so only state and reason are compared.
        val second = withTimeout(15_000) { manager.refresh() }
        assertEquals(
            refreshed.mapValues { it.value.state to it.value.reason },
            second.mapValues { it.value.state to it.value.reason },
        )

        // On API 33+ the runtime layer is checked; on API 29-32 it is NotRequired.
        val runtime = second.getValue(PermissionId.POST_NOTIFICATIONS)
        if (Build.VERSION.SDK_INT >= 33) {
            assertTrue(
                runtime.state == PermissionState.Granted || runtime.state == PermissionState.NotGranted,
            )
        } else {
            assertTrue(runtime.state == PermissionState.NotRequired)
        }
    }

    @Test
    fun onboarding_adapter_reads_through_the_shared_manager() = runBlocking<Unit> {
        val app = context.applicationContext as ArvexApplication
        val source = PermissionManagerStatusSource(app.container.permissionManager)
        val rows = withTimeout(15_000) { source.statuses() }
        assertEquals(3, rows.size)
        Log.i("ARVEX_PERMISSION", "onboardingStatuses=$rows")
    }

    @Test
    fun production_request_plans_never_offer_an_invalid_or_unimplemented_action() {
        val manager = manager(AndroidPermissionStatusProvider(AndroidContextPermissionProbe(context)))
        val declared = PermissionManifest.declaredPermissions(context)
        for (id in PermissionId.entries) {
            val plan = manager.prepareRequest(id)
            val descriptor = PermissionCatalog.descriptor(id)
            Log.i("ARVEX_PERMISSION", "plan id=$id -> $plan")
            assertFalse(plan is PermissionRequestPlan.RuntimePermissionRequest)
            assertFalse(plan is PermissionRequestPlan.OpenSettings)
            val expected = when {
                descriptor.requiredManifestPermission != null &&
                    descriptor.requiredManifestPermission !in declared ->
                    PermissionRequestPlan.Unavailable(
                        id,
                        PermissionRequestUnavailableReason.MANIFEST_DECLARATION_MISSING,
                    )
                !descriptor.requestEnabled -> PermissionRequestPlan.Deferred(id)
                else -> error("the production catalog must not enable an unimplemented request")
            }
            assertEquals(expected, plan)
        }
    }

    @Test
    fun settings_destinations_resolve_and_no_direct_battery_request_exists() {
        for (destination in PermissionSettingsDestination.entries) {
            val resolved = AndroidPermissionSettings.resolveSettingsIntent(
                destination,
                context.packageManager,
                context.packageName,
            )
            Log.i(
                "ARVEX_PERMISSION",
                "settings destination=$destination resolved=${resolved != null} " +
                    "fallback=${resolved?.isAppDetailsFallback} action=${resolved?.intent?.action}",
            )
            assertNotNull("fallback app details must resolve for $destination", resolved)
            val expectedFallbackAction =
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            if (resolved!!.isAppDetailsFallback) {
                assertEquals(expectedFallbackAction, resolved.intent.action)
            } else {
                assertEquals(
                    AndroidPermissionSettings.primaryIntent(destination, context.packageName).action,
                    resolved.intent.action,
                )
            }
            val candidates = AndroidPermissionSettings.candidateIntents(
                destination,
                context.packageName,
            )
            assertEquals(2, candidates.size)
            assertEquals(
                AndroidPermissionSettings.primaryIntent(destination, context.packageName).action,
                candidates[0].action,
            )
            assertEquals(expectedFallbackAction, candidates[1].action)
        }
        val batteryIntents = AndroidPermissionSettings.candidateIntents(
            PermissionSettingsDestination.BATTERY_OPTIMIZATION,
            context.packageName,
        )
        assertTrue(
            batteryIntents.none {
                it.action == android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
            },
        )
    }
}
