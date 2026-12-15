package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName

/**
 * One curated suggestion from the local, bundled catalog.
 *
 * The catalog is editorial, not personalized: nothing is ranked from user behaviour and nothing is
 * sponsored. [packageName] is the verified Android package when the game is available on Android;
 * it is used only to hide a suggestion the user already has, never to launch the game.
 *
 * [officialUrl] must be an HTTPS address on the game's official site. It is the only tap target of
 * a suggestion; no price, availability or store offer is implied.
 *
 * [artworkKey] names a bundled artwork asset when ARVEX holds a licence or permission for it. It is
 * `null` when no artwork is cleared, and the card then draws an intentional typographic fallback.
 * A key is never a network address: there is no runtime artwork API (ADR 0010).
 */
data class SuggestedGame(
    val id: String,
    val title: String,
    val platformId: PlatformId,
    val genre: String,
    val packageName: PackageName?,
    val officialUrl: String,
    val artworkKey: String? = null,
) {
    init {
        require(id.isNotBlank()) { "A suggestion needs a stable id." }
        require(title.isNotBlank()) { "A suggestion needs a title." }
        require(genre.isNotBlank()) { "A suggestion needs a genre." }
        require(officialUrl.startsWith("https://")) {
            "A suggestion destination must be an HTTPS official site."
        }
    }
}

/**
 * A local catalog of real games with verified official destinations.
 *
 * There is no network call, no account, no recommendation service and no sponsored placement. The
 * catalog can be replaced or extended without changing the Home UI.
 */
interface SuggestedGameCatalog {
    val games: List<SuggestedGame>
}
