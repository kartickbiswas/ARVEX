package com.arvex.gaming.core.data.game

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import com.arvex.gaming.core.domain.GameDiscoveryFailure

/** Outcome of one launcher query: either copied snapshots, or the reason the query could not run. */
internal sealed interface LauncherQueryOutcome {
    data class Apps(val snapshots: List<LauncherAppSnapshot>) : LauncherQueryOutcome

    data class Failed(val reason: GameDiscoveryFailure) : LauncherQueryOutcome
}

/**
 * The one launcher query of the app.
 *
 * The library scan and the add-game candidate list must never disagree about which apps are
 * visible, so both read exactly this class instead of building their own intent. It is still a
 * single query per call: no per-package lookup, no permission, no `QUERY_ALL_PACKAGES`.
 *
 * `MATCH_DISABLED_COMPONENTS` is added so a disabled app can be reported as
 * `GameAvailability.DISABLED` instead of vanishing. Disabled apps are never launched.
 *
 * Package metadata comes from each `ResolveInfo`; an app removed after the query therefore cannot
 * break the scan.
 */
internal class LauncherAppQuery(private val packageManager: PackageManager) {

    /** Runs the approved `MAIN` + `CATEGORY_LAUNCHER` query once. Never throws. */
    fun query(): LauncherQueryOutcome {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.MATCH_DISABLED_COMPONENTS,
            )
        } catch (exception: SecurityException) {
            return LauncherQueryOutcome.Failed(GameDiscoveryFailure.SECURITY_RESTRICTED)
        } catch (exception: RuntimeException) {
            return LauncherQueryOutcome.Failed(GameDiscoveryFailure.QUERY_FAILED)
        }

        // MATCH_DISABLED_COMPONENTS can return many activities per package; read each app label
        // once per scan instead of once per activity.
        val labelsByPackage = mutableMapOf<String, String?>()
        return LauncherQueryOutcome.Apps(
            resolved.mapNotNull { snapshotOrNull(it, labelsByPackage) },
        )
    }

    /**
     * Copies the Android values out of [resolveInfo]. Returns `null` only when the activity or its
     * application info is absent; the mapping layer counts such packages as invalid metadata.
     */
    private fun snapshotOrNull(
        resolveInfo: ResolveInfo,
        labelsByPackage: MutableMap<String, String?>,
    ): LauncherAppSnapshot? {
        val activityInfo = resolveInfo.activityInfo ?: return null
        val applicationInfo = activityInfo.applicationInfo ?: return null

        // A broken label resource must not fail the scan: fall back to the package segment.
        val packageName = activityInfo.packageName
        val label = if (labelsByPackage.containsKey(packageName)) {
            labelsByPackage[packageName]
        } else {
            val loaded = try {
                applicationInfo.loadLabel(packageManager)?.toString()
            } catch (exception: RuntimeException) {
                null
            }
            labelsByPackage[packageName] = loaded
            loaded
        }

        return LauncherAppSnapshot(
            packageName = packageName,
            activityName = activityInfo.name,
            label = label,
            category = AndroidCategoryMapping.toGameCategory(applicationInfo.category),
            applicationEnabled = applicationInfo.enabled,
            activityEnabled = activityInfo.enabled,
        )
    }
}
