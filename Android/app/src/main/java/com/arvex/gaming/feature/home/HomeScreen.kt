package com.arvex.gaming.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arvex.gaming.R
import com.arvex.gaming.core.designsystem.component.ArvexScreenScaffold
import com.arvex.gaming.core.designsystem.component.ArvexSectionHeader
import com.arvex.gaming.core.designsystem.component.ArvexStatusChip
import com.arvex.gaming.core.designsystem.component.ArvexStatusTone
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * Home, presented as a premium gaming launcher.
 *
 * The layout is a branded header, a cinematic featured banner, and the five approved sections. No
 * game, metric or catalog data exists yet, so every content area states the honest status instead of
 * showing sample games or numbers. The featured banner uses the ARVEX fallback until a real
 * ARVEX-launched game exists, and it has no Play action because there is no launch target.
 *
 * The shell owns the window insets, so [ArvexScreenScaffold] adds none. Horizontal padding follows
 * the window width class, and the content is centred and capped at 1200 dp on large windows.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        val horizontalPadding = when {
            maxWidth >= 840.dp -> ArvexSpacing.screenExpanded
            wide -> ArvexSpacing.screenMedium
            else -> ArvexSpacing.screenCompact
        }

        val ratioHeight = ((maxWidth - horizontalPadding * 2).coerceAtMost(1200.dp)) *
            if (wide) 9f / 21f else 9f / 16f
        // A compact-height window, such as a phone in landscape, must not lose a whole screen to
        // the banner; the text can still grow the banner past this minimum when the font is large.
        val bannerMinHeight = if (maxHeight < 480.dp) {
            minOf(ratioHeight, maxHeight * 0.4f)
        } else {
            ratioHeight
        }

        ArvexScreenScaffold(horizontalPadding = horizontalPadding) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1200.dp)
                        .fillMaxWidth()
                        .padding(top = ArvexSpacing.small),
                    verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraLarge),
                ) {
                    HomeHeader()
                    FeaturedBanner(minHeight = bannerMinHeight)
                    RecentlyPlayedSection()
                    InstalledGamesSection()
                    PerformanceOverviewSection()
                    DiscoverSection()
                    SuggestedGamesSection()
                }
            }
        }
    }
}

/** Compact brand row: the approved ARVEX lockup, plus utility glyphs that are not yet available. */
@Composable
private fun HomeHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
    ) {
        Image(
            painter = painterResource(R.drawable.arvex_brand_lockup),
            contentDescription = stringResource(R.string.home_brand_description),
            contentScale = ContentScale.Fit,
            modifier = Modifier.height(40.dp),
        )
        Box(modifier = Modifier.weight(1f))
        HeaderGlyph(
            iconRes = R.drawable.arvex_icon_search,
            description = stringResource(R.string.home_brand_search),
        )
        HeaderGlyph(
            iconRes = R.drawable.arvex_icon_profile,
            description = stringResource(R.string.home_brand_profile),
        )
    }
}

/**
 * A header glyph with no click action, because there is no approved destination yet. The
 * description says so instead of pretending the action works.
 */
@Composable
private fun HeaderGlyph(iconRes: Int, description: String) {
    Box(modifier = Modifier.size(ArvexSpacing.huge), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = ArvexColors.textDisabled,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * The cinematic featured area. It shows the ARVEX fallback until a recently launched game exists,
 * and it shows no title, metadata or Play action that would invent a game.
 */
@Composable
private fun FeaturedBanner(minHeight: Dp) {
    val shape = RoundedCornerShape(ArvexSpacing.large)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ArvexColors.primaryContainer, ArvexColors.surface),
                ),
            ),
    ) {
        Image(
            painter = painterResource(R.drawable.arvex_brand_lockup),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.62f)
                .padding(end = ArvexSpacing.large)
                .alpha(0.20f),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xE6000000)),
                        startY = 0f,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(ArvexSpacing.large),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            Text(
                text = stringResource(R.string.home_featured_label),
                style = MaterialTheme.typography.labelSmall,
                color = ArvexColors.accentText,
                letterSpacing = 1.6.sp,
            )
            Text(
                text = stringResource(R.string.home_featured_title),
                style = MaterialTheme.typography.titleLarge,
                color = ArvexColors.onSurface,
            )
            Text(
                text = stringResource(R.string.home_featured_message),
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentlyPlayedSection() {
    HomeSection(title = stringResource(R.string.home_section_recently_played)) {
        HomeNotice(
            title = stringResource(R.string.home_empty_recently_played_title),
            message = stringResource(R.string.home_empty_recently_played_message),
        )
    }
}

@Composable
private fun InstalledGamesSection() {
    HomeSection(title = stringResource(R.string.home_section_installed_games)) {
        HomeNotice(
            title = stringResource(R.string.home_empty_installed_title),
            message = stringResource(R.string.home_empty_installed_message),
        )
    }
}

@Composable
private fun PerformanceOverviewSection() {
    HomeSection(title = stringResource(R.string.home_section_performance)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ArvexColors.surfaceElevated,
            shape = RoundedCornerShape(ArvexSpacing.medium),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ArvexSpacing.large),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            ) {
                ArvexStatusChip(
                    label = stringResource(R.string.component_metric_unavailable),
                    tone = ArvexStatusTone.Neutral,
                )
                Text(
                    text = stringResource(R.string.home_empty_performance_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = ArvexColors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DiscoverSection() {
    HomeSection(title = stringResource(R.string.home_section_discover)) {
        HomeNotice(message = stringResource(R.string.home_discover_note))
    }
}

@Composable
private fun SuggestedGamesSection() {
    HomeSection(title = stringResource(R.string.home_section_suggested)) {
        HomeNotice(message = stringResource(R.string.home_suggested_note))
    }
}

/** One Home section: its heading and its body, separated by the approved 12 dp gap. */
@Composable
private fun HomeSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.medium)) {
        ArvexSectionHeader(title = title)
        content()
    }
}

/**
 * A quiet, compact status panel used where a big empty state would dominate Home. It carries no
 * glyph, so the fallback gamepad is not repeated down the screen.
 */
@Composable
private fun HomeNotice(title: String? = null, message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ArvexColors.surfaceElevated,
        shape = RoundedCornerShape(ArvexSpacing.medium),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ArvexSpacing.large, vertical = ArvexSpacing.medium),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArvexColors.onSurface,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "Home launcher", widthDp = 360, heightDp = 900, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    ARVEXTheme {
        HomeScreen()
    }
}
