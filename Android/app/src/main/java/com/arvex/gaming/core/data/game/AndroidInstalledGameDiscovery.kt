package com.arvex.gaming.core.data.game

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides

/**
 * Reads launchable applications from Android and hands them to the pure game classifier.
 *
 * Only the approved launcher query is used:
 * `Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER)` through `queryIntentActivities()`. No
 * permission, no `QUERY_ALL_PACKAGES`, no usage access.
 *
 * `MATCH_DISABLED_COMPONENTS` is added so a disabled app can be reported as
 * `GameAvailability.DISABLED` instead of vanishing from the result. Disabled apps are never launched.
 *
 * Package metadata comes from each `ResolveInfo`; the scan makes one query and performs no
 * per-package lookup. An app removed after the query therefore cannot break the scan; its launch
 * target is validated again by the future launch layer.
 *
 * @param allowlist curated games that omit `CATEGORY_GAME`; empty by default.
 */
class AndroidInstalledGameDiscovery(
    private val packageManager: PackageManager,
    allowlist: GameAllowlist = GameAllowlist.Empty,
) : InstalledGameDiscovery {
    private val mapper = LauncherGameMapper(allowlist)

    /**
     * Runs one discovery scan.
     *
     * @param overrides user add/hide decisions keyed by package. Persistence is not part of this
     *   layer; the caller supplies a snapshot.
     * @throws nothing. Query failures become [GameDiscoveryResult.Failed]; unusable package
     *   metadata is counted, not thrown.
     */
    override fun discover(
        overrides: Map<PackageName, UserGameOverrides>,
    ): GameDiscoveryResult {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.MATCH_DISABLED_COMPONENTS,
            )
        } catch (exception: SecurityException) {
            return GameDiscoveryResult.Failed(GameDiscoveryFailure.SECURITY_RESTRICTED)
        } catch (exception: RuntimeException) {
            return GameDiscoveryResult.Failed(GameDiscoveryFailure.QUERY_FAILED)
        }

        // MATCH_DISABLED_COMPONENTS can return many activities per package; read each app label
        // once per scan instead of once per activity.
        val labelsByPackage = mutableMapOf<String, String?>()
        return mapper.map(resolved.mapNotNull { snapshotOrNull(it, labelsByPackage) }, overrides)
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
