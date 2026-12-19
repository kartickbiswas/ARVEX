package com.arvex.gaming.core.domain.permission

/**
 * Strongly typed identifier for one permission or special access in the shared catalog.
 *
 * Only access mechanisms implemented in Task 2.4E are listed. Deferred mechanisms (microphone,
 * camera, Bluetooth/nearby devices, media/storage, MediaProjection, accessibility, VPN, Shizuku,
 * root/Sui, OEM-specific permissions) are added only when a feature needs them.
 *
 * Notifications are split into two identifiers because Android has two independent layers:
 * [POST_NOTIFICATIONS] is a runtime permission on API 33+ that is not required below API 33, while
 * [APP_NOTIFICATIONS] is the app-wide notification enablement setting on every supported version.
 */
enum class PermissionId {
    USAGE_ACCESS,
    DRAW_OVER_OTHER_APPS,
    POST_NOTIFICATIONS,
    APP_NOTIFICATIONS,
    BATTERY_OPTIMIZATION_EXEMPTION,
}
