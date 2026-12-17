package com.arvex.gaming.core.data.onboarding

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.arvex.gaming.core.domain.PermissionKind
import com.arvex.gaming.core.domain.PermissionState
import com.arvex.gaming.core.domain.PermissionStatus
import com.arvex.gaming.core.domain.PermissionStatusSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads real optional-access states from Android. It declares and requests nothing.
 *
 * - Usage Access: AppOps `OPSTR_GET_USAGE_STATS`; on `MODE_DEFAULT` the permission check decides.
 * - Overlay: only [Settings.canDrawOverlays] is reliable.
 * - Notifications: runtime permission on API 33+; below that Android has no such switch, so the
 *   state is [PermissionState.Unsupported], never a guessed grant.
 */
class AndroidPermissionStatusSource(
    context: Context,
) : PermissionStatusSource {

    private val appContext: Context = context.applicationContext

    override suspend fun status(kind: PermissionKind): PermissionStatus = withContext(Dispatchers.IO) {
        val state = when (kind) {
            PermissionKind.USAGE_ACCESS -> usageAccessState()
            PermissionKind.DRAW_OVER_OTHER_APPS -> overlayState()
            PermissionKind.NOTIFICATIONS -> notificationsState()
        }
        PermissionStatus(kind = kind, state = state)
    }

    private fun usageAccessState(): PermissionState {
        val ops = appContext.getSystemService(AppOpsManager::class.java) ?: return PermissionState.Unavailable
        val mode = ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            appContext.packageName,
        )
        return when (mode) {
            AppOpsManager.MODE_ALLOWED -> PermissionState.Granted
            AppOpsManager.MODE_IGNORED, AppOpsManager.MODE_ERRORED -> PermissionState.NotGranted
            else -> {
                // MODE_DEFAULT (and any unknown mode): the manifest permission decides.
                val granted = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.PACKAGE_USAGE_STATS,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) PermissionState.Granted else PermissionState.NotGranted
            }
        }
    }

    private fun overlayState(): PermissionState =
        if (Settings.canDrawOverlays(appContext)) {
            PermissionState.Granted
        } else {
            PermissionState.NotGranted
        }

    private fun notificationsState(): PermissionState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return PermissionState.Unsupported
        }
        val granted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        return if (granted) PermissionState.Granted else PermissionState.NotGranted
    }
}
