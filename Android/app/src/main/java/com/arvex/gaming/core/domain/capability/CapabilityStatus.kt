package com.arvex.gaming.core.domain.capability

/**
 * Typed reason for a [CapabilityStatus].
 *
 * Reasons distinguish "not checked yet" from a failed check, keep an unsupported answer defensible,
 * and keep stale or insufficient evidence from looking like current support. Permission grants and
 * denials are not capability reasons; the future Permission Manager owns that state.
 */
sealed interface CapabilityReason {
    /** The capability has not been checked yet. */
    data object NotYetChecked : CapabilityReason

    /** Positive evidence shows the capability is supported. */
    data object SupportedByEvidence : CapabilityReason

    /** Reliable evidence shows the device or platform does not support the capability. */
    data object NotSupportedByDevice : CapabilityReason

    /** The device API level is lower than the capability requires. */
    data class ApiLevelTooLow(val requiredApiLevel: Int) : CapabilityReason

    /** The system service needed for detection is missing. */
    data object SystemServiceUnavailable : CapabilityReason

    /** The detection API exists but did not produce a usable result this time. Retry is allowed. */
    data object DetectionFailed : CapabilityReason

    /** Detection ran but the evidence is not enough to decide. Retry is allowed. */
    data object InsufficientEvidence : CapabilityReason

    /**
     * The capability was invalidated or refreshed while detection was running, so the computed
     * result is stale and was not published or cached. Next detection retries.
     */
    data object Invalidated : CapabilityReason
}

/** Provenance of one detection result. Time is monotonic, not wall-clock. */
data class CapabilityEvidence(
    val source: String,
    val observedAtMonotonicMillis: Long,
)

/**
 * One immutable capability state.
 *
 * [support] uses the existing [CapabilitySupport] model. [reason] explains the state, and [evidence]
 * is present after a detection attempt that was accepted as current.
 */
data class CapabilityStatus(
    val id: CapabilityId,
    val support: CapabilitySupport,
    val reason: CapabilityReason,
    val evidence: CapabilityEvidence? = null,
) {
    companion object {
        /** Honest initial state: not checked yet, with no evidence. */
        fun notChecked(id: CapabilityId): CapabilityStatus = CapabilityStatus(
            id = id,
            support = CapabilitySupport.Unknown,
            reason = CapabilityReason.NotYetChecked,
            evidence = null,
        )

        /** Current state after stale evidence was rejected; carries no evidence. */
        fun invalidated(id: CapabilityId): CapabilityStatus = CapabilityStatus(
            id = id,
            support = CapabilitySupport.Unknown,
            reason = CapabilityReason.Invalidated,
            evidence = null,
        )
    }
}
