package com.arvex.gaming.core.domain

/**
 * What a featured banner item is about.
 *
 * The banner is editorial: games, ARVEX announcements, ARVEX modules and gaming events. There is no
 * advertising kind, because no advertising is allowed (ADR 0010).
 */
enum class FeaturedKind {
    Game,
    Announcement,
    Module,
    Event,
}

/**
 * The one action a featured item may offer.
 *
 * [OpenDestination] must be an official HTTPS address. [OpenGameSpace] stays inside ARVEX. [None]
 * marks an item that is informative only: the UI must not make it look clickable.
 */
sealed interface FeaturedAction {
    data class OpenDestination(val url: String) : FeaturedAction
    data object OpenGameSpace : FeaturedAction
    data object None : FeaturedAction
}

/**
 * One editorial item in the bundled featured banner.
 *
 * [artworkKey] names a bundled ARVEX-made composition; it is never a network address. The catalog
 * is offline and deterministic, so the banner has no backend, no account and no tracking.
 *
 * @param validFromEpochMillis optional first moment the item may be shown, in UTC milliseconds.
 * @param validUntilEpochMillis optional first moment the item must be hidden again.
 */
data class FeaturedItem(
    val id: String,
    val kind: FeaturedKind,
    val title: String,
    val subtitle: String? = null,
    val artworkKey: String? = null,
    val action: FeaturedAction = FeaturedAction.None,
    val validFromEpochMillis: Long? = null,
    val validUntilEpochMillis: Long? = null,
) {
    init {
        require(id.isNotBlank()) { "A featured item needs a stable id." }
        require(title.isNotBlank()) { "A featured item needs a title." }
        require(validFromEpochMillis == null || validUntilEpochMillis == null ||
            validFromEpochMillis < validUntilEpochMillis) {
            "A featured item's validity window must not be empty."
        }
        if (action is FeaturedAction.OpenDestination) {
            require(action.url.startsWith("https://")) {
                "A featured destination must be an HTTPS address."
            }
        }
    }

    /** Whether the item may be shown at [epochMillis]. Both window ends are optional. */
    fun isVisibleAt(epochMillis: Long): Boolean {
        val from = validFromEpochMillis
        val until = validUntilEpochMillis
        return (from == null || epochMillis >= from) && (until == null || epochMillis < until)
    }
}

/**
 * A bundled editorial catalog for the featured banner.
 *
 * Implementations must return a fixed, locally bundled list. No network, no account, no analytics
 * and no sponsored entry. An empty list hides the banner completely.
 */
interface FeaturedCatalog {
    val items: List<FeaturedItem>
}
