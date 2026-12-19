package com.arvex.gaming.core.data.permission

/** Result of one platform read: an observed value, a missing service, or a failed read. */
sealed interface ProbeResult<out T> {
    data class Observed<T>(val value: T) : ProbeResult<T>
    data object ServiceUnavailable : ProbeResult<Nothing>
    data object Failed : ProbeResult<Nothing>
}

/** AppOps usage-access modes relevant to ARVEX. Anything unexpected maps to [OTHER]. */
enum class UsageAccessMode {
    ALLOWED,
    IGNORED,
    ERRORED,
    DEFAULT,
    OTHER,
}

/**
 * Small Android API abstraction behind the permission status provider.
 *
 * It exposes only read operations so the provider can classify every mechanism deterministically
 * in unit tests for API 29, 30, 31/32, 33+ and current API. No implementation requests or changes
 * a permission.
 */
interface PermissionPlatformProbe {
    val apiLevel: Int
    fun usageAccessMode(): ProbeResult<UsageAccessMode>
    fun isUsageStatsPermissionGranted(): ProbeResult<Boolean>
    fun canDrawOverlays(): ProbeResult<Boolean>
    fun isRuntimePermissionGranted(permission: String): ProbeResult<Boolean>
    fun areNotificationsEnabled(): ProbeResult<Boolean>
    fun isIgnoringBatteryOptimizations(): ProbeResult<Boolean>
}
