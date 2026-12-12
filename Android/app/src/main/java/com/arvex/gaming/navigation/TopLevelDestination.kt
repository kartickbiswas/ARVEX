package com.arvex.gaming.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.arvex.gaming.R

/**
 * The five approved top-level destinations, in approved order (ADR 0008; `.pi/APPEND_SYSTEM.md`).
 *
 * This is the single source of truth for destination identity, user-visible labels and icons.
 * Navigation bars, rails and the navigation graph are expected to derive from [entries] rather than
 * repeating destination definitions.
 *
 * The model is deliberately independent of Compose and of the navigation library: destinations are
 * identified by the stable [route] strings used by `NavHost` in this phase, which keeps it testable
 * on the host JVM and ready for a later migration to typed routes.
 *
 * @property id stable, machine-readable identifier used by tests, logging and analytics.
 * @property route stable navigation route; changing a published value is a breaking change.
 * @property labelRes full destination label, used as the destination title and in the rail.
 * @property compactLabelRes label for width-constrained navigation such as the compact bottom bar.
 * @property iconRes vector drawable hosting the destination glyph.
 * @property iconKey stable identifier of the glyph, recorded alongside [iconRes].
 */
enum class TopLevelDestination(
    val id: String,
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:StringRes val compactLabelRes: Int,
    @param:DrawableRes val iconRes: Int,
    val iconKey: String,
) {
    Home(
        id = "home",
        route = "arvex.home",
        labelRes = R.string.destination_home,
        compactLabelRes = R.string.destination_home,
        iconRes = R.drawable.arvex_nav_home,
        iconKey = "house",
    ),
    GameSpace(
        id = "game_space",
        route = "arvex.game_space",
        labelRes = R.string.destination_game_space,
        compactLabelRes = R.string.destination_game_space_compact,
        iconRes = R.drawable.arvex_nav_gamepad,
        iconKey = "gamepad-2",
    ),
    Portal(
        id = "portal",
        route = "arvex.portal",
        labelRes = R.string.destination_portal,
        compactLabelRes = R.string.destination_portal,
        iconRes = R.drawable.arvex_nav_portal,
        iconKey = "monitor",
    ),
    Store(
        id = "store",
        route = "arvex.store",
        labelRes = R.string.destination_store,
        compactLabelRes = R.string.destination_store,
        iconRes = R.drawable.arvex_nav_store,
        iconKey = "shopping-bag",
    ),
    Tools(
        id = "tools",
        route = "arvex.tools",
        labelRes = R.string.destination_tools,
        compactLabelRes = R.string.destination_tools,
        iconRes = R.drawable.arvex_nav_tools,
        iconKey = "wrench",
    ),
    ;

    companion object {
        /** Destination shown first when the app starts; Home is the approved start destination. */
        val startDestination: TopLevelDestination = Home

        /** Looks up a destination by its [id], or `null` when no destination matches. */
        fun fromId(id: String): TopLevelDestination? = entries.firstOrNull { it.id == id }

        /** Looks up a destination by its navigation [route], or `null` when no destination matches. */
        fun fromRoute(route: String?): TopLevelDestination? = entries.firstOrNull { it.route == route }
    }
}
