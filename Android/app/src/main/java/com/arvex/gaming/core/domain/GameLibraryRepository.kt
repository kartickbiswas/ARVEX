package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.Game
import kotlinx.coroutines.flow.Flow

/**
 * Observable state of the current installed-game library.
 *
 * The contract is UI-neutral: it carries domain games and failure reasons only. A future Game Space
 * ViewModel maps it to a screen state.
 *
 * Every failure keeps its own type. A failed scan is never an empty [Content], and an unreadable
 * override store is never an empty override set.
 */
sealed interface GameLibraryState {

    /** No library has been produced yet. This is the only state that means "not finished". */
    data object Loading : GameLibraryState

    /**
     * A completed scan. [games] can be empty; that is a valid library, not an error.
     *
     * @param games one entry per package, already sorted by display name then package name. A hidden
     *   package is never present.
     * @param excludedPackageCount launchable packages the classifier rejected.
     * @param invalidMetadataCount packages skipped because their metadata was unusable.
     */
    data class Content(
        val games: List<Game>,
        val excludedPackageCount: Int,
        val invalidMetadataCount: Int,
    ) : GameLibraryState

    /** The scan could not run. [reason] says why. */
    data class DiscoveryFailed(val reason: GameDiscoveryFailure) : GameLibraryState

    /**
     * The persisted user decisions could not be read.
     *
     * The library is unknown in this state. It must not be shown as empty, because the user's hidden
     * games cannot be applied without the decisions.
     */
    data object OverridesFailed : GameLibraryState
}

/**
 * Produces the current game library from installed apps and the user's persisted decisions.
 *
 * The returned flow reacts to override changes and keeps the latest snapshot. Discovery runs only
 * on the first observation, on an explicit [refresh], and when a decision changes; it never polls.
 *
 * Errors are values in [GameLibraryState], not exceptions on the flow.
 */
interface GameLibraryRepository {

    /**
     * Current library state.
     *
     * The first value is [GameLibraryState.Loading]; later values are the result of a scan with the
     * latest override snapshot.
     */
    val library: Flow<GameLibraryState>

    /**
     * Requests a new scan with the latest decisions, for example after the user returns to the
     * screen. Repeated requests are conflated and never run two scans at the same time.
     */
    fun refresh()
}
