package com.arvex.gaming.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/*
 * ARVEX color tokens.
 *
 * Source of truth: Docs/ARVEX-Design-System.md §3.
 * `primary` (#C81E2E) and `accentText` (#F26B78) are PROVISIONAL brand values until the
 * official brand assets are reviewed (ADR 0003). Change them here only.
 *
 * The raw constants are the single source for both the Material 3 scheme and the extended
 * ArvexColors token API, so the two can never drift apart.
 */

internal val ArvexBackground = Color(0xFF0A0A0C)
internal val ArvexSurface = Color(0xFF121215)
internal val ArvexSurfaceElevated = Color(0xFF1A1A1F)
internal val ArvexOutline = Color(0xFF2A2A31)
internal val ArvexOutlineStrong = Color(0xFF71717A)
internal val ArvexCrimson = Color(0xFFC81E2E)
internal val ArvexOnCrimson = Color(0xFFFFFFFF)
internal val ArvexCrimsonContainer = Color(0xFF3A0D12)
internal val ArvexOnCrimsonContainer = Color(0xFFFFD9DC)
internal val ArvexAccentText = Color(0xFFF26B78)
internal val ArvexTextPrimary = Color(0xFFF4F4F5)
internal val ArvexTextSecondary = Color(0xFFA1A1AA)
internal val ArvexTextDisabled = Color(0xFF6B6B73)
internal val ArvexSuccess = Color(0xFF3FB950)
internal val ArvexWarning = Color(0xFFD29922)
internal val ArvexError = Color(0xFFF85149)

/**
 * Branded dark-only Material 3 [ColorScheme].
 *
 * Every role is set explicitly so no Material baseline (template purple) color can leak
 * into a component. The scheme is fixed: it is never derived from the wallpaper or the
 * system light/dark setting (ADR 0003).
 *
 * Two mappings need to be read deliberately:
 * - [ColorScheme.outline] is the stronger interactive boundary (`outlineStrong`, #71717A,
 *   4.09:1 on the app background). Material 3 defines it as the boundary color that adds
 *   contrast for accessibility; text fields and other strong boundaries use it.
 * - [ColorScheme.outlineVariant] is the subtle decorative boundary (`outline`, #2A2A31,
 *   1.31:1 on the app surface). Material 3 uses it for dividers and low-emphasis outlines;
 *   it is never a focus indicator.
 * - `primary` is a fill/indicator color only. Text that must reach 4.5:1 uses
 *   [ColorScheme.secondary], which maps to the accessible `accentText` token.
 */
val ArvexColorScheme: ColorScheme = darkColorScheme(
    primary = ArvexCrimson,
    onPrimary = ArvexOnCrimson,
    primaryContainer = ArvexCrimsonContainer,
    onPrimaryContainer = ArvexOnCrimsonContainer,
    inversePrimary = ArvexCrimson,

    // No third hue exists in the approved palette: the accessible accent doubles as the
    // tertiary accent so unthemed components stay inside the crimson identity.
    secondary = ArvexAccentText,
    onSecondary = ArvexBackground,
    secondaryContainer = ArvexCrimsonContainer,
    onSecondaryContainer = ArvexOnCrimsonContainer,
    tertiary = ArvexAccentText,
    onTertiary = ArvexBackground,
    tertiaryContainer = ArvexCrimsonContainer,
    onTertiaryContainer = ArvexOnCrimsonContainer,

    background = ArvexBackground,
    onBackground = ArvexTextPrimary,
    surface = ArvexSurface,
    onSurface = ArvexTextPrimary,
    surfaceVariant = ArvexSurfaceElevated,
    onSurfaceVariant = ArvexTextSecondary,
    surfaceTint = ArvexCrimson,
    inverseSurface = ArvexTextPrimary,
    inverseOnSurface = ArvexBackground,

    error = ArvexError,
    onError = ArvexBackground,
    errorContainer = ArvexCrimsonContainer,
    onErrorContainer = ArvexOnCrimsonContainer,

    outline = ArvexOutlineStrong,
    outlineVariant = ArvexOutline,
    scrim = Color.Black,

    // Depth is expressed with the three approved surface steps, never with shadows.
    surfaceDim = ArvexBackground,
    surfaceBright = ArvexSurfaceElevated,
    surfaceContainerLowest = ArvexBackground,
    surfaceContainerLow = ArvexSurface,
    surfaceContainer = ArvexSurface,
    surfaceContainerHigh = ArvexSurfaceElevated,
    surfaceContainerHighest = ArvexSurfaceElevated,
)

/**
 * Extended ARVEX tokens that have no dedicated Material 3 role: status colors, the
 * disabled text color, and the focus ring.
 *
 * Standard roles are consumed through `MaterialTheme.colorScheme`; these are consumed
 * through `ArvexColors`. Both read the same raw values declared above.
 */
object ArvexColors {
    /** App and window background. */
    val background = ArvexBackground

    /** Primary content on [background]. 18.00:1. */
    val onBackground = ArvexTextPrimary

    /** Cards, sheets, and navigation surfaces. */
    val surface = ArvexSurface

    /** Primary content on [surface]. 17.01:1. */
    val onSurface = ArvexTextPrimary

    /** Menus, pressed and selected containers. */
    val surfaceElevated = ArvexSurfaceElevated

    /** Metadata and supporting text. 7.30:1 on [surface]. */
    val onSurfaceVariant = ArvexTextSecondary

    /**
     * Subtle decorative boundary (Material role: `outlineVariant`). 1.31:1 on [surface]:
     * 1 dp dividers only, never an interactive boundary or a focus indicator.
     */
    val outline = ArvexOutline

    /** Strong interactive boundary (Material role: `outline`). 4.09:1 on [background]. */
    val outlineStrong = ArvexOutlineStrong

    /** Crimson fill, selected indicator, large label or icon. 3.47:1 — not body text. */
    val primary = ArvexCrimson

    /** Content on [primary]. 5.70:1. */
    val onPrimary = ArvexOnCrimson

    /** Low-emphasis crimson surface. */
    val primaryContainer = ArvexCrimsonContainer

    /** Content on [primaryContainer]. 13.01:1. */
    val onPrimaryContainer = ArvexOnCrimsonContainer

    /**
     * Crimson-family text and focus that must reach 4.5:1.
     * 6.73:1 on [background], 5.90:1 on [surfaceElevated].
     */
    val accentText = ArvexAccentText

    /** Content on [accentText]. 6.73:1. */
    val onAccentText = ArvexBackground

    /** Disabled content only. 3.54:1 on [surface]; exempt from 4.5:1 by WCAG. */
    val textDisabled = ArvexTextDisabled

    /** Available / healthy. 7.79:1 on [background]. */
    val success = ArvexSuccess

    /** Content on [success]. 7.79:1. */
    val onSuccess = ArvexBackground

    /** Degraded / limited. 7.84:1 on [background]. */
    val warning = ArvexWarning

    /** Content on [warning]. 7.84:1. */
    val onWarning = ArvexBackground

    /** Failure. 5.90:1 on [background]. */
    val error = ArvexError

    /** Content on [error]. 5.90:1. */
    val onError = ArvexBackground

    /** 2 dp focus ring; pair with [ArvexSpacing.focusRingOffset]. 6.73:1 on [background]. */
    val focusRing = ArvexAccentText
}
