package com.arvex.gaming.feature.game

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.data.game.GameIconStyle
import com.arvex.gaming.core.model.PackageName

/**
 * Loads one game tile's artwork.
 *
 * The icon is deliberately not part of a screen's `UiState`: artwork is per-tile, so a slow icon
 * recomposes only its own tile instead of rebuilding a whole screen state. [produceState] ties the
 * load to the tile's lifetime, and the provider deduplicates concurrent requests for one package.
 *
 * Shared by Game Space and Home so both screens read launcher icons through one loader.
 */
@Composable
fun rememberGameArtwork(
    iconProvider: GameIconProvider?,
    packageName: PackageName,
    style: GameIconStyle = GameIconStyle.Masked,
): Painter? {
    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        iconProvider,
        packageName,
        style,
    ) {
        value = iconProvider?.icon(packageName, style)
    }
    return remember(bitmap) { bitmap?.asImageBitmap()?.let(::BitmapPainter) }
}
