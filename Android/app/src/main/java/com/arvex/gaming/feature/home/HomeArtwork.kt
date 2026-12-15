package com.arvex.gaming.feature.home

import androidx.annotation.DrawableRes
import com.arvex.gaming.R

/**
 * Bundled artwork lookups for Home.
 *
 * A key is resolved from resources compiled into the app; there is no network loader and no image
 * library. A key that has no cleared asset resolves to `null`, and the card draws its intentional
 * fallback instead of unlicensed art (ADR 0010).
 *
 * The featured banner needs no bitmap: its art panel is drawn in Compose from its `artworkKey`, so it
 * scales with the banner and cannot be cropped. No publisher artwork is cleared yet, so the
 * suggestion map is empty; add an entry only with a filled-in record in
 * `Docs/ARVEX-Artwork-Licensing.md`.
 */
internal val suggestedArtworkResources: Map<String, Int> = emptyMap()

/** Bundled suggestion artwork, or `null` when the key has no cleared asset. */
@DrawableRes
internal fun suggestedArtwork(key: String?): Int? = key?.let(suggestedArtworkResources::get)
