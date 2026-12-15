package com.arvex.gaming.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing
import java.util.Locale

/** Compact artwork suggestion card; narrow enough to hint at the next card. */
private val HOME_SUGGESTION_WIDTH = 240.dp

/** Widest an artwork card should grow on a wide window. */
private val HOME_SUGGESTION_MAX_WIDTH = 280.dp

/**
 * Suggested Games: the bundled editorial catalog, minus anything already installed.
 *
 * The section has no subtitle. The card already shows why it is here (title, genre, platform) and
 * where it goes (the external-site glyph), so a sentence that repeats that would only be noise.
 */
@Composable
internal fun SuggestedGamesSection(
    state: HomeSuggestedState,
    onSuggestionClick: (SuggestedGame) -> Unit,
) {
    HomeSection(
        title = stringResource(R.string.home_section_suggested),
        modifier = Modifier.testTag(HomeSuggestedTestTag),
    ) {
        when (state) {
            HomeSuggestedState.Loading -> HomeNotice(
                message = stringResource(R.string.home_suggested_loading),
            )

            is HomeSuggestedState.Content -> LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
                contentPadding = PaddingValues(vertical = ArvexSpacing.extraSmall),
            ) {
                items(state.games, key = { suggestion -> suggestion.id }) { suggestion ->
                    SuggestedGameCard(
                        suggestion = suggestion,
                        onClick = { onSuggestionClick(suggestion) },
                    )
                }
            }

            HomeSuggestedState.AllInstalled -> HomeNotice(
                title = stringResource(R.string.home_suggested_all_installed_title),
                message = stringResource(R.string.home_suggested_all_installed_message),
            )

            HomeSuggestedState.EmptyCatalog -> HomeNotice(
                message = stringResource(R.string.home_suggested_empty),
            )

            HomeSuggestedState.LibraryUnavailable -> HomeNotice(
                message = stringResource(R.string.home_suggested_library_unavailable),
            )
        }
    }
}

/**
 * One artwork card: a 16:9 media area, title, genre, platform and an external indicator.
 *
 * When no cleared artwork exists, the media area shows the typographic fallback rather than an empty
 * frame, so the card reads as finished at any size.
 */
@Composable
private fun SuggestedGameCard(
    suggestion: SuggestedGame,
    onClick: () -> Unit,
) {
    val artwork = suggestedArtwork(suggestion.artworkKey)

    Surface(
        modifier = Modifier
            .widthIn(min = HOME_SUGGESTION_WIDTH, max = HOME_SUGGESTION_MAX_WIDTH)
            .width(HOME_SUGGESTION_WIDTH)
            .testTag(homeSuggestionTestTag(suggestion.id))
            .clickable(onClick = onClick, role = Role.Button),
        color = ArvexColors.surface,
        shape = RoundedCornerShape(ArvexSpacing.medium),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HOME_SUGGESTION_WIDTH * 9f / 16f)
                    .clip(RoundedCornerShape(ArvexSpacing.medium)),
            ) {
                if (artwork != null) {
                    androidx.compose.foundation.Image(
                        painter = painterResource(artwork),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    SuggestedArtworkFallback(suggestion)
                }
            }

            Column(
                modifier = Modifier.padding(
                    start = ArvexSpacing.medium,
                    end = ArvexSpacing.medium,
                    top = ArvexSpacing.small,
                    bottom = ArvexSpacing.medium,
                ),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.extraSmall),
                ) {
                    Text(
                        text = suggestion.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = ArvexColors.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        painter = painterResource(R.drawable.arvex_icon_external),
                        contentDescription = stringResource(R.string.home_suggested_official_site),
                        tint = ArvexColors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = "${suggestion.genre} · ${platformLabel(suggestion)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ArvexColors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The intentional fallback: the game's initial set as a large, quiet monogram over one thin crimson
 * rule, on the elevated surface.
 *
 * It carries no diagonal band, no plate and no gamepad glyph, so it cannot be read as a loading
 * frame. It is a typographic mark that says "no artwork is cleared for this game yet".
 */
@Composable
private fun SuggestedArtworkFallback(suggestion: SuggestedGame) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArvexColors.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            Text(
                text = suggestion.title.take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.headlineMedium,
                color = ArvexColors.onSurfaceVariant.copy(alpha = 0.55f),
            )
            Canvas(modifier = Modifier.width(24.dp).height(2.dp)) {
                drawRect(color = ArvexColors.accentText.copy(alpha = 0.65f))
            }
        }
    }
}

/** Verified platform label for a suggestion; genre is shown next to it. */
@Composable
private fun platformLabel(suggestion: SuggestedGame): String =
    when (suggestion.platformId) {
        com.arvex.gaming.core.domain.PlatformId.Android ->
            stringResource(R.string.home_platform_android)

        else -> suggestion.platformId.value
    }
