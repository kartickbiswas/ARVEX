package com.arvex.gaming.core.domain.permission

/**
 * How Android represents one access mechanism. These are not interchangeable:
 * an app-op authorization, an overlay special access, a runtime permission grant, an app-wide
 * system setting, and a battery optimization exemption are read through different APIs and have
 * different lifecycles.
 */
enum class PermissionAccessType {
    APP_OPS,
    OVERLAY_SPECIAL_ACCESS,
    RUNTIME_PERMISSION,
    APP_NOTIFICATION_SETTING,
    BATTERY_OPTIMIZATION_EXEMPTION,
}

/** The only kind of user-initiated request action that can be planned for an access. */
enum class PermissionRequestMechanism {
    APP_OPS_SETTINGS,
    OVERLAY_SETTINGS,
    RUNTIME_PERMISSION_REQUEST,
    APP_NOTIFICATION_SETTINGS,
    BATTERY_SETTINGS,
}

/**
 * Static description of one permission or special access.
 *
 * [definition] states what the access means, [accessType] names the Android mechanism,
 * [purpose] names the future feature that will consume it, [minimumApiLevel] is the API level
 * that introduced the detection API, [requiredManifestPermission] is the manifest permission
 * Android needs for the access or for a valid request (or `null` when none is needed),
 * [detectionSource] names the evidence source, [requestMechanism] names the request action,
 * [requestEnabled] says whether a request action may currently be offered (a feature may not use
 * this access yet), [optional] records that ARVEX works without this access, and
 * [knownLimitations] records platform and OEM limits.
 *
 * The current manifest declaration status is not stored here because it belongs to the installed
 * manifest, not to static metadata; [PermissionRequestPlanner] checks the current declarations
 * before it offers any request action.
 */
data class PermissionDescriptor(
    val id: PermissionId,
    val definition: String,
    val accessType: PermissionAccessType,
    val purpose: String,
    val minimumApiLevel: Int,
    val requiredManifestPermission: String?,
    val detectionSource: String,
    val requestMechanism: PermissionRequestMechanism,
    val requestEnabled: Boolean,
    val optional: Boolean,
    val knownLimitations: String?,
)

/** The fixed permission and special-access catalog implemented in Task 2.4E. */
object PermissionCatalog {

    const val MANIFEST_USAGE_STATS = "android.permission.PACKAGE_USAGE_STATS"
    const val MANIFEST_SYSTEM_ALERT_WINDOW = "android.permission.SYSTEM_ALERT_WINDOW"
    const val MANIFEST_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
    const val MANIFEST_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS =
        "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"

    private val entries: Map<PermissionId, PermissionDescriptor> = listOf(
        PermissionDescriptor(
            id = PermissionId.USAGE_ACCESS,
            definition = "Usage Access allows reading app usage statistics through AppOps OPSTR_GET_USAGE_STATS.",
            accessType = PermissionAccessType.APP_OPS,
            purpose = "Future game detection and game-session tracking. No usage history is read in this task.",
            minimumApiLevel = 21,
            requiredManifestPermission = MANIFEST_USAGE_STATS,
            detectionSource = "AppOpsManager.checkOpNoThrow(OPSTR_GET_USAGE_STATS, uid, packageName); MODE_DEFAULT falls back to the PACKAGE_USAGE_STATS permission check",
            requestMechanism = PermissionRequestMechanism.APP_OPS_SETTINGS,
            requestEnabled = false,
            optional = true,
            knownLimitations = "AppOps can report MODE_DEFAULT or an unexpected mode; an unexpected mode stays Unknown. Some OEM settings screens differ and may need a resolved fallback. No usage-event query is used because an empty query does not prove denial.",
        ),
        PermissionDescriptor(
            id = PermissionId.DRAW_OVER_OTHER_APPS,
            definition = "Display over other apps allows an overlay window on top of other apps.",
            accessType = PermissionAccessType.OVERLAY_SPECIAL_ACCESS,
            purpose = "Future Game Bar overlay. No overlay view or service is created or started in this task.",
            minimumApiLevel = 23,
            requiredManifestPermission = MANIFEST_SYSTEM_ALERT_WINDOW,
            detectionSource = "Settings.canDrawOverlays(context)",
            requestMechanism = PermissionRequestMechanism.OVERLAY_SETTINGS,
            requestEnabled = false,
            optional = true,
            knownLimitations = "Settings.canDrawOverlays is the only reliable read; the overlay authorization is independent from whether an overlay service exists. Some OEMs rewrite the overlay settings screen and need a resolved package fallback.",
        ),
        PermissionDescriptor(
            id = PermissionId.POST_NOTIFICATIONS,
            definition = "The POST_NOTIFICATIONS runtime permission allows posting notifications on Android 13 (API 33) and later.",
            accessType = PermissionAccessType.RUNTIME_PERMISSION,
            purpose = "Future Game Bar notifications and foreground service controls.",
            minimumApiLevel = 33,
            requiredManifestPermission = MANIFEST_POST_NOTIFICATIONS,
            detectionSource = "ContextCompat.checkSelfPermission(POST_NOTIFICATIONS) on API 33+; NotRequired below API 33",
            requestMechanism = PermissionRequestMechanism.RUNTIME_PERMISSION_REQUEST,
            requestEnabled = false,
            optional = true,
            knownLimitations = "Android does not distinguish never-requested from previously denied in a passive read; this provider never reports Denied from a read. One-time grants and automatic permission reset can revoke access outside ARVEX and are visible on the next refresh.",
        ),
        PermissionDescriptor(
            id = PermissionId.APP_NOTIFICATIONS,
            definition = "App-wide notifications enabled is the system setting that allows the app to post notifications; it is separate from the API 33+ runtime permission and from per-channel settings.",
            accessType = PermissionAccessType.APP_NOTIFICATION_SETTING,
            purpose = "Future Game Bar notifications and service controls.",
            minimumApiLevel = 24,
            requiredManifestPermission = null,
            detectionSource = "NotificationManager.areNotificationsEnabled()",
            requestMechanism = PermissionRequestMechanism.APP_NOTIFICATION_SETTINGS,
            requestEnabled = false,
            optional = true,
            knownLimitations = "A true result does not prove every notification channel is enabled. ARVEX does not create channels to check them. On API 33+ the app-wide setting can also be false while the runtime permission is denied; both statuses stay independent.",
        ),
        PermissionDescriptor(
            id = PermissionId.BATTERY_OPTIMIZATION_EXEMPTION,
            definition = "Battery optimization exemption means Android currently ignores battery optimizations for this app.",
            accessType = PermissionAccessType.BATTERY_OPTIMIZATION_EXEMPTION,
            purpose = "Potential future service reliability. Exemption is optional special access, not a mandatory permission.",
            minimumApiLevel = 23,
            requiredManifestPermission = null,
            detectionSource = "PowerManager.isIgnoringBatteryOptimizations(packageName)",
            requestMechanism = PermissionRequestMechanism.BATTERY_SETTINGS,
            requestEnabled = false,
            optional = true,
            knownLimitations = "Exemption does not guarantee uninterrupted background work; Doze, OEM policies and foreground service rules still apply. ARVEX does not request REQUEST_IGNORE_BATTERY_OPTIMIZATIONS and does not modify battery settings.",
        ),
    ).associateBy { it.id }

    val all: List<PermissionDescriptor> = PermissionId.entries.map { entries.getValue(it) }

    fun descriptor(id: PermissionId): PermissionDescriptor = entries.getValue(id)
}
