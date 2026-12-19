package com.arvex.gaming.core.data.permission

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.net.toUri
import com.arvex.gaming.core.domain.permission.PermissionSettingsDestination

/**
 * One resolved Settings intent and whether Android would open the safe app-details fallback
 * instead of the intended special-access screen.
 */
data class ResolvedSettingsIntent(
    val intent: Intent,
    val isAppDetailsFallback: Boolean,
)

/**
 * Builds and opens Android Settings destinations for permission and special-access flows.
 *
 * Each destination is tried with its specific public action first, then a safe app-details
 * fallback. An intent is launched only when Android resolves it. Failures from
 * [ActivityNotFoundException] or [SecurityException] are reported as `false`, never as a denial
 * or a grant. Opening a screen proves nothing; callers must re-read actual authorization after
 * returning. No direct battery-optimization request intent is ever built.
 *
 * Platform limits that callers must not hide:
 * - On Android 10 and lower, the `package:` data URI can request a package-specific overlay
 *   screen, but Android 11 (API 30) and later deliberately ignore it and show the general
 *   "Display over other apps" list instead. Package-scoped navigation is therefore not guaranteed.
 * - [resolveSettingsIntent] reports [ResolvedSettingsIntent.isAppDetailsFallback] so a caller can
 *   tell the intended special-access action apart from the general app-details page.
 * - An intent resolving does not prove that the OEM exposes the expected authorization controls,
 *   and a successful launch does not mean the access was granted. The live status read after
 *   returning is the only authorization evidence.
 */
object AndroidPermissionSettings {

    fun primaryIntent(destination: PermissionSettingsDestination, packageName: String): Intent =
        when (destination) {
            PermissionSettingsDestination.USAGE_ACCESS ->
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermissionSettingsDestination.OVERLAY -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                "package:$packageName".toUri(),
            )
            PermissionSettingsDestination.APP_NOTIFICATIONS -> Intent(
                Settings.ACTION_APP_NOTIFICATION_SETTINGS,
            ).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            PermissionSettingsDestination.BATTERY_OPTIMIZATION ->
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }

    /** Safe fallback that always scopes to this app's system details page. */
    fun appDetailsIntent(packageName: String): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:$packageName".toUri(),
    )

    fun candidateIntents(destination: PermissionSettingsDestination, packageName: String): List<Intent> =
        listOf(primaryIntent(destination, packageName), appDetailsIntent(packageName))

    /**
     * First resolvable intent for [destination], or `null` when this device offers none.
     * The result records whether the intended action resolved or the app-details fallback did.
     */
    fun resolveSettingsIntent(
        destination: PermissionSettingsDestination,
        packageManager: PackageManager,
        packageName: String,
    ): ResolvedSettingsIntent? {
        val primary = primaryIntent(destination, packageName)
        if (isResolvable(primary, packageManager)) {
            return ResolvedSettingsIntent(primary, isAppDetailsFallback = false)
        }
        val fallback = appDetailsIntent(packageName)
        if (isResolvable(fallback, packageManager)) {
            return ResolvedSettingsIntent(fallback, isAppDetailsFallback = true)
        }
        return null
    }

    fun canOpen(context: Context, destination: PermissionSettingsDestination): Boolean =
        resolveSettingsIntent(destination, context.packageManager, context.packageName) != null

    /**
     * Opens the resolved Settings screen. Returns whether an intent was started; this is not
     * evidence that any permission changed. The caller must re-read status after returning.
     */
    fun open(context: Context, destination: PermissionSettingsDestination): Boolean {
        val resolved = resolveSettingsIntent(
            destination,
            context.packageManager,
            context.packageName,
        ) ?: return false
        return try {
            resolved.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(resolved.intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun isResolvable(intent: Intent, packageManager: PackageManager): Boolean =
        intent.resolveActivity(packageManager) != null ||
            packageManager.queryIntentActivities(intent, 0).isNotEmpty()
}
