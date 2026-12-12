package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * Artwork-only game tile for Recently Played and Installed Games.
 *
 * The tile shows the game artwork, or the approved fallback glyph when artwork is missing, and
 * never a visible game name (Design System §7, §8). The game name is exposed through
 * `contentDescription`, so TalkBack names the tile.
 *
 * The image is square and clipped to the approved 12 dp medium shape. There is no inner card and
 * no border, so a row of tiles stays calm. When [onClick] is set the tile is a button with the
 * minimum 48 dp target.
 *
 * @param gameName accessible name of the game; also used as the announcement.
 * @param artwork decoded artwork, or `null` to show the fallback.
 */
@Composable
fun ArvexIconTile(
    gameName: String,
    modifier: Modifier = Modifier,
    artwork: Painter? = null,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(ArvexSpacing.medium)
    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick, role = Role.Button)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = ArvexSpacing.minTouchTarget, minHeight = ArvexSpacing.minTouchTarget)
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(ArvexColors.surfaceElevated)
            .then(interactiveModifier)
            .semantics { contentDescription = gameName },
    ) {
        if (artwork != null) {
            androidx.compose.foundation.Image(
                painter = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            ArvexFallbackArtwork()
        }
    }
}

@Preview(name = "Icon tiles", widthDp = 360, showBackground = true)
@Composable
private fun ArvexIconTilePreview() {
    ARVEXTheme {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(ArvexSpacing.large),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                ArvexSpacing.small,
            ),
        ) {
            ArvexIconTile(
                gameName = stringResource(R.string.preview_game_name),
                artwork = painterResource(R.drawable.arvex_nav_gamepad),
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            ArvexIconTile(
                gameName = stringResource(R.string.preview_game_name),
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
    }
}
