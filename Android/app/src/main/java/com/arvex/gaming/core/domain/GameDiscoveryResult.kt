package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.Game

/**
 * Outcome of one installed-game scan.
 *
 * A scan that ran correctly and found no games is [Discovered] with an empty list; that is a valid
 * state, not an error. A failure that prevented the query is [Failed], so callers cannot mistake a
 * broken scan for an empty library.
 *
 * The result never carries the full installed-app inventory: only classified games and counts.
 */
sealed interface GameDiscoveryResult {

    /**
     * @param games classified games, sorted by display name and then package name. A game can still
     *   be unavailable; see `Game.availability`.
     * @param excludedPackageCount visible launchable packages that the classifier rejected.
     * @param invalidMetadataCount packages skipped because their metadata could not be used, for
     *   example an invalid package identifier.
     */
    data class Discovered(
        val games: List<Game>,
        val excludedPackageCount: Int,
        val invalidMetadataCount: Int,
    ) : GameDiscoveryResult

    /** The scan could not run. [reason] says why. */
    data class Failed(val reason: GameDiscoveryFailure) : GameDiscoveryResult
}

/** Why a scan failed. */
enum class GameDiscoveryFailure {
    /** The system refused the package query; package visibility may be restricted. */
    SECURITY_RESTRICTED,

    /** The package manager threw while running the launcher query. */
    QUERY_FAILED,
}
