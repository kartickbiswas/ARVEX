package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.designsystem.component.ArvexEmptyState
import com.arvex.gaming.core.designsystem.component.ArvexIconTile
import com.arvex.gaming.core.designsystem.component.ArvexScreenScaffold
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.navigation.ArvexWidthClass
import com.arvex.gaming.navigation.currentArvexWidthClass
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/** Stable hook for the scrollable game grid. */
const val GameSpaceGridTestTag: String = "arvex.gamespace.grid"

/** Stable hook for the search field. */
const val GameSpaceSearchTestTag: String = "arvex.gamespace.search"

/**
 * The installed-game library.
 *
 * The composable is stateless: every value comes from [state] and every action leaves through a
 * callback, so a test can render any phase without a repository, a device or a real scan.
 *
 * Layout follows the approved design-system grid: 3 columns on compact widths, 4 on medium and 6 on
 * expanded, capped at 1200 dp of content. Unlike the other screens this one is not a scrolling
 * `Column`: a `LazyVerticalGrid` virtualises the tiles and cannot live inside `verticalScroll`, so
 * the scaffold supplies only the width and the grid scrolls itself.
 *
 * @param iconProvider optional; `null` renders the approved fallback artwork, which keeps the screen
 *   testable without `PackageManager`.
 */
@Composable
fun GameSpaceScreen(
    state: GameSpaceUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSortOrderChange: (GameSortOrder) -> Unit,
    onFilterChange: (GameAvailabilityFilter) -> Unit,
    onRefresh: () -> Unit,
    onHideGame: (Game) -> Unit,
    onOpenAddGames: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
    candidates: GameCandidatesUiState = GameCandidatesUiState.Closed,
    onAddGame: (GameCandidate) -> Unit = {},
    onDismissAddGames: () -> Unit = {},
    iconProvider: GameIconProvider? = null,
    widthClass: ArvexWidthClass = currentArvexWidthClass(),
) {
    val horizontalPadding = when (widthClass) {
        ArvexWidthClass.Compact -> ArvexSpacing.screenCompact
        ArvexWidthClass.Medium -> ArvexSpacing.screenMedium
        ArvexWidthClass.Expanded -> ArvexSpacing.screenExpanded
    }

    var gameToHide by remember { mutableStateOf<Game?>(null) }

    ArvexScreenScaffold(
        modifier = modifier,
        // The grid applies its own padding so every cell shares one unbroken width, edge to edge.
        horizontalPadding = 0.dp,
        scrollable = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.TopCenter,
        ) {
            // Header, search and filters stay above the list, as in the approved reference layout.
            // Keeping them out of the grid also keeps the grid itself free of full-span items.
            Column(
                modifier = Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
                ) {
                    GameSpaceHeader(
                        state = state,
                        onRefresh = onRefresh,
                        onAddGames = onOpenAddGames,
                    )

                    GameSpaceSearchField(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        onClearQuery = onClearQuery,
                    )

                    GameSpaceControls(
                        filter = state.filter,
                        sortOrder = state.sortOrder,
                        onFilterChange = onFilterChange,
                        onSortOrderChange = onSortOrderChange,
                    )

                    state.message?.let { message ->
                        GameSpaceMessageBar(
                            message = message,
                            onDismiss = onDismissMessage,
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(rememberColumnCount(widthClass)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag(GameSpaceGridTestTag),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = ArvexSpacing.extraLarge,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
                    verticalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
                ) {
                    when {
                        !state.isLoaded -> item(span = { GridItemSpan(maxLineSpan) }) {
                            GameSpaceStatusPanel(
                                phase = state.phase,
                                onRefresh = onRefresh,
                            )
                        }

                        state.isLibraryEmpty -> item(span = { GridItemSpan(maxLineSpan) }) {
                            ArvexEmptyState(
                                title = stringResource(R.string.gamespace_empty_title),
                                message = stringResource(R.string.gamespace_empty_message),
                                actionLabel = stringResource(R.string.gamespace_empty_action),
                                onActionClick = onRefresh,
                            )
                        }

                        state.hasNoMatches -> item(span = { GridItemSpan(maxLineSpan) }) {
                            ArvexEmptyState(
                                title = stringResource(R.string.gamespace_no_matches_title),
                                message = stringResource(R.string.gamespace_no_matches_message),
                                actionLabel = stringResource(R.string.gamespace_no_matches_action),
                                onActionClick = onClearQuery,
                            )
                        }

                        else -> items(
                            items = state.games,
                            key = { game -> game.packageName.value },
                        ) { game ->
                            GameTile(
                                game = game,
                                iconProvider = iconProvider,
                                onClick = { gameToHide = game },
                            )
                        }
                    }
                }
            }
        }
    }

    gameToHide?.let { game ->
        GameSpaceHideDialog(
            game = game,
            onConfirm = {
                onHideGame(game)
                gameToHide = null
            },
            onDismiss = { gameToHide = null },
        )
    }

    if (candidates !is GameCandidatesUiState.Closed) {
        GameSpaceAddDialog(
            candidates = candidates,
            iconProvider = iconProvider,
            onAdd = onAddGame,
            onRetry = onOpenAddGames,
            onDismiss = onDismissAddGames,
        )
    }
}

/** 3 / 4 / 6 columns, exactly the approved design-system guidance for installed games. */
@Composable
private fun rememberColumnCount(widthClass: ArvexWidthClass): Int =
    remember(widthClass) { gamespaceColumnCount(widthClass) }

/**
 * Loads one tile's artwork.
 *
 * The icon is deliberately not part of [GameSpaceUiState]: artwork is per-tile, so a slow icon
 * recomposes only its own tile instead of rebuilding the whole screen state. [produceState] ties the
 * load to the tile's lifetime, and the provider deduplicates concurrent requests for one package.
 */
@Composable
internal fun rememberGameArtwork(
    iconProvider: GameIconProvider?,
    packageName: PackageName,
): Painter? {
    val bitmap by produceState<Bitmap?>(initialValue = null, iconProvider, packageName) {
        value = iconProvider?.icon(packageName)
    }
    return remember(bitmap) { bitmap?.asImageBitmap()?.let(::BitmapPainter) }
}

/**
 * One artwork-only tile.
 *
 * The description names the game and its action, so TalkBack announces "Manage Among Us, button"
 * instead of reading a bare label.
 */
@Composable
private fun GameTile(
    game: Game,
    iconProvider: GameIconProvider?,
    onClick: () -> Unit,
) {
    ArvexIconTile(
        gameName = stringResource(R.string.gamespace_manage_game, game.displayName),
        artwork = rememberGameArtwork(iconProvider, game.packageName),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun GameSpaceHeader(
    state: GameSpaceUiState,
    onRefresh: () -> Unit,
    onAddGames: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small)) {
        Text(
            text = stringResource(R.string.gamespace_title),
            style = MaterialTheme.typography.headlineMedium,
            color = ArvexColors.onBackground,
        )

        if (state.isLoaded) {
            Text(
                text = pluralStringResource(
                    R.plurals.gamespace_game_count,
                    state.discoveredCount,
                    state.discoveredCount,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = ArvexColors.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.gamespace_count_supporting),
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAddGames,
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
                shape = RoundedCornerShape(ArvexSpacing.small),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArvexColors.primary,
                    contentColor = ArvexColors.onPrimary,
                ),
                contentPadding = PaddingValues(
                    horizontal = ArvexSpacing.large,
                    vertical = ArvexSpacing.small,
                ),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_add_games),
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            TextButton(
                onClick = onRefresh,
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_refresh),
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }

        if (state.games.isNotEmpty()) {
            Text(
                text = stringResource(R.string.gamespace_manage_hint),
                style = MaterialTheme.typography.bodySmall,
                color = ArvexColors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GameSpaceSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(GameSpaceSearchTestTag),
        singleLine = true,
        placeholder = {
            Text(
                text = stringResource(R.string.gamespace_search_placeholder),
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_search),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = ArvexColors.onSurfaceVariant,
            )
        },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                IconButton(onClick = onClearQuery) {
                    Icon(
                        painter = painterResource(R.drawable.arvex_icon_close),
                        contentDescription = stringResource(R.string.gamespace_clear_search),
                        modifier = Modifier.size(20.dp),
                        tint = ArvexColors.onSurfaceVariant,
                    )
                }
            }
        },
        shape = RoundedCornerShape(ArvexSpacing.small),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = ArvexColors.surface,
            unfocusedContainerColor = ArvexColors.surface,
            focusedBorderColor = ArvexColors.accentText,
            unfocusedBorderColor = ArvexColors.outlineStrong,
            focusedTextColor = ArvexColors.onBackground,
            unfocusedTextColor = ArvexColors.onBackground,
            focusedPlaceholderColor = ArvexColors.onSurfaceVariant,
            unfocusedPlaceholderColor = ArvexColors.onSurfaceVariant,
            cursorColor = ArvexColors.accentText,
        ),
    )
}

@Composable
private fun GameSpaceControls(
    filter: GameAvailabilityFilter,
    sortOrder: GameSortOrder,
    onFilterChange: (GameAvailabilityFilter) -> Unit,
    onSortOrderChange: (GameSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The chips wrap rather than scroll: they are laid out in a row that is allowed to overflow
        // into a second line, so a wider font or language reflows them instead of pinning a clipped
        // half-chip to the edge with nothing on screen to say it scrolls.
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            GameSpaceFilterChip(
                label = stringResource(R.string.gamespace_filter_all),
                selected = filter == GameAvailabilityFilter.All,
                onClick = { onFilterChange(GameAvailabilityFilter.All) },
            )
            GameSpaceFilterChip(
                label = stringResource(R.string.gamespace_filter_available),
                selected = filter == GameAvailabilityFilter.Available,
                onClick = { onFilterChange(GameAvailabilityFilter.Available) },
            )
            GameSpaceFilterChip(
                label = stringResource(R.string.gamespace_filter_unavailable),
                selected = filter == GameAvailabilityFilter.Unavailable,
                onClick = { onFilterChange(GameAvailabilityFilter.Unavailable) },
            )
        }

        // Sorting a list is secondary to filtering it, and its icon still names the action, so the
        // sort control is the one that yields at very large font scales. Below this scale it is
        // always shown in full; at and above it, the filters keep their space.
        if (LocalDensity.current.fontScale < SORT_HIDDEN_FONT_SCALE) {
            TextButton(
                onClick = {
                    onSortOrderChange(
                        when (sortOrder) {
                            GameSortOrder.NameAscending -> GameSortOrder.NameDescending
                            GameSortOrder.NameDescending -> GameSortOrder.NameAscending
                        },
                    )
                },
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_sort),
                    contentDescription = stringResource(R.string.gamespace_sort_description),
                    modifier = Modifier.size(18.dp),
                    tint = ArvexColors.onSurfaceVariant,
                )
                Spacer(Modifier.width(ArvexSpacing.extraSmall))
                Text(
                    text = stringResource(
                        when (sortOrder) {
                            GameSortOrder.NameAscending -> R.string.gamespace_sort_az
                            GameSortOrder.NameDescending -> R.string.gamespace_sort_za
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }
    }
}

/**
 * Above 2x font scale the three filter chips alone need most of a compact width, so the sort control
 * steps aside rather than pushing the primary filter off screen.
 */
private const val SORT_HIDDEN_FONT_SCALE = 2f

@Composable
private fun GameSpaceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // At large font scales a chip is taller than it is wide and can no longer be given every part it
    // asks for. Its label is the control; the decorative check glyph yields first so the text is
    // never the thing that gets clipped away.
    val showCheck = selected && LocalDensity.current.fontScale < SORT_HIDDEN_FONT_SCALE
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        },
        // Selection is carried by the container fill and the glyph where it fits, never by colour alone.
        leadingIcon = if (showCheck) {
            {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_check),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ArvexColors.primaryContainer,
            selectedLabelColor = ArvexColors.onPrimaryContainer,
        ),
    )
}

@Composable
private fun GameSpaceMessageBar(
    message: GameSpaceMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = when (message.kind) {
        GameSpaceMessageKind.GameAdded -> stringResource(
            R.string.gamespace_message_added,
            message.gameName.orEmpty(),
        )

        GameSpaceMessageKind.GameHidden -> stringResource(
            R.string.gamespace_message_hidden,
            message.gameName.orEmpty(),
        )

        GameSpaceMessageKind.ActionFailed -> stringResource(R.string.gamespace_message_failed)
    }
    val tint = when (message.kind) {
        GameSpaceMessageKind.GameAdded -> ArvexColors.success
        GameSpaceMessageKind.GameHidden -> ArvexColors.onSurfaceVariant
        GameSpaceMessageKind.ActionFailed -> ArvexColors.error
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ArvexSpacing.small),
        color = ArvexColors.surfaceElevated,
        contentColor = ArvexColors.onBackground,
    ) {
        Row(
            modifier = Modifier.padding(
                start = ArvexSpacing.large,
                end = ArvexSpacing.small,
                top = ArvexSpacing.extraSmall,
                bottom = ArvexSpacing.extraSmall,
            ),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = tint,
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_message_dismiss),
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }
    }
}

/**
 * Loading, discovery failure and overrides failure.
 *
 * A failure never looks like an empty library: the copy says the library is unchanged, and the
 * action only repeats the request.
 */
@Composable
private fun GameSpaceStatusPanel(
    phase: GameSpacePhase,
    onRefresh: () -> Unit,
) {
    when (phase) {
        GameSpacePhase.Loading -> Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = ArvexSpacing.huge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.large),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = ArvexColors.accentText,
                strokeWidth = 2.dp,
            )
            Text(
                text = stringResource(R.string.gamespace_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = ArvexColors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        is GameSpacePhase.DiscoveryFailed -> ArvexEmptyState(
            title = stringResource(R.string.gamespace_discovery_failed_title),
            message = stringResource(
                when (phase.reason) {
                    GameDiscoveryFailure.SECURITY_RESTRICTED ->
                        R.string.gamespace_discovery_restricted_message

                    GameDiscoveryFailure.QUERY_FAILED ->
                        R.string.gamespace_discovery_failed_message
                },
            ),
            actionLabel = stringResource(R.string.gamespace_discovery_failed_action),
            onActionClick = onRefresh,
        )

        GameSpacePhase.OverridesFailed -> ArvexEmptyState(
            title = stringResource(R.string.gamespace_overrides_failed_title),
            message = stringResource(R.string.gamespace_overrides_failed_message),
            actionLabel = stringResource(R.string.gamespace_overrides_failed_action),
            onActionClick = onRefresh,
        )

        GameSpacePhase.Content -> Unit
    }
}

@Composable
private fun GameSpaceHideDialog(
    game: Game,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArvexColors.surfaceElevated,
        titleContentColor = ArvexColors.onBackground,
        textContentColor = ArvexColors.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.gamespace_hide_title, game.displayName),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.gamespace_actions_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.gamespace_actions_hide),
                    color = ArvexColors.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.gamespace_cancel),
                    color = ArvexColors.accentText,
                )
            }
        },
    )
}

/**
 * The add-game picker.
 *
 * Every row is a real candidate that passed the launcher and launch-target checks in the data
 * layer; the screen never classifies anything itself.
 */
@Composable
private fun GameSpaceAddDialog(
    candidates: GameCandidatesUiState,
    iconProvider: GameIconProvider?,
    onAdd: (GameCandidate) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArvexColors.surfaceElevated,
        titleContentColor = ArvexColors.onBackground,
        textContentColor = ArvexColors.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.gamespace_add_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_add_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )

                when (candidates) {
                    GameCandidatesUiState.Loading -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = ArvexSpacing.large),
                        horizontalArrangement = Arrangement.spacedBy(
                            ArvexSpacing.medium,
                            Alignment.CenterHorizontally,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = ArvexColors.accentText,
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = stringResource(R.string.gamespace_loading),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    is GameCandidatesUiState.Failed -> Text(
                        text = stringResource(R.string.gamespace_add_dialog_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArvexColors.error,
                    )

                    is GameCandidatesUiState.Available -> if (candidates.candidates.isEmpty()) {
                        Text(
                            text = stringResource(R.string.gamespace_add_dialog_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
                        ) {
                            items(
                                items = candidates.candidates,
                                key = { candidate -> candidate.packageName.value },
                            ) { candidate ->
                                GameCandidateRow(
                                    candidate = candidate,
                                    iconProvider = iconProvider,
                                    onAdd = onAdd,
                                )
                            }
                        }
                    }

                    GameCandidatesUiState.Closed -> Unit
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.gamespace_close),
                    color = ArvexColors.accentText,
                )
            }
        },
        dismissButton = if (candidates is GameCandidatesUiState.Failed) {
            {
                TextButton(onClick = onRetry) {
                    Text(
                        text = stringResource(R.string.gamespace_retry),
                        color = ArvexColors.accentText,
                    )
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun GameCandidateRow(
    candidate: GameCandidate,
    iconProvider: GameIconProvider?,
    onAdd: (GameCandidate) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val artwork = rememberGameArtwork(
                iconProvider = iconProvider,
                packageName = candidate.packageName,
            )
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (artwork != null) {
                    Image(
                        painter = artwork,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(ArvexSpacing.small)),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.arvex_nav_gamepad),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = ArvexColors.onSurfaceVariant,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = candidate.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ArvexColors.onBackground,
                )
                Text(
                    text = candidate.packageName.value,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArvexColors.onSurfaceVariant,
                )
            }

            TextButton(
                onClick = { onAdd(candidate) },
                modifier = Modifier.heightIn(min = ArvexSpacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.gamespace_add_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = ArvexColors.accentText,
                )
            }
        }
        HorizontalDivider(color = ArvexColors.outline)
    }
}

private val CONTENT_MAX_WIDTH = 1200.dp
