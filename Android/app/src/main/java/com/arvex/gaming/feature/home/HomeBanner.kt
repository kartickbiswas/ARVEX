package com.arvex.gaming.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.designsystem.component.ArvexStatusChip
import com.arvex.gaming.core.designsystem.component.ArvexStatusTone
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * The featured banner: a manually swiped, local editorial carousel.
 *
 * There is no timer and no automatic advance, so a page never changes under the user's finger. A
 * page with no action is not clickable, and the dots are a small, non-interactive position marker.
 * An empty list hides the whole section.
 */
@Composable
internal fun FeaturedSection(
    items: List<FeaturedItem>,
    height: Dp,
    onAction: (FeaturedItem) -> Unit,
) {
    if (items.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { items.size })

    Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = ArvexSpacing.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .testTag(HomeFeaturedTestTag),
        ) { page ->
            FeaturedPage(
                item = items[page],
                onAction = onAction,
            )
        }

        if (items.size > 1) {
            val description = stringResource(
                R.string.home_featured_page,
                pagerState.currentPage + 1,
                items.size,
            )
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag(HomeFeaturedDotsTestTag)
                    .semantics { contentDescription = description },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.indices.forEach { index ->
                    val isCurrent = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (isCurrent) 7.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) ArvexColors.accentText else ArvexColors.outline,
                            ),
                    )
                }
            }
        }
    }
}

/**
 * One banner page: a copy column on the leading edge and a purpose-drawn art panel on the trailing
 * edge.
 *
 * The panel carries the meaning of the page: game tiles for the ARVEX library, metric bars for the
 * Performance Center. Both are drawn here, with no bitmap, so they scale with the banner height and
 * never need a scrim. When the page is too small for both, the art is dropped and the copy keeps the
 * whole width. The whole page is the action for an actionable item, so the call to action is one
 * target, not two nested ones.
 */
@Composable
private fun FeaturedPage(
    item: FeaturedItem,
    onAction: (FeaturedItem) -> Unit,
) {
    val hasAction = item.action != FeaturedAction.None
    val shape = RoundedCornerShape(ArvexSpacing.medium)
    val actionModifier = if (hasAction) {
        Modifier.clickable(role = Role.Button) { onAction(item) }
    } else {
        Modifier
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 0.dp)
            .clip(shape)
            .background(ArvexColors.surfaceElevated)
            .then(actionModifier)
            .testTag(homeFeaturedPageTestTag(item.id)),
    ) {
        val showArt = maxWidth >= 300.dp && maxHeight >= 112.dp && maxWidth >= maxHeight
        val artWidth = (maxWidth * 0.34f).coerceIn(96.dp, 240.dp)

        if (showArt) {
            FeaturedArt(
                artworkKey = item.artworkKey,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(artWidth),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(if (showArt) 0.66f else 1f)
                .padding(horizontal = ArvexSpacing.large, vertical = ArvexSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = ArvexColors.onBackground,
                maxLines = Int.MAX_VALUE,
            )
            item.subtitle?.let { subtitle ->
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArvexColors.onSurfaceVariant,
                    maxLines = Int.MAX_VALUE,
                )
            }
            when (item.action) {
                is FeaturedAction.OpenDestination -> BannerActionLabel(
                    label = stringResource(R.string.home_suggested_official_site),
                    showGlyph = false,
                )

                FeaturedAction.OpenGameSpace -> BannerActionLabel(
                    // The glyph belongs to a launch, so only the in-app action draws it.
                    label = stringResource(R.string.home_featured_action_open_games),
                    showGlyph = true,
                )

                // Informative items are labelled, never drawn as a button.
                FeaturedAction.None -> if (item.kind == FeaturedKind.Module) {
                    ArvexStatusChip(
                        label = stringResource(R.string.home_performance_center_status),
                        tone = ArvexStatusTone.Neutral,
                    )
                }
            }
        }
    }
}

/**
 * The call to action of an actionable banner page.
 *
 * It is a filled crimson plate, not a grey pill: the page has exactly one primary action and this is
 * it. The plate itself is not clickable; the whole page owns the action, so the button is never a
 * second, nested target.
 */
@Composable
private fun BannerActionLabel(label: String, showGlyph: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(ArvexSpacing.small),
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = ArvexSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            if (showGlyph) {
                Icon(
                    painter = painterResource(R.drawable.arvex_nav_gamepad),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = Int.MAX_VALUE,
            )
        }
    }
}

/**
 * The art panel of one banner page.
 *
 * The shapes are functional, not decorative: the welcome page shows a small library of game tiles,
 * and the Performance Center page shows measured bars with a baseline. Both use the approved
 * surface steps and a single crimson accent, and neither imitates real data with invented numbers.
 */
@Composable
private fun FeaturedArt(artworkKey: String?, modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    val tileColor = ArvexColors.surface
    val barColor = ArvexColors.outlineStrong.copy(alpha = 0.45f)

    Canvas(modifier = modifier.padding(ArvexSpacing.medium)) {
        when (artworkKey) {
            "featured_welcome" -> {
                // Three rows of two game tiles, seen as a library shelf.
                val gap = size.minDimension * 0.07f
                val tile = (size.width - gap) / 2f
                val rows = 3
                val totalHeight = rows * tile + (rows - 1) * gap
                val startY = (size.height - totalHeight) / 2f
                val radius = CornerRadius(tile * 0.16f)
                repeat(rows) { row ->
                    repeat(2) { column ->
                        val index = row * 2 + column
                        val isHighlighted = index == 1
                        val y = startY + row * (tile + gap)
                        val x = column * (tile + gap)
                        drawRoundRect(
                            color = if (isHighlighted) accent else tileColor,
                            topLeft = Offset(x, y),
                            size = Size(tile, tile),
                            cornerRadius = radius,
                        )
                        if (!isHighlighted) {
                            drawRoundRect(
                                color = ArvexColors.outline,
                                topLeft = Offset(x, y),
                                size = Size(tile, tile),
                                cornerRadius = radius,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                }
            }

            "featured_performance_center" -> {
                // Four bars on a baseline: the shape of a reading, not a fabricated value.
                val fractions = listOf(0.35f, 0.55f, 0.82f, 0.62f)
                val baseline = size.height * 0.86f
                val barWidth = size.width / (fractions.size * 2f - 0.5f)
                val maxBarHeight = size.height * 0.62f
                fractions.forEachIndexed { index, fraction ->
                    val barHeight = maxBarHeight * fraction
                    drawRoundRect(
                        color = if (index == 2) accent else barColor,
                        topLeft = Offset(
                            x = index * barWidth * 1.5f,
                            y = baseline - barHeight,
                        ),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(barWidth * 0.35f),
                    )
                }
                drawLine(
                    color = ArvexColors.outline,
                    start = Offset(0f, baseline + 1.dp.toPx()),
                    end = Offset(size.width, baseline + 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}
