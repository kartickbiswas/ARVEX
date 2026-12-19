package com.arvex.gaming.core.domain.permission

/** Settings destinations the platform integration can open with verified fallbacks. */
enum class PermissionSettingsDestination {
    USAGE_ACCESS,
    OVERLAY,
    APP_NOTIFICATIONS,
    BATTERY_OPTIMIZATION,
}

/** Why a request action is not available right now. */
enum class PermissionRequestUnavailableReason {
    MANIFEST_DECLARATION_MISSING,
    API_LEVEL_TOO_LOW,
    NO_SETTINGS_DESTINATION,
    REQUEST_ALREADY_IN_FLIGHT,
}

/** Why a request action is deferred until a feature needs it. */
enum class PermissionRequestDeferredReason {
    FEATURE_NOT_IMPLEMENTED,
}

/**
 * Typed plan for a user-initiated permission or special-access action. The manager only plans;
 * the Activity or UI layer owns execution. A plan never launches anything by itself.
 */
sealed interface PermissionRequestPlan {
    /** Execute an Activity Result runtime permission request for [permission]. */
    data class RuntimePermissionRequest(val permission: String) : PermissionRequestPlan

    /** Open the resolved Android Settings destination. */
    data class OpenSettings(val destination: PermissionSettingsDestination) : PermissionRequestPlan

    /** No action is needed because the access is already granted or not required. */
    data class NoRequestRequired(
        val id: PermissionId,
        val state: PermissionState,
    ) : PermissionRequestPlan

    /** The action cannot be offered safely. */
    data class Unavailable(
        val id: PermissionId,
        val reason: PermissionRequestUnavailableReason,
    ) : PermissionRequestPlan

    /** The access is registered but no implemented feature may request it yet. */
    data class Deferred(
        val id: PermissionId,
        val reason: PermissionRequestDeferredReason = PermissionRequestDeferredReason.FEATURE_NOT_IMPLEMENTED,
    ) : PermissionRequestPlan
}
