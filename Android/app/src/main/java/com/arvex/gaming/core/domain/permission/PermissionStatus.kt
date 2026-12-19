package com.arvex.gaming.core.domain.permission

/**
 * Typed authorization state of one permission or special access.
 *
 * - [Granted]: Android currently allows the access.
 * - [NotGranted]: Android answered that the access is not allowed. A passive read cannot prove
 *   whether the user never asked or denied earlier.
 * - [Denied]: only produced from reliable request evidence (a runtime permission request result),
 *   never fabricated from a passive read or from `shouldShowRequestPermissionRationale`.
 * - [Restricted]: only produced when a restriction is positively established by the platform.
 * - [NotRequired]: the platform version does not need this layer (for example POST_NOTIFICATIONS
 *   below API 33). It does not mean the related feature is available.
 * - [Unsupported]: the access mechanism is not supported on this device or API level.
 * - [Unknown]: not checked yet, a system service is missing, or the read failed. It stays
 *   refreshable.
 *
 * Authorization is independent from hardware capability support and feature readiness.
 */
sealed interface PermissionState {
    data object Granted : PermissionState
    data object NotGranted : PermissionState
    data object Denied : PermissionState
    data object Restricted : PermissionState
    data object NotRequired : PermissionState
    data object Unsupported : PermissionState
    data object Unknown : PermissionState
}

/** Typed reason for a [PermissionStatus]. Reasons never imply a denial the platform did not prove. */
sealed interface PermissionReason {
    /** The status has not been checked yet. */
    data object NotYetChecked : PermissionReason

    /** Android reported the access as allowed. */
    data object GrantedBySystem : PermissionReason

    /** The manifest permission check itself reported the access as allowed (AppOps MODE_DEFAULT). */
    data object GrantedByManifestPermission : PermissionReason

    /** Android reported the access as not allowed. */
    data object NotGrantedBySystem : PermissionReason

    /** AppOps reported the usage-access op as ignored or errored. */
    data object NotGrantedByAppOp : PermissionReason

    /** AppOps returned a mode that does not give a clear allowed/not-allowed answer. */
    data object AmbiguousAppOpMode : PermissionReason

    /** The app-wide notification setting is off. */
    data object AppNotificationsDisabled : PermissionReason

    /** A runtime permission request returned a reliable denial result. */
    data object DeniedByUserRequest : PermissionReason

    /** A device or platform restriction positively established the restriction. */
    data object RestrictedByPolicy : PermissionReason

    /** The runtime permission layer does not apply on this API level. */
    data object NotRequiredByPlatform : PermissionReason

    /** The access mechanism is not supported on this API level. */
    data class ApiLevelTooLow(val minimumApiLevel: Int) : PermissionReason

    /** The access mechanism is not supported by this platform. */
    data object UnsupportedByPlatform : PermissionReason

    /** A required Android system service is missing. */
    data object SystemServiceUnavailable : PermissionReason

    /** The read threw an exception. Retry is allowed. */
    data object DetectionFailed : PermissionReason

    /** A newer refresh or invalidation replaced this read before it finished. */
    data object Invalidated : PermissionReason
}

/** Provenance of one permission read. Time is monotonic, not wall-clock. */
data class PermissionEvidence(
    val source: String,
    val observedAtMonotonicMillis: Long,
)

/** One immutable permission state. */
data class PermissionStatus(
    val id: PermissionId,
    val state: PermissionState,
    val reason: PermissionReason,
    val evidence: PermissionEvidence? = null,
) {
    companion object {
        /** Honest initial state: not checked yet, with no evidence. */
        fun notChecked(id: PermissionId): PermissionStatus = PermissionStatus(
            id = id,
            state = PermissionState.Unknown,
            reason = PermissionReason.NotYetChecked,
            evidence = null,
        )

        /** Current state after a stale result was rejected; carries no evidence. */
        fun invalidated(id: PermissionId): PermissionStatus = PermissionStatus(
            id = id,
            state = PermissionState.Unknown,
            reason = PermissionReason.Invalidated,
            evidence = null,
        )

        /** Honest unsupported state for a mechanism that cannot run on this platform. */
        fun unsupported(id: PermissionId, reason: PermissionReason = PermissionReason.UnsupportedByPlatform): PermissionStatus =
            PermissionStatus(
                id = id,
                state = PermissionState.Unsupported,
                reason = reason,
                evidence = null,
            )
    }
}
