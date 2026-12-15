package com.arvex.gaming.core.data.featured

import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedCatalog
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind

/**
 * The bundled featured banner content.
 *
 * Both items are ARVEX editorial content and use ARVEX-made artwork, so no publisher licence is
 * involved. Nothing here is sponsored, priced, tracked or personalized, and no item links to an
 * external site. The list is compiled into the app and works offline (ADR 0010).
 *
 * Add an item only when its artwork is either ARVEX-made or cleared for third-party app use; see
 * `Docs/ARVEX-Artwork-Licensing.md`.
 */
object BundledFeaturedCatalog : FeaturedCatalog {

    override val items: List<FeaturedItem> = listOf(
        FeaturedItem(
            id = "welcome-to-arvex",
            kind = FeaturedKind.Announcement,
            title = "Welcome to ARVEX",
            subtitle = "Your games, launch history and library in one place.",
            artworkKey = "featured_welcome",
            action = FeaturedAction.OpenGameSpace,
        ),
        FeaturedItem(
            id = "performance-center-preview",
            kind = FeaturedKind.Module,
            title = "Performance Center",
            subtitle = "Detailed monitoring is not available yet. Home already shows live device status.",
            artworkKey = "featured_performance_center",
            action = FeaturedAction.None,
        ),
    )

    init {
        require(items.map { it.id }.distinct().size == items.size) {
            "Featured item ids must be unique."
        }
    }
}
