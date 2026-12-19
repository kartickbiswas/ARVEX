package com.arvex.gaming.core.domain.capability

/** One detection result without timing or provenance; the registry adds those. */
data class CapabilityDetection(
    val support: CapabilitySupport,
    val reason: CapabilityReason,
)

/**
 * Detects capability support for a set of identifiers.
 *
 * Implementations must return one result for every requested id, must not fabricate evidence, and
 * must rethrow cancellation. Related ids passed in one call may share one hardware read.
 */
interface CapabilityDetector {
    suspend fun detect(ids: Set<CapabilityId>): Map<CapabilityId, CapabilityDetection>

    /**
     * Tells the detector that cached hardware evidence for [ids] must be dropped.
     * The default does nothing; no background listener is registered.
     */
    fun invalidate(ids: Set<CapabilityId>) {}
}
