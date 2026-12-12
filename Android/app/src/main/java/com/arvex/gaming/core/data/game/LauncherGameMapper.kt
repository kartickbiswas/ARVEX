package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.domain.GameClassification
import com.arvex.gaming.core.domain.GameClassifier
import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameLaunchComponent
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
            val packageName = try {
                PackageName(rawPackage)
            } catch (exception: IllegalArgumentException) {
                invalid++
                return@forEach
            }

            val chosen = candidates.minWithOrNull(
                compareBy<LauncherAppSnapshot> { !it.applicationEnabled || !it.activityEnabled }
                    .thenBy { it.activityName },
            ) ?: run {
                invalid++
                return@forEach
            }

            val component = chosen.launchComponentOrNull(packageName)
            val availability = when {
                !chosen.applicationEnabled || !chosen.activityEnabled -> GameAvailability.DISABLED
                component == null -> GameAvailability.LAUNCH_TARGET_MISSING
                else -> GameAvailability.AVAILABLE
            }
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
                    displayName = displayNameFor(chosen, packageName),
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

    /**
     * A blank or whitespace activity name cannot be launched, and [GameLaunchComponent] would reject
     * it. Returning `null` records the missing target instead of failing the whole scan.
     */
    private fun LauncherAppSnapshot.launchComponentOrNull(
        packageName: PackageName,
    ): GameLaunchComponent? {
        if (activityName.isBlank() || activityName.any(Char::isWhitespace)) return null
        return GameLaunchComponent(packageName = packageName, activityName = activityName)
    }

    /** Localized label, trimmed; falls back to the last package segment when it is missing. */
    private fun displayNameFor(snapshot: LauncherAppSnapshot, packageName: PackageName): String {
        val trimmed = snapshot.label?.trim().orEmpty()
        return trimmed.ifEmpty { packageName.value.substringAfterLast('.') }
    }
}
