package com.arvex.gaming.core.domain.permission

/** Why the platform could not complete a request or settings navigation. */
enum class PermissionRequestFailure {
    SETTINGS_UNAVAILABLE,
    ACTIVITY_NOT_FOUND,
    SECURITY_EXCEPTION,
    OTHER,
}

/**
 * How a user-initiated request ended. The outcome only releases the request slot and may provide
 * denial evidence for a runtime permission request; the actual authorization always comes from a
 * new system read after [PermissionManager.completeRequest].
 */
sealed interface PermissionRequestOutcome {
    data object RuntimePermissionGranted : PermissionRequestOutcome
    data object RuntimePermissionDenied : PermissionRequestOutcome
    data object ReturnedFromSettings : PermissionRequestOutcome
    data object Cancelled : PermissionRequestOutcome
    data class Failed(val failure: PermissionRequestFailure) : PermissionRequestOutcome
}
