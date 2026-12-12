package com.arvex.gaming.core.data.game

import android.content.pm.PackageManager
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameCandidateResult
import com.arvex.gaming.core.domain.GameCandidateSource
import com.arvex.gaming.core.model.PackageName
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lists installed launcher apps that are not already in the ARVEX library.
 *
 * It reuses [LauncherAppQuery], so this is not a second discovery system: exactly the same single
 * `MAIN` + `CATEGORY_LAUNCHER` query, the same package-visibility limits and the same
 * representative-activity rule as the library scan. The only difference is the output: the library
 * keeps classified games, while this keeps everything the user could add.
 *
 * An app is offered only when it has a usable launch target, because an app that cannot be opened
 * cannot be a game. A package already in the library is never offered again.
 *
 * @param alwaysExcluded packages that can never be a game on this device, such as ARVEX itself.
 * @param dispatcher keeps the launcher query off the main thread.
 */
class AndroidGameCandidateSource(
    packageManager: PackageManager,
    private val alwaysExcluded: Set<PackageName> = emptySet(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : GameCandidateSource {

    private val launcherQuery = LauncherAppQuery(packageManager)

    override suspend fun candidates(
        excluding: Set<PackageName>,
    ): GameCandidateResult = withContext(dispatcher) {
        when (val outcome = launcherQuery.query()) {
            is LauncherQueryOutcome.Failed -> GameCandidateResult.Failed(outcome.reason)
            is LauncherQueryOutcome.Apps -> GameCandidateResult.Available(
                outcome.snapshots.toCandidates(excluding + alwaysExcluded),
            )
        }
    }
}

/**
 * Groups snapshots by package, keeps one representative per package, and drops anything that cannot
 * be added: an unusable package identifier, a missing launch target, or a package that is already
 * in the library.
 */
internal fun List<LauncherAppSnapshot>.toCandidates(
    excluded: Set<PackageName>,
): List<GameCandidate> = groupBy { it.packageName }
    .mapNotNull { (_, activities) ->
        val chosen = activities.minWithOrNull(launcherActivityPreference) ?: return@mapNotNull null
        val packageName = chosen.packageNameOrNull() ?: return@mapNotNull null
        if (packageName in excluded) return@mapNotNull null
        if (!chosen.hasUsableLaunchTarget(packageName)) return@mapNotNull null

        GameCandidate(
            packageName = packageName,
            displayName = gameDisplayName(chosen.label, packageName),
            availability = chosen.availability(packageName),
        )
    }
    .sortedWith(
        compareBy<GameCandidate> { it.displayName.lowercase(Locale.ROOT) }
            .thenBy { it.packageName.value },
    )
