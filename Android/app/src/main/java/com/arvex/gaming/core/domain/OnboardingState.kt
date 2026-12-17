package com.arvex.gaming.core.domain

/** Persisted fact of whether first-run onboarding already finished on this device. */
data class OnboardingCompletion(
    val completed: Boolean,
    val completedAtEpochMillis: Long?,
)

/**
 * Stores the onboarding completion flag only.
 *
 * Nothing here knows about permissions or games. The flag lives in its own DataStore file so a
 * future settings store can never reset it by accident, and so it survives app updates.
 */
interface OnboardingRepository {

    /** Current completion state. A missing flag means onboarding has not finished. */
    fun observeCompletion(): kotlinx.coroutines.flow.Flow<OnboardingCompletion>

    /** Writes the completed flag with the given wall-clock time. Idempotent. */
    suspend fun markCompleted(nowEpochMillis: Long)
}

/** Which optional Android access onboarding can explain. It never grants anything itself. */
enum class PermissionKind {
    USAGE_ACCESS,
    DRAW_OVER_OTHER_APPS,
    NOTIFICATIONS,
}

/**
 * Real status of one optional access at this moment.
 *
 * [Granted] and [NotGranted] describe a check Android answered. [Unsupported] means this Android
 * version has no such switch (for example notifications below API 33). [Unavailable] means Android
 * offers no way to open the setting on this device. The UI always pairs the state with words;
 * color alone never carries it.
 */
sealed interface PermissionState {
    data object Granted : PermissionState
    data object NotGranted : PermissionState
    data object Unsupported : PermissionState
    data object Unavailable : PermissionState
}

/** One optional access with its live state. */
data class PermissionStatus(
    val kind: PermissionKind,
    val state: PermissionState,
)

/**
 * First-launch rule for upgraders.
 *
 * A user who already has local ARVEX data (a favorite, an add/hide decision, or launch history)
 * has used the app before this task existed, so onboarding is skipped and the flag is written
 * instead of forcing setup on them. A fresh install has neither, so it sees onboarding once.
 */
fun shouldCompleteOnboardingImmediately(
    completion: OnboardingCompletion,
    hasExistingLocalData: Boolean,
): Boolean = !completion.completed && hasExistingLocalData

/** Reads real permission statuses. Implementations only read Android state; they never request,
 * declare, or grant a permission.
 */
interface PermissionStatusSource {
    suspend fun status(kind: PermissionKind): PermissionStatus
    suspend fun statuses(): List<PermissionStatus> =
        PermissionKind.entries.map { status(it) }
}
