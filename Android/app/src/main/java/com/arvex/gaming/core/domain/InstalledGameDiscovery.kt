package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides

/**
 * One installed-game scan.
 *
 * The contract is pure Kotlin, so the game library can be tested with a fake and the domain never
 * needs `PackageManager`. The Android implementation is
 * `core/data/game/AndroidInstalledGameDiscovery`.
 *
 * The call is synchronous and may block on a binder transaction. Callers run it off the main thread.
 * It must not throw for a failed query; a broken scan is reported as
 * [GameDiscoveryResult.Failed] so a failure is never mistaken for an empty library.
 */
fun interface InstalledGameDiscovery {

    /**
     * Scans the installed launcher activities and classifies them.
     *
     * @param overrides the latest user add/hide decisions. The caller supplies one snapshot so a
     *   scan always uses the decisions that triggered it.
     */
    fun discover(
        overrides: Map<PackageName, UserGameOverrides>,
    ): GameDiscoveryResult
}
