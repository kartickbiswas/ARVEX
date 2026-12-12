package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName

/**
 * Curated list of game packages that do not declare `ApplicationInfo.CATEGORY_GAME`.
 *
 * The list is deliberately small and versioned with the app. It is **curated and incomplete**: a
 * package that is absent is not a non-game, and a package that is present was added from verified
 * evidence, never from a guess.
 *
 * Rules for maintaining the list:
 * - Add a package only after verifying that it really is a game.
 * - Never add emulator front-ends, streaming clients or store apps.
 * - Keep entries sorted so a diff is readable.
 * - The default list is empty. A seed of known games needs explicit owner approval; Task 1.8C does
 *   not seed it.
 *
 * Construction validates every identifier and removes duplicates, so a repeated entry cannot change
 * behaviour. There is no remote update path.
 */
class GameAllowlist private constructor(
    val packages: Set<PackageName>,
) {
    val size: Int get() = packages.size

    fun contains(packageName: PackageName): Boolean = packageName in packages

    companion object {
        /** The approved starting point: no curated entries yet. */
        val Empty: GameAllowlist = GameAllowlist(emptySet())

        /**
         * Builds an allowlist from raw package names.
         *
         * @throws IllegalArgumentException when any value is not a valid Android package name.
         */
        fun of(vararg packageNames: String): GameAllowlist = of(packageNames.asList())

        /** @see of */
        fun of(packageNames: Iterable<String>): GameAllowlist =
            GameAllowlist(packageNames.map(::PackageName).toSet())

        /** Builds an allowlist from already validated package names. */
        fun ofPackages(packageNames: Iterable<PackageName>): GameAllowlist =
            GameAllowlist(packageNames.toSet())
    }
}
