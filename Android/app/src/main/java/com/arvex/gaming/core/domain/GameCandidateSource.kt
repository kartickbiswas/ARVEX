package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.PackageName

/**
 * One installed launcher application that is not currently in the ARVEX library.
 *
 * It carries no Android type: the presentation layer only needs a name to show and a validated
 * package name to pass to [UserGameOverridesRepository.add].
 *
 * @property availability the state of the app's own launch target, so the picker can say that an
 *   app is installed but disabled.
 */
data class GameCandidate(
    val packageName: PackageName,
    val displayName: String,
    val availability: GameAvailability,
)

/** Result of reading the add-game candidates. A failed query is never an empty list. */
sealed interface GameCandidateResult {
    data class Available(val candidates: List<GameCandidate>) : GameCandidateResult

    data class Failed(val reason: GameDiscoveryFailure) : GameCandidateResult
}

/**
 * Lists the installed apps a user can add to the ARVEX library.
 *
 * This is deliberately not a second discovery system: the Android implementation reads the same
 * single launcher query as [InstalledGameDiscovery]. A candidate is only listed when the app has a
 * usable launcher activity, because an app without a launch target cannot be a game.
 */
interface GameCandidateSource {
    /**
     * @param excluding packages already in the library, so the picker never offers a duplicate.
     * @throws nothing. A query failure is reported as [GameCandidateResult.Failed].
     */
    suspend fun candidates(excluding: Set<PackageName>): GameCandidateResult
}
