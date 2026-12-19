package com.arvex.gaming.core.domain.permission

import kotlinx.coroutines.flow.StateFlow

/**
 * Application-scoped permission manager.
 *
 * Live Android state is always authoritative: no granted or denied state is persisted or treated
 * as final. Construction performs no read and starts nothing. The initial snapshot is honestly
 * unknown for every access. The manager holds no Activity, Context, Intent or UI reference.
 */
interface PermissionManager {

    /** Observable immutable snapshots. Collecting the flow alone does not start a read. */
    val snapshot: StateFlow<PermissionSnapshot>

    /** Current status without triggering a read. */
    fun status(id: PermissionId): PermissionStatus

    /** Explicit targeted refresh: reads fresh Android state for [id], superseding older reads. */
    suspend fun refresh(id: PermissionId): PermissionStatus

    /**
     * Explicit refresh for [ids]. Each requested id starts a fresh read that supersedes an older
     * in-flight read; a stale result is rejected and never overwrites newer evidence.
     */
    suspend fun refresh(ids: Set<PermissionId> = PermissionId.entries.toSet()): Map<PermissionId, PermissionStatus>

    /**
     * Lifecycle refresh for [ids]: joins an in-flight read for the same id when one exists, so
     * duplicate resume callbacks do not multiply reads. Updated or externally revoked state is
     * reflected after the read finishes.
     */
    suspend fun refreshOnResume(ids: Set<PermissionId> = PermissionId.entries.toSet()): Map<PermissionId, PermissionStatus>

    /**
     * Prepares a user-initiated request action for [id] from the current status, API level and
     * manifest declarations. It never launches anything. An executable plan claims the single
     * request slot until [completeRequest] or [cancelRequest] releases it; another prepare call
     * while a request is active returns an unavailable plan instead of overlapping or duplicating.
     */
    fun prepareRequest(id: PermissionId): PermissionRequestPlan

    /**
     * Finishes the active request for [id] with [outcome], releases the request slot, re-reads
     * actual Android state and returns that fresh status. A result code is never trusted as a
     * grant: the system read decides. A reliable runtime denial result may be reported as
     * [PermissionState.Denied] until the next read.
     */
    suspend fun completeRequest(id: PermissionId, outcome: PermissionRequestOutcome): PermissionStatus

    /** Releases the request slot for [id] without changing any status (for example a destroyed host). */
    fun cancelRequest(id: PermissionId)
}
