package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.domain.GameClassification
import com.arvex.gaming.core.domain.GameClassifier
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import java.util.Locale

/**
 * Pure mapping from launcher snapshots to classified games.
 *
 * It is separate from [AndroidInstalledGameDiscovery] so grouping, activity selection, label
 * fallback, availability and classification can be tested without Android.
 *
 * **One entry per package.** Each package is grouped by its raw package name. An app can declare
 * several launcher activities; V1 chooses one deterministically:
 * 1. prefer an enabled activity (`activityEnabled` and `applicationEnabled`),
 * 2. then the lexicographically smallest fully qualified activity class name.
 * Input order is irrelevant.
 */
internal class LauncherGameMapper(
    private val allowlist: GameAllowlist,
) {

    fun map(
        snapshots: List<LauncherAppSnapshot>,
        overrides: Map<PackageName, UserGameOverrides>,
    ): GameDiscoveryResult.Discovered {
        var excluded = 0
        var invalid = 0
        val games = mutableListOf<Game>()

        snapshots.groupBy { it.packageName }.forEach { (rawPackage, candidates) ->
            val packageName = safePackageNameOrNull(rawPackage) ?: run {
                invalid++
                return@forEach
            }

            val chosen = candidates.minWithOrNull(launcherActivityPreference) ?: run {
                invalid++
                return@forEach
            }

            val component = chosen.launchComponentOrNull(packageName)
            val availability = chosen.availability(packageName)
            val override = overrides[packageName] ?: UserGameOverrides()

            val classification = GameClassifier.classify(
                packageName = packageName,
                category = chosen.category,
                overrides = override,
                allowlist = allowlist,
                hasLauncherActivity = component != null,
            )

            when (classification) {
                is GameClassification.Game -> games += Game(
                    packageName = packageName,
                    displayName = gameDisplayName(chosen.label, packageName),
                    launchComponent = component,
                    category = chosen.category,
                    classificationSource = classification.source,
                    userOverride = override.effective,
                    availability = availability,
                )

                GameClassification.NotAGame -> excluded++
            }
        }

        return GameDiscoveryResult.Discovered(
            games = games.sortedWith(
                compareBy<Game> { it.displayName.lowercase(Locale.ROOT) }
                    .thenBy { it.packageName.value },
            ),
            excludedPackageCount = excluded,
            invalidMetadataCount = invalid,
        )
    }
}
