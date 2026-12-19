package com.arvex.gaming.core.data.permission

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/** Reads the installed manifest's requested permissions for request-eligibility checks. */
object PermissionManifest {

    private const val NONE = 0

    fun declaredPermissions(context: Context): Set<String> = try {
        val packageManager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        info.requestedPermissions?.toSet().orEmpty()
    } catch (_: PackageManager.NameNotFoundException) {
        emptySet()
    } catch (_: Exception) {
        emptySet()
    }
}
