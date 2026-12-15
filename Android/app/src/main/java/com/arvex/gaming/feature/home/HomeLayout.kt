package com.arvex.gaming.feature.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * How many performance cards fit in one Home row.
 *
 * The overview is a compact dashboard, so the card count follows the available width and the
 * user's font scale rather than the device orientation:
 *
 * - four cards on a wide window at normal type;
 * - two cards on a phone in portrait, or on a wide window at large type;
 * - one card when a narrow window meets large type, so nothing is squeezed or clipped.
 *
 * Four cards are only used from 600 dp, and the font limit is stricter there because each card
 * would otherwise be too narrow for its detail line. At 840 dp and above the cards have enough
 * room for slightly larger type.
 */
internal fun homePerformanceColumns(width: Dp, fontScale: Float): Int {
    val canFitFour = (width >= 600.dp && fontScale <= 1.15f) ||
        (width >= 840.dp && fontScale <= 1.3f)
    val canFitTwo = width >= 340.dp && (fontScale <= 1.5f || width >= 600.dp)
    return when {
        canFitFour -> 4
        canFitTwo -> 2
        else -> 1
    }
}

/**
 * Height of one featured banner page.
 *
 * A banner supports the Home list, so its height is bounded in both directions: a landscape phone
 * gets a shallow strip, and a portrait phone gets a band that grows with the font scale, because the
 * copy inside it grows too. The two caps stop a large font or a tablet from turning the banner into
 * the largest thing on the screen.
 *
 * The height is a minimum, not a fixed size: the page content may grow past it when the title,
 * description and action need more room, so large text is never clipped. The cap lifts with the
 * font scale for the same reason. [FeaturedSection] passes the result as a minimum height.
 *
 * @param compactHeight whether the window is below the compact-height breakpoint (a landscape
 *   phone, for example).
 * @param fontScale the effective font scale of the window.
 */
internal fun homeBannerHeight(compactHeight: Boolean, fontScale: Float): Dp {
    val scale = fontScale.coerceIn(1f, 2f)
    return if (compactHeight) {
        (96f + 26f * scale).dp.coerceIn(112.dp, 220.dp)
    } else {
        (132f + 52f * scale).dp.coerceIn(160.dp, 340.dp)
    }
}

/**
 * Whether Recently Played and Installed Games sit next to each other.
 *
 * Both rows are icon-only and scroll horizontally, so they pair well on a medium or wider window.
 * A compact-width window keeps them stacked, because each row would otherwise show one tile.
 */
internal fun homeUsesSideBySideRows(width: Dp): Boolean = width >= 600.dp

/**
 * Vertical gap between Home sections.
 *
 * A compact-height window trades the generous gap for one that keeps more sections reachable
 * without extra scrolling; the section headings still separate the groups.
 */
internal fun homeSectionSpacing(compactHeight: Boolean): Dp =
    if (compactHeight) 16.dp else 24.dp
