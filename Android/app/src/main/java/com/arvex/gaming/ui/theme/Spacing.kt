package com.arvex.gaming.ui.theme

import androidx.compose.ui.unit.dp

/**
 * ARVEX spacing and dimension tokens on the 4 dp grid.
 *
 * Source of truth: Docs/ARVEX-Design-System.md §5. Screen padding is expressed per width
 * class and applied by the adaptive shell together with window insets; it is not a
 * per-screen decision.
 */
object ArvexSpacing {
    val none = 0.dp
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 12.dp
    val large = 16.dp

    /** Gap between major sections (for example the five Home sections). */
    val extraLarge = 24.dp

    val extraExtraLarge = 32.dp
    val huge = 48.dp

    /** Screen horizontal padding per width class, before window insets. */
    val screenCompact = 16.dp
    val screenMedium = 24.dp
    val screenExpanded = 32.dp

    /** Minimum interactive target. Never shrink a touch target below this. */
    val minTouchTarget = 48.dp

    /** Focus indicator: 2 dp ring with a 1 dp offset from the component edge. */
    val focusRingWidth = 2.dp
    val focusRingOffset = 1.dp
}
