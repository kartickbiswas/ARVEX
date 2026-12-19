package com.arvex.gaming.core.data.onboarding

import com.arvex.gaming.core.data.permission.DefaultPermissionManager
import com.arvex.gaming.core.data.permission.PermissionRequestPlanner
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.domain.permission.PermissionEvidence
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionReason
import com.arvex.gaming.core.domain.permission.PermissionState as SharedState
import com.arvex.gaming.core.domain.permission.PermissionStatus
import com.arvex.gaming.core.domain.permission.PermissionStatusProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PermissionManagerStatusSourceTest {

    private class FakeProvider(var states: Map<PermissionId, SharedState>) :
        PermissionStatusProvider {
        val calls = mutableListOf<Set<PermissionId>>()

        override suspend fun read(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus> {
            calls += ids
            return ids.associateWith { id ->
                val state = states[id] ?: SharedState.Unknown
                PermissionStatus(
                    id = id,
                    state = state,
                    reason = PermissionReason.GrantedBySystem,
                    evidence = PermissionEvidence("test", 1L),
                )
            }
        }
    }

    private fun manager(provider: PermissionStatusProvider) = DefaultPermissionManager(
        provider = provider,
        scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
        planner = PermissionRequestPlanner(apiLevel = 37, declaredPermissions = emptySet()),
    )

    @Test
    fun `onboarding reads the shared manager and maps existing display states`() = runTest {
        val provider = FakeProvider(
            mapOf(
                PermissionId.USAGE_ACCESS to SharedState.Granted,
                PermissionId.DRAW_OVER_OTHER_APPS to SharedState.NotGranted,
                PermissionId.POST_NOTIFICATIONS to SharedState.Granted,
                PermissionId.APP_NOTIFICATIONS to SharedState.NotGranted,
            ),
        )
        val source = PermissionManagerStatusSource(manager(provider))
        val byKind = source.statuses().associate { it.kind to it.state }
        assertEquals(PermissionState.Granted, byKind[PermissionKind.USAGE_ACCESS])
        assertEquals(PermissionState.NotGranted, byKind[PermissionKind.DRAW_OVER_OTHER_APPS])
        assertEquals(PermissionState.NotGranted, byKind[PermissionKind.NOTIFICATIONS])
        assertEquals(false, PermissionId.BATTERY_OPTIMIZATION_EXEMPTION in provider.calls.flatten().toSet())
    }

    @Test
    fun `legacy android versions keep the onboarding Unsupported notifications display`() =
        runTest {
            val provider = FakeProvider(
                mapOf(
                    PermissionId.USAGE_ACCESS to SharedState.NotGranted,
                    PermissionId.DRAW_OVER_OTHER_APPS to SharedState.NotGranted,
                    PermissionId.POST_NOTIFICATIONS to SharedState.NotRequired,
                    PermissionId.APP_NOTIFICATIONS to SharedState.Granted,
                ),
            )
            val source = PermissionManagerStatusSource(manager(provider))
            val notifications = source.status(PermissionKind.NOTIFICATIONS)
            assertEquals(PermissionState.Unsupported, notifications.state)
        }

    @Test
    fun `both notification layers granted maps to onboarding Granted`() = runTest {
        val provider = FakeProvider(
            mapOf(
                PermissionId.POST_NOTIFICATIONS to SharedState.Granted,
                PermissionId.APP_NOTIFICATIONS to SharedState.Granted,
            ),
        )
        val source = PermissionManagerStatusSource(manager(provider))
        assertEquals(
            PermissionState.Granted,
            source.status(PermissionKind.NOTIFICATIONS).state,
        )
    }

    @Test
    fun `unknown reads map to unavailable instead of a guessed state`() = runTest {
        val provider = FakeProvider(emptyMap())
        val source = PermissionManagerStatusSource(manager(provider))
        val byKind = source.statuses().associate { it.kind to it.state }
        assertEquals(PermissionState.Unavailable, byKind[PermissionKind.USAGE_ACCESS])
        assertEquals(PermissionState.Unavailable, byKind[PermissionKind.DRAW_OVER_OTHER_APPS])
        assertEquals(PermissionState.Unavailable, byKind[PermissionKind.NOTIFICATIONS])
    }

    @Test
    fun `a later onboarding refresh detects an external authorization change`() = runTest {
        val provider = FakeProvider(
            mapOf(
                PermissionId.USAGE_ACCESS to SharedState.NotGranted,
                PermissionId.DRAW_OVER_OTHER_APPS to SharedState.NotGranted,
                PermissionId.POST_NOTIFICATIONS to SharedState.NotGranted,
                PermissionId.APP_NOTIFICATIONS to SharedState.Granted,
            ),
        )
        val source = PermissionManagerStatusSource(manager(provider))
        assertEquals(
            PermissionState.NotGranted,
            source.status(PermissionKind.USAGE_ACCESS).state,
        )

        provider.states = provider.states + (PermissionId.USAGE_ACCESS to SharedState.Granted)
        assertEquals(
            PermissionState.Granted,
            source.status(PermissionKind.USAGE_ACCESS).state,
        )
    }
}
