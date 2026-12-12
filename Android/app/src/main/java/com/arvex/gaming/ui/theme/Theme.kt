package com.arvex.gaming.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * ARVEX theme entry point.
 *
 * Dark-only by decision (ADR 0003): there is no light scheme, no `darkTheme` switch, and no
 * dynamic color. The palette is intentionally independent of the system light/dark setting
 * and of the user's wallpaper.
 *
 * Standard Material 3 roles are read through [MaterialTheme.colorScheme]; ARVEX-specific
 * tokens (`success`, `warning`, `focusRing`, `textDisabled`, …) through [ArvexColors];
 * spacing through [ArvexSpacing]. Previews and future screens must use this composable
 * instead of constructing a `MaterialTheme` directly.
 */
@Composable
fun ARVEXTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArvexColorScheme,
        typography = ArvexTypography,
        shapes = ArvexShapes,
        content = content,
    )
}
