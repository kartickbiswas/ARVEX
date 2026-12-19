package com.arvex.gaming.core.domain.capability

/**
 * One immutable read of the capability registry.
 *
 * Every [CapabilityId] has a status. Capabilities that have not been checked are present as
 * [CapabilitySupport.Unknown] with [CapabilityReason.NotYetChecked].
 */
data class CapabilitySnapshot(
    val statuses: Map<CapabilityId, CapabilityStatus>,
) {
    /** Status for [id]; an absent entry is treated as not checked yet. */
    fun status(id: CapabilityId): CapabilityStatus =
        statuses[id] ?: CapabilityStatus.notChecked(id)

    companion object {
        /** Initial snapshot with every capability honestly unknown. */
        fun initial(): CapabilitySnapshot = CapabilitySnapshot(
            CapabilityId.entries.associateWith { CapabilityStatus.notChecked(it) },
        )
    }
}
