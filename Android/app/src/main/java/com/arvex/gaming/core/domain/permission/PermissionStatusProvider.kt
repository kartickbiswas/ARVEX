package com.arvex.gaming.core.domain.permission

/**
 * Reads live permission and special-access state from a platform source.
 *
 * Implementations only read state. They never request, declare, grant, or change a permission,
 * and they never launch Settings. A missing access or failed read becomes [PermissionState.Unknown]
 * and stays refreshable.
 */
interface PermissionStatusProvider {
    suspend fun read(ids: Set<PermissionId>): Map<PermissionId, PermissionStatus>
}
