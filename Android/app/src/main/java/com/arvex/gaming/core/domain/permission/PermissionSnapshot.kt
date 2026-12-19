package com.arvex.gaming.core.domain.permission

/**
 * One immutable read of the permission manager.
 *
 * Every [PermissionId] has a status. Accesses that have not been checked are present as
 * [PermissionState.Unknown] with [PermissionReason.NotYetChecked].
 */
data class PermissionSnapshot(
    val statuses: Map<PermissionId, PermissionStatus>,
) {
    /** Status for [id]; an absent entry is treated as not checked yet. */
    fun status(id: PermissionId): PermissionStatus =
        statuses[id] ?: PermissionStatus.notChecked(id)

    companion object {
        /** Initial snapshot with every access honestly unknown. */
        fun initial(): PermissionSnapshot = PermissionSnapshot(
            PermissionId.entries.associateWith { PermissionStatus.notChecked(it) },
        )
    }
}
