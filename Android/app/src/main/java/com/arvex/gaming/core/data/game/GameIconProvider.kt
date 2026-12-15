package com.arvex.gaming.core.data.game

import android.graphics.Bitmap
import com.arvex.gaming.core.model.PackageName

/**
 * How a launcher icon should be rasterised.
 *
 * [Masked] keeps the launcher's own shape, which is the system mask: a circle on many devices. It
 * is what Game Space's circular card was designed around, so Game Space keeps it.
 *
 * [FullBleed] draws an adaptive icon's background and foreground layers so the icon fills the whole
 * square, and lets the caller clip it. Home uses it with a 12 dp rounded square, so an adaptive icon
 * is never stretched and never shows a second, circular background inside the tile.
 */
enum class GameIconStyle {
    Masked,
    FullBleed,
}

/**
 * Supplies the launcher icon of an installed package as a plain [Bitmap].
 *
 * The contract lives here, in the data layer, and not in `core/domain`: it returns an Android
 * graphics object, and the domain must stay free of the framework. `Game` therefore still carries
 * no artwork, and the presentation layer is the only place that turns a [Bitmap] into something
 * Compose can draw.
 *
 * Implementations must never be called on the main thread for the actual load; the interface is
 * `suspend` so an implementation can move the work itself.
 */
interface GameIconProvider {
    /**
     * @param style the requested shape handling; the default keeps the launcher's own mask, so
     *   existing callers are unchanged.
     * @return the icon, or `null` when the package is gone, has no icon, or the icon could not be
     *   read. Returning `null` is normal: the caller shows the approved fallback artwork.
     * @throws nothing for missing or unreadable icons; cancellation is rethrown.
     */
    suspend fun icon(
        packageName: PackageName,
        style: GameIconStyle = GameIconStyle.Masked,
    ): Bitmap?
}
