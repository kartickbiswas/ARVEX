package com.arvex.gaming.core.data.onboarding

import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.domain.PermissionStatus
import com.arvex.gaming.core.domain.PermissionStatusSource
import com.arvex.gaming.core.domain.permission.PermissionId
import com.arvex.gaming.core.domain.permission.PermissionManager
import com.arvex.gaming.core.domain.permission.PermissionState as SharedState

/**
 * Adapts the shared [PermissionManager] to onboarding's existing presentation vocabulary.
 *
 * Onboarding no longer owns a permission status reader: every state comes from the application-
 * scoped manager. Refreshing onboarding uses the manager's coalesced lifecycle refresh, so a
 * simultaneous Activity resume and onboarding resume perform one read per access. The mapping
 * keeps onboarding's existing UX unchanged: notifications without the API 33+ runtime permission
 * still read as [PermissionState.Unsupported] (the shared layer reports [SharedState.NotRequired]),
 * and unknown/failed reads read as [PermissionState.Unavailable] rather than guessing.
 */
class PermissionManagerStatusSource(
    private val permissionManager: PermissionManager,
) : PermissionStatusSource {

    override suspend fun status(kind: PermissionKind): PermissionStatus =
        read(setOf(kind)).single()

    override suspend fun statuses(): List<PermissionStatus> = read(PermissionKind.entries.toSet())

    private suspend fun read(kinds: Set<PermissionKind>): List<PermissionStatus> {
        if (kinds.isEmpty()) return emptyList()
        val ids = kinds.flatMap { it.sharedIds() }.toSet()
        val shared = permissionManager.refreshOnResume(ids)
        return kinds.map { kind ->
            PermissionStatus(kind = kind, state = mapState(kind, shared))
        }
    }

    private fun PermissionKind.sharedIds(): List<PermissionId> = when (this) {
        PermissionKind.USAGE_ACCESS -> listOf(PermissionId.USAGE_ACCESS)
        PermissionKind.DRAW_OVER_OTHER_APPS -> listOf(PermissionId.DRAW_OVER_OTHER_APPS)
        PermissionKind.NOTIFICATIONS -> listOf(
            PermissionId.POST_NOTIFICATIONS,
            PermissionId.APP_NOTIFICATIONS,
        )
    }

    private fun mapState(
        kind: PermissionKind,
        shared: Map<PermissionId, com.arvex.gaming.core.domain.permission.PermissionStatus>,
    ): PermissionState = when (kind) {
        PermissionKind.USAGE_ACCESS -> simple(shared[PermissionId.USAGE_ACCESS]?.state)
        PermissionKind.DRAW_OVER_OTHER_APPS ->
            simple(shared[PermissionId.DRAW_OVER_OTHER_APPS]?.state)
        PermissionKind.NOTIFICATIONS -> {
            val runtime = shared[PermissionId.POST_NOTIFICATIONS]?.state
            val appEnabled = shared[PermissionId.APP_NOTIFICATIONS]?.state
            when {
                runtime is SharedState.NotRequired -> PermissionState.Unsupported
                runtime is SharedState.Granted && appEnabled is SharedState.Granted ->
                    PermissionState.Granted
                runtime is SharedState.Granted && appEnabled is SharedState.NotGranted ->
                    PermissionState.NotGranted
                runtime is SharedState.Granted -> PermissionState.Unavailable
                runtime is SharedState.NotGranted ||
                    runtime is SharedState.Denied ||
                    runtime is SharedState.Restricted -> PermissionState.NotGranted
                else -> PermissionState.Unavailable
            }
        }
    }

    private fun simple(state: SharedState?): PermissionState = when (state) {
        is SharedState.Granted -> PermissionState.Granted
        is SharedState.NotGranted,
        is SharedState.Denied,
        is SharedState.Restricted,
        -> PermissionState.NotGranted
        is SharedState.NotRequired -> PermissionState.Unsupported
        is SharedState.Unsupported,
        is SharedState.Unknown,
        null,
        -> PermissionState.Unavailable
    }
}
