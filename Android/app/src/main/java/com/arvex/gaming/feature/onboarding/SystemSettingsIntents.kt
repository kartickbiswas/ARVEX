package com.arvex.gaming.feature.onboarding

import android.content.Context
import android.content.Intent
import com.arvex.gaming.core.data.permission.AndroidPermissionSettings
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination

/**
 * Builds the Android Settings deep link for one optional access, or `null` when none applies.
 *
 * Notifications has no card action: ARVEX does not own a notification feature yet, so onboarding
 * never opens a notifications setting for its own sake. The same guard applies in Tools later.
 */
fun settingsIntentFor(kind: PermissionKind, packageName: String): Intent? = when (kind) {
    PermissionKind.USAGE_ACCESS -> AndroidPermissionSettings.primaryIntent(
        PermissionSettingsDestination.USAGE_ACCESS,
        packageName,
    )
    PermissionKind.DRAW_OVER_OTHER_APPS -> AndroidPermissionSettings.primaryIntent(
        PermissionSettingsDestination.OVERLAY,
        packageName,
    )
    PermissionKind.NOTIFICATIONS -> null
}

/** True when Android can resolve the deep link for this access. */
fun canOpenSettings(context: Context, kind: PermissionKind): Boolean =
    settingsIntentFor(kind, context.packageName) != null &&
        kind.settingsDestination()?.let { AndroidPermissionSettings.canOpen(context, it) } == true

/** Opens Settings only when Android resolves the deep link; returns whether it was opened. */
fun openSettings(context: Context, kind: PermissionKind): Boolean {
    val destination = kind.settingsDestination() ?: return false
    return AndroidPermissionSettings.open(context, destination)
}

private fun PermissionKind.settingsDestination(): PermissionSettingsDestination? = when (this) {
    PermissionKind.USAGE_ACCESS -> PermissionSettingsDestination.USAGE_ACCESS
    PermissionKind.DRAW_OVER_OTHER_APPS -> PermissionSettingsDestination.OVERLAY
    PermissionKind.NOTIFICATIONS -> null
}
