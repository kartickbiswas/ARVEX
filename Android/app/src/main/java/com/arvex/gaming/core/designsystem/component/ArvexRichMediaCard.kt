package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * Rich game card for Discover and Suggested Games: artwork, title, optional description, optional
 * category and optional status.
 *
 * It is the only card allowed to show user-facing game text (Design System §7, §8). It never shows
 * a price, a discount, an advertisement or any fabricated availability; the caller supplies only
 * verified content.
 *
 * @param artwork decoded artwork, or `null` to show the approved fallback.
 * @param onClick optional tap action; when set the whole card is one button.
 */
@Composable
fun ArvexRichMediaCard(
    title: String,
    modifier: Modifier = Modifier,
    artwork: Painter? = null,
    description: String? = null,
    category: String? = null,
    statusLabel: String? = null,
    statusTone: ArvexStatusTone = ArvexStatusTone.Neutral,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(ArvexSpacing.medium)
    val interactiveModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick, role = Role.Button)
    } else {
        Modifier
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ArvexColors.surface,
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .then(interactiveModifier)
                .semantics(mergeDescendants = true) {},
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ArvexSpacing.extraSmall),
            ) {
                val artworkShape = RoundedCornerShape(ArvexSpacing.small)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(artworkShape)
                        .background(ArvexColors.surfaceElevated),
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

            Column(
                modifier = Modifier.padding(
                    start = ArvexSpacing.medium,
                    end = ArvexSpacing.medium,
                    bottom = ArvexSpacing.medium,
                ),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
            ) {
                if (category != null || statusLabel != null) {
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = ArvexSpacing.extraSmall),
                    ) {
                        if (category != null) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (statusLabel != null) {
                            ArvexStatusChip(label = statusLabel, tone = statusTone)
                        }
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Preview(name = "Rich media card compact", widthDp = 360, showBackground = true)
@Composable
private fun ArvexRichMediaCardPreview() {
    ARVEXTheme {
        ArvexRichMediaCard(
            title = stringResource(R.string.preview_game_name),
            description = stringResource(R.string.preview_game_description),
            category = stringResource(R.string.preview_game_category),
            statusLabel = stringResource(R.string.preview_status_available),
            statusTone = ArvexStatusTone.Success,
            onClick = {},
            modifier = Modifier.padding(ArvexSpacing.large),
        )
    }
}
