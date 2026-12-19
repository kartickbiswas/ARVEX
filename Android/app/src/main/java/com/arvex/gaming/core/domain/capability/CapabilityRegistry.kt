package com.arvex.gaming.core.domain.capability

import kotlinx.coroutines.flow.StateFlow

/**
 * Application-scoped capability registry.
 *
 * The initial snapshot is honestly unknown. Detection happens only when a caller asks for a
 * capability; observing [snapshot] never triggers a scan. No background polling or persistence is
 * used.
 */
interface CapabilityRegistry {

    /** Observable immutable snapshots. Collecting the flow alone does not start detection. */
    val snapshot: StateFlow<CapabilitySnapshot>

    /** Current status without triggering detection. */
    fun status(id: CapabilityId): CapabilityStatus

    /** Returns the current status for [id], detecting it on demand when needed. */
    suspend fun detect(id: CapabilityId): CapabilityStatus

    /** Detects every requested id that is not already cached. Related ids share one detector call. */
    suspend fun detect(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityStatus>

    /** Forces a fresh detection for [ids], replacing cached evidence. */
    suspend fun refresh(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityStatus>

    /**
     * Drops cached evidence for [ids] and publishes an honest Unknown/NotYetChecked state for them.
     * A detection that is already running for an invalidated id returns Unknown/Invalidated with no
     * evidence to its caller and is not published or cached. The next detect request retries.
     */
    fun invalidate(ids: Set<CapabilityId>)

    /** Invalidates every capability whose descriptor lists [scope]. */
    fun invalidateScope(scope: CapabilityInvalidationScope)

    /** Retries only the requested ids whose current support is Unknown. */
    suspend fun retryUnknown(
        ids: Set<CapabilityId> = CapabilityId.entries.toSet(),
    ): Map<CapabilityId, CapabilityStatus>
}
