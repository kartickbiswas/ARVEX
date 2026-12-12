package com.arvex.gaming.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * ARVEX corner radii, mapped onto the Material 3 shape scale.
 *
 * Source of truth: Docs/ARVEX-Design-System.md §5. Do not introduce arbitrary radii;
 * use the nearest role.
 */
val ArvexShapes: Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // small chips, indicators
    small = RoundedCornerShape(8.dp),        // inputs, compact surfaces
    medium = RoundedCornerShape(12.dp),      // game tiles, cards
    large = RoundedCornerShape(16.dp),       // sheets, dialogs
    extraLarge = RoundedCornerShape(28.dp),  // large modal surfaces
)

/** Full 50% radius for pills and avatars. */
val ArvexPillShape: Shape = CircleShape
