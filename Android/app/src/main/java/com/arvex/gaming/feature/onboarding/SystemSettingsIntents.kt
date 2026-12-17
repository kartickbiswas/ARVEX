package com.arvex.gaming.feature.onboarding

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.net.toUri
import com.arvex.gaming.core.domain.PermissionKind

/**
 * Builds the Android Settings deep link for one optional access, or `null` when none applies.
 *
 * Notifications has no card action: ARVEX does not own a notification feature yet, so onboarding
 * never opens a notifications setting for its own sake. The same guard applies in Tools later.
 */
fun settingsIntentFor(kind: PermissionKind, packageName: String): Intent? = when (kind) {
    PermissionKind.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    PermissionKind.DRAW_OVER_OTHER_APPS -> Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        "package:$packageName".toUri(),
    )
    PermissionKind.NOTIFICATIONS -> null
}

    /** True when Android can resolve the deep link for this access. */
fun canOpenSettings(context: Context, kind: PermissionKind): Boolean {
    val intent = settingsIntentFor(kind, context.packageName) ?: return false
    return context.packageManager.resolveActivity(intent, 0) != null ||
        context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
}

/** Opens Settings only when Android resolves the deep link; returns whether it was opened. */
fun openSettings(context: Context, kind: PermissionKind): Boolean {
    val intent = settingsIntentFor(kind, context.packageName) ?: return false
    if (!canOpenSettings(context, kind)) {
        return false
    }
    return try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (error: ActivityNotFoundException) {
        false
    } catch (error: SecurityException) {
        false
    }
}

/** Package the overlay link is scoped to, exposed for tests. */
internal fun overlayUri(packageName: String): Uri = "package:$packageName".toUri()
