package com.arvex.gaming.core.data.game

import android.content.pm.PackageManager
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.domain.InstalledGameDiscovery
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides

/**
 * Reads launchable applications from Android and hands them to the pure game classifier.
 *
 * Only the approved launcher query is used, through [LauncherAppQuery]:
 * `Intent(ACTION_MAIN).addCategory(CATEGORY_LAUNCHER)` with `queryIntentActivities()`. No
 * permission, no `QUERY_ALL_PACKAGES`, no usage access.
 *
 * @param allowlist curated games that omit `CATEGORY_GAME`; empty by default.
 */
class AndroidInstalledGameDiscovery(
    packageManager: PackageManager,
    allowlist: GameAllowlist = GameAllowlist.Empty,
) : InstalledGameDiscovery {
    private val mapper = LauncherGameMapper(allowlist)
    private val launcherQuery = LauncherAppQuery(packageManager)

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
    ): GameDiscoveryResult = when (val outcome = launcherQuery.query()) {
        is LauncherQueryOutcome.Apps -> mapper.map(outcome.snapshots, overrides)
        is LauncherQueryOutcome.Failed -> GameDiscoveryResult.Failed(outcome.reason)
    }
}
