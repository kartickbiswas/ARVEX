package com.arvex.gaming.core.data.permission

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Reads Android permission and special-access signals through public, unprivileged APIs.
 *
 * It reads only: no permission request, no Settings launch, no overlay, no service, no
 * notification channel, no usage-history query, and no battery-setting change.
 */
class AndroidContextPermissionProbe(context: Context) : PermissionPlatformProbe {

    private val appContext: Context = context.applicationContext

    override val apiLevel: Int = Build.VERSION.SDK_INT

    override fun usageAccessMode(): ProbeResult<UsageAccessMode> {
        val ops = appContext.getSystemService(AppOpsManager::class.java)
            ?: return ProbeResult.ServiceUnavailable
        return try {
            val mode = ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                appContext.packageName,
            )
            val mapped = when (mode) {
                AppOpsManager.MODE_ALLOWED -> UsageAccessMode.ALLOWED
                AppOpsManager.MODE_IGNORED -> UsageAccessMode.IGNORED
                AppOpsManager.MODE_ERRORED -> UsageAccessMode.ERRORED
                AppOpsManager.MODE_DEFAULT -> UsageAccessMode.DEFAULT
                else -> UsageAccessMode.OTHER
            }
            ProbeResult.Observed(mapped)
        } catch (_: SecurityException) {
            ProbeResult.Failed
        } catch (_: Exception) {
            ProbeResult.Failed
        }
    }

    override fun isUsageStatsPermissionGranted(): ProbeResult<Boolean> =
        permissionGranted(Manifest.permission.PACKAGE_USAGE_STATS)

    override fun canDrawOverlays(): ProbeResult<Boolean> = try {
        ProbeResult.Observed(Settings.canDrawOverlays(appContext))
    } catch (_: SecurityException) {
        ProbeResult.Failed
    } catch (_: Exception) {
        ProbeResult.Failed
    }

    override fun isRuntimePermissionGranted(permission: String): ProbeResult<Boolean> =
        permissionGranted(permission)

    override fun areNotificationsEnabled(): ProbeResult<Boolean> {
        val manager = appContext.getSystemService(NotificationManager::class.java)
            ?: return ProbeResult.ServiceUnavailable
        return try {
            ProbeResult.Observed(manager.areNotificationsEnabled())
        } catch (_: SecurityException) {
            ProbeResult.Failed
        } catch (_: Exception) {
            ProbeResult.Failed
        }
    }

    override fun isIgnoringBatteryOptimizations(): ProbeResult<Boolean> {
        val power = appContext.getSystemService(PowerManager::class.java)
            ?: return ProbeResult.ServiceUnavailable
        return try {
            ProbeResult.Observed(power.isIgnoringBatteryOptimizations(appContext.packageName))
        } catch (_: SecurityException) {
            ProbeResult.Failed
        } catch (_: Exception) {
            ProbeResult.Failed
        }
    }

    private fun permissionGranted(permission: String): ProbeResult<Boolean> = try {
        val granted = ContextCompat.checkSelfPermission(appContext, permission) ==
            PackageManager.PERMISSION_GRANTED
        ProbeResult.Observed(granted)
    } catch (_: SecurityException) {
        ProbeResult.Failed
    } catch (_: Exception) {
        ProbeResult.Failed
    }
}
