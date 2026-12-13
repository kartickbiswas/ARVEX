package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.designsystem.component.ArvexEmptyState
import com.arvex.gaming.core.designsystem.component.ArvexScreenScaffold
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.PlatformId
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

/** Stable hook for the compact add action, including its 48 dp touch target. */
const val GameSpaceAddButtonTestTag: String = "arvex.gamespace.add"

/** Stable hook for the independently clickable filter action inside the search field. */
const val GameSpaceSearchFilterTestTag: String = "arvex.gamespace.search_filter"

/** Stable hook for the current-sort control. */
const val GameSpaceSortControlTestTag: String = "arvex.gamespace.sort"

/** Stable hook for the platform selector row. */
const val GameSpacePlatformRowTestTag: String = "arvex.gamespace.platforms"

/** Stable hook for the Refresh library row in the filter sheet. */
const val GameSpaceRefreshTestTag: String = "arvex.gamespace.refresh"

/** Stable hook for one platform card in the horizontally scrollable selector. */
internal fun gameSpacePlatformTestTag(platformId: PlatformId): String =
    "arvex.gamespace.platform.${platformId.value}"

/** Stable hook for one library card, keyed by package identity. */
internal fun gameSpaceCardTestTag(packageName: PackageName): String =
    "arvex.gamespace.card.${packageName.value}"

/** Stable hook for a card's launcher artwork, so a test can prove the circular icon was really drawn. */
internal const val GameSpaceArtworkTestTag: String = "arvex.gamespace.artwork"

/** Stable hook for the circular artwork container; a test proves it is square, never oval. */
internal const val GameSpaceArtworkContainerTestTag: String = "arvex.gamespace.artwork_container"

/** Stable hook for the installed indicator badge. */
internal const val GameSpaceInstalledBadgeTestTag: String = "arvex.gamespace.installed_badge"

/** The media area of every card is exactly 3:4; the title section sits below it. */
private const val CARD_MEDIA_ASPECT_RATIO = 0.75f

/** Share of the card width the circular launcher icon may occupy. */
private const val CARD_ICON_WIDTH_FRACTION = 0.58f

/** Minimum title-section height: two lines at the default font scale. */
private val CARD_TITLE_MIN_HEIGHT = 56.dp

/**
 * The installed-game library.
 *
 * The composable is stateless: every value comes from [state] and every action leaves through a
 * callback, so a test can render any phase without a repository, a device or a real scan.
 *
 * Layout: a compact header (title + add only; Game Space is a top-level destination), a
 * horizontally scrollable platform selector showing only configured platforms, a rounded search
 * field with an independent filter action, an adaptive portrait grid and a pinned sort row.
 *
 * Single tap launches a game and long press opens its management sheet. Both are card actions;
 * the favorite control is a sibling overlay, so it never launches or opens the sheet.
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
    onFavoritesOnlyChange: (Boolean) -> Unit,
    onPlatformSelect: (PlatformId) -> Unit,
    onRefresh: () -> Unit,
    onOpenAddGames: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
    onToggleFavorite: (Game) -> Unit = {},
    candidates: GameCandidatesUiState = GameCandidatesUiState.Closed,
    onAddGame: (GameCandidate) -> Unit = {},
    onDismissAddGames: () -> Unit = {},
    iconProvider: GameIconProvider? = null,
    managementGame: Game? = null,
    onLaunch: (Game) -> Unit = {},
    onOpenManagement: (Game) -> Unit = {},
    onDismissManagement: () -> Unit = {},
    onRequestAppInfo: (Game) -> Unit = {},
    onRequestUninstall: (Game) -> Unit = {},
    onHide: (Game) -> Unit = {},
    widthClass: ArvexWidthClass = currentArvexWidthClass(),
) {
    val horizontalPadding = when (widthClass) {
        ArvexWidthClass.Compact -> ArvexSpacing.screenCompact
        ArvexWidthClass.Medium -> ArvexSpacing.screenMedium
        ArvexWidthClass.Expanded -> ArvexSpacing.screenExpanded
    }
    var isFilterSheetVisible by remember { mutableStateOf(false) }
    var isHideDialogVisible by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val isAndroidSelected = state.selectedPlatformId == PlatformId.Android

    ArvexScreenScaffold(
        modifier = modifier,
        // The grid applies its own padding so every cell shares one unbroken width, edge to edge.
        horizontalPadding = 0.dp,
        scrollable = false,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxSize(),
            ) {
                // A short window (phone landscape) cannot afford the stacked header, platform
                // selector and search field: they used to push the library almost out of view.
                val isShortWindow = maxHeight < GAMESPACE_COMPACT_HEIGHT_DP.dp
                val sharesControlRow = gamespaceSharesControlRow(
                    widthDp = maxWidth.value.toInt(),
                    heightDp = maxHeight.value.toInt(),
                )
                val sectionSpacing =
                    if (isShortWindow) ArvexSpacing.extraSmall else ArvexSpacing.medium

                Column(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    GameSpaceTopBar(
                        onAddGames = onOpenAddGames,
                        compactHeight = isShortWindow,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    )

                    GameSpaceControls(
                        platforms = state.platforms,
                        selectedPlatformId = state.selectedPlatformId,
                        query = state.query,
                        filter = state.filter,
                        favoritesOnly = state.favoritesOnly,
                        onPlatformSelect = { platformId ->
                            // Leaving the search field should not leave the keyboard covering the
                            // newly selected platform's content.
                            focusManager.clearFocus()
                            onPlatformSelect(platformId)
                        },
                        onQueryChange = onQueryChange,
                        onClearQuery = onClearQuery,
                        onFilterClick = {
                            focusManager.clearFocus()
                            isFilterSheetVisible = true
                        },
                        horizontalPadding = horizontalPadding,
                        sharesRow = sharesControlRow,
                        sectionSpacing = sectionSpacing,
                    )

                if (
                    !state.isFavoritesFilterActive &&
                    state.favoriteState is GameSpaceFavoritesUiState.Failed
                ) {
                    Text(
                        text = stringResource(R.string.gamespace_favorites_failed),
                        modifier = Modifier.padding(
                            horizontal = horizontalPadding,
                            vertical = ArvexSpacing.extraSmall,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = ArvexColors.error,
                    )
                }

                state.message?.let { message ->
                    GameSpaceMessageBar(
                        message = message,
                        onDismiss = onDismissMessage,
                        modifier = Modifier.padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            bottom = ArvexSpacing.small,
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = GAMESPACE_MIN_CARD_WIDTH_DP.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(GameSpaceGridTestTag),
                        contentPadding = PaddingValues(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            bottom = ArvexSpacing.extraSmall,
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

                            !isAndroidSelected -> item(span = { GridItemSpan(maxLineSpan) }) {
                                GameSpacePlatformEmptyState()
                            }

                            state.favoritesOnly &&
                                state.favoriteState is GameSpaceFavoritesUiState.Loading ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesLoadingState()
                                }

                            state.favoritesOnly &&
                                state.favoriteState is GameSpaceFavoritesUiState.Failed ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesFailedState()
                                }

                            state.favoritesOnly &&
                                state.favoriteState is GameSpaceFavoritesUiState.Available &&
                                state.favoriteState.packages.isEmpty() ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesEmptyState()
                                }

                            state.favoritesOnly &&
                                state.favoriteState is GameSpaceFavoritesUiState.Available &&
                                state.installedFavoriteCount == 0 &&
                                state.games.isEmpty() ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesNotInstalledState()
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
                                    // The explanation must describe what is actually hiding games.
                                    message = stringResource(
                                        when {
                                            state.isSearchActive -> R.string.gamespace_no_matches_message
                                            state.isFavoritesFilterActive -> R.string.gamespace_no_matches_filter_message
                                            else -> R.string.gamespace_no_matches_filter_message
                                        },
                                    ),
                                    // The action must undo whatever is actually hiding games, so it
                                    // names and clears the search when one is active and otherwise
                                    // falls back to the filter.
                                    actionLabel = if (state.isSearchActive) {
                                        stringResource(R.string.gamespace_no_matches_action)
                                    } else {
                                        stringResource(R.string.gamespace_no_matches_clear_filter)
                                    },
                                    onActionClick = {
                                        onClearQuery()
                                        onFilterChange(GameAvailabilityFilter.All)
                                        onFavoritesOnlyChange(false)
                                    },
                                )
                            }

                            else -> items(
                                items = state.games,
                                key = { game -> game.packageName.value },
                            ) { game ->
                                GameSpaceGameCard(
                                    game = game,
                                    isInstalled = true,
                                    isFavorite = when (val favoriteState = state.favoriteState) {
                                        GameSpaceFavoritesUiState.Loading,
                                        GameSpaceFavoritesUiState.Failed -> null
                                        is GameSpaceFavoritesUiState.Available ->
                                            game.packageName in favoriteState.packages
                                    },
                                    iconProvider = iconProvider,
                                    onToggleFavorite = { onToggleFavorite(game) },
                                    onClick = { onLaunch(game) },
                                    onLongClick = { onOpenManagement(game) },
                                )
                            }
                        }
                    }
                }

                GameSpaceSortRow(
                    sortOrder = state.sortOrder,
                    onSortOrderChange = onSortOrderChange,
                    modifier = Modifier.padding(
                        horizontal = horizontalPadding,
                        vertical = if (isShortWindow) {
                            ArvexSpacing.extraSmall
                        } else {
                            ArvexSpacing.medium
                        },
                    ),
                )
                }
            }
        }
    }

    if (isFilterSheetVisible) {
        GameSpaceFilterSheet(
            filter = state.filter,
            favoritesOnly = state.favoritesOnly,
            onFilterChange = onFilterChange,
            onFavoritesOnlyChange = onFavoritesOnlyChange,
            onRefresh = onRefresh,
            onDismiss = { isFilterSheetVisible = false },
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

    managementGame?.let { game ->
        GameSpaceManagementSheet(
            game = game,
            isFavorite = when (val favoriteState = state.favoriteState) {
                GameSpaceFavoritesUiState.Loading,
                GameSpaceFavoritesUiState.Failed -> false
                is GameSpaceFavoritesUiState.Available ->
                    game.packageName in favoriteState.packages
            },
            platformLabel = stringResource(platformLabelRes(state.selectedPlatformId)),
            iconProvider = iconProvider,
            onDismiss = {
                isHideDialogVisible = false
                onDismissManagement()
            },
            onLaunch = { onLaunch(game) },
            onToggleFavorite = { onToggleFavorite(game) },
            onAppInfo = { onRequestAppInfo(game) },
            onHide = { isHideDialogVisible = true },
            onUninstall = { onRequestUninstall(game) },
        )

        if (isHideDialogVisible) {
            GameSpaceHideDialog(
                game = game,
                onConfirm = {
                    isHideDialogVisible = false
                    onHide(game)
                },
                onDismiss = { isHideDialogVisible = false },
            )
        }
    }
}

/**
 * The platform selector and the search field.
 *
 * A tall window stacks them, because vertical room is cheap. A short window (phone landscape) puts
 * them side by side and hides the "Platforms" heading, so the library keeps the remaining height.
 * Below [GAMESPACE_SHARED_CONTROLS_MIN_WIDTH_DP] the short window stacks them anyway: two narrow
 * controls would be worse than a shorter library.
 */
@Composable
private fun GameSpaceControls(
    platforms: List<GameSpacePlatformItem>,
    selectedPlatformId: PlatformId,
    query: String,
    filter: GameAvailabilityFilter,
    favoritesOnly: Boolean,
    onPlatformSelect: (PlatformId) -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterClick: () -> Unit,
    horizontalPadding: Dp,
    sharesRow: Boolean,
    sectionSpacing: Dp,
) {
    if (sharesRow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = sectionSpacing,
                ),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GameSpacePlatformSelector(
                platforms = platforms,
                selectedPlatformId = selectedPlatformId,
                onPlatformSelect = onPlatformSelect,
                showTitle = false,
                modifier = Modifier.weight(1f),
            )
            GameSpaceSearchField(
                query = query,
                filter = filter,
                favoritesOnly = favoritesOnly,
                onQueryChange = onQueryChange,
                onClearQuery = onClearQuery,
                onFilterClick = onFilterClick,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        GameSpacePlatformSelector(
            platforms = platforms,
            selectedPlatformId = selectedPlatformId,
            onPlatformSelect = onPlatformSelect,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = sectionSpacing,
            ),
        )
        GameSpaceSearchField(
            query = query,
            filter = filter,
            favoritesOnly = favoritesOnly,
            onQueryChange = onQueryChange,
            onClearQuery = onClearQuery,
            onFilterClick = onFilterClick,
            modifier = Modifier.padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = sectionSpacing,
                bottom = ArvexSpacing.small,
            ),
        )
    }
}

/**
 * Minimal header: the Game Space title and the compact add action only.
 *
 * Game Space is a top-level destination, so there is no back action. The redundant header search
 * action is gone because the rounded search field below it is always visible. Library refresh lives
 * in the filter sheet, since the approved header holds no overflow menu. The title starts on the
 * same content edge as everything below it.
 */
@Composable
private fun GameSpaceTopBar(
    onAddGames: () -> Unit,
    modifier: Modifier = Modifier,
    compactHeight: Boolean = false,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (compactHeight) 48.dp else 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.gamespace_title),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge,
            color = ArvexColors.onBackground,
            // Two lines keep the destination title readable at 200% font scale without hiding
            // the add action.
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        GameSpaceAddButton(onClick = onAddGames)
    }
}

/**
 * The add action is visually 34 dp, but the icon button keeps the full 48 dp touch target.
 */
@Composable
private fun GameSpaceAddButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(ArvexSpacing.minTouchTarget)
            .testTag(GameSpaceAddButtonTestTag),
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = RoundedCornerShape(ArvexSpacing.small),
            color = ArvexColors.surfaceElevated,
            contentColor = ArvexColors.accentText,
            border = BorderStroke(1.dp, ArvexColors.outline),
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_add),
                    contentDescription = stringResource(R.string.gamespace_add_games),
                    modifier = Modifier.size(18.dp),
                    tint = ArvexColors.accentText,
                )
            }
        }
    }
}

/**
 * Horizontally scrollable platform selector.
 *
 * Only platforms the registry currently offers are shown: Android always, and any external
 * platform only after successful Portal configuration. Each card shows the platform glyph, its
 * name and its real game count (no number while the count is unknown). The selected card carries
 * a restrained crimson border, a filled container and a selected accessibility state, so
 * selection never relies on color alone. Every card keeps a 48 dp minimum target.
 */
@Composable
private fun GameSpacePlatformSelector(
    platforms: List<GameSpacePlatformItem>,
    selectedPlatformId: PlatformId,
    onPlatformSelect: (PlatformId) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showTitle) {
            Text(
                text = stringResource(R.string.gamespace_platforms_title),
                style = MaterialTheme.typography.titleMedium,
                color = ArvexColors.onBackground,
            )
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (showTitle) ArvexSpacing.small else 0.dp)
                .testTag(GameSpacePlatformRowTestTag),
            horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            items(
                items = platforms,
                key = { item -> item.id.value },
            ) { item ->
                val isSelected = item.id == selectedPlatformId
                val name = stringResource(platformLabelRes(item.id))
                val description = when {
                    isSelected && item.gameCount != null ->
                        stringResource(R.string.gamespace_platform_selected, name, item.gameCount)

                    isSelected -> stringResource(R.string.gamespace_platform_selected_unknown, name)
                    item.gameCount != null ->
                        stringResource(R.string.gamespace_platform_unselected, name, item.gameCount)

                    else -> stringResource(R.string.gamespace_platform_unselected_unknown, name)
                }
                Surface(
                    onClick = { onPlatformSelect(item.id) },
                    modifier = Modifier
                        .heightIn(min = ArvexSpacing.minTouchTarget)
                        .testTag(gameSpacePlatformTestTag(item.id))
                                            .semantics {
                        contentDescription = description
                        selected = isSelected
                    },
                    shape = RoundedCornerShape(ArvexSpacing.large),
                    color = if (isSelected) ArvexColors.primaryContainer else ArvexColors.surfaceElevated,
                    contentColor = if (isSelected) ArvexColors.onBackground else ArvexColors.onSurfaceVariant,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) ArvexColors.primary else ArvexColors.outline,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = ArvexSpacing.large,
                            vertical = ArvexSpacing.medium,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
                    ) {
                        Icon(
                            painter = painterResource(platformIconRes(item.id)),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = if (isSelected) ArvexColors.accentText else ArvexColors.onSurfaceVariant,
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.gameCount != null) {
                            Text(
                                text = item.gameCount.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) ArvexColors.accentText else ArvexColors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Search with the filter control inside the field.
 *
 * The search icon sits on the left and the filter action on the right, each keeping its own
 * 48 dp target and description. The filter sheet clears focus first so it never fights the
 * keyboard.
 */
@Composable
private fun GameSpaceSearchField(
    query: String,
    filter: GameAvailabilityFilter,
    favoritesOnly: Boolean,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterClick: () -> Unit,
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
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = onClearQuery,
                        modifier = Modifier.size(ArvexSpacing.minTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arvex_icon_close),
                            contentDescription = stringResource(R.string.gamespace_clear_search),
                            modifier = Modifier.size(18.dp),
                            tint = ArvexColors.onSurfaceVariant,
                        )
                    }
                }
                GameSpaceInlineFilterButton(
                    filter = filter,
                    favoritesOnly = favoritesOnly,
                    onClick = onFilterClick,
                )
            }
        },
        shape = RoundedCornerShape(percent = 50),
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
private fun GameSpaceInlineFilterButton(
    filter: GameAvailabilityFilter,
    favoritesOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilter = activeFilterLabel(filter, favoritesOnly)
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(ArvexSpacing.minTouchTarget)
            .testTag(GameSpaceSearchFilterTestTag),
    ) {
        Icon(
            painter = painterResource(R.drawable.arvex_icon_filter),
            contentDescription = when (activeFilter) {
                null -> stringResource(R.string.gamespace_filter_button)
                else -> stringResource(R.string.gamespace_filter_active, activeFilter)
            },
            modifier = Modifier.size(20.dp),
            tint = if (activeFilter == null) {
                ArvexColors.onSurfaceVariant
            } else {
                ArvexColors.accentText
            },
        )
    }
}

/**
 * The pinned bottom sorting row: `Sort by: [current option]` with a dropdown indicator.
 *
 * Filtering lives solely in the search field above, so this row holds no filter action. Sorting
 * opens a small menu instead of adding another permanent control.
 */
@Composable
private fun GameSpaceSortRow(
    sortOrder: GameSortOrder,
    onSortOrderChange: (GameSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Box(modifier = modifier.fillMaxWidth()) {
        var menuExpanded by remember { mutableStateOf(false) }

        Surface(
            onClick = {
                focusManager.clearFocus()
                menuExpanded = true
            },
            modifier = Modifier
                .fillMaxWidth()
                // A short window keeps the pinned row, still at the 48 dp touch target.
                .heightIn(min = 48.dp)
                .testTag(GameSpaceSortControlTestTag),
            shape = RoundedCornerShape(ArvexSpacing.large),
            color = ArvexColors.surfaceElevated,
            contentColor = ArvexColors.onBackground,
            border = BorderStroke(1.dp, ArvexColors.outline),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = ArvexSpacing.large,
                    vertical = ArvexSpacing.medium,
                ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.gamespace_sort_summary,
                        stringResource(sortOrder.labelRes()),
                    ),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.size(ArvexSpacing.small))
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_chevron_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = ArvexColors.onSurfaceVariant,
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = ArvexColors.surfaceElevated,
        ) {
            GameSortOrder.entries.forEach { order ->
                DropdownMenuItem(
                    text = { Text(stringResource(order.labelRes())) },
                    onClick = {
                        menuExpanded = false
                        onSortOrderChange(order)
                    },
                    leadingIcon = {
                        if (order == sortOrder) {
                            Icon(
                                painter = painterResource(R.drawable.arvex_icon_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = ArvexColors.success,
                            )
                        } else {
                            Spacer(modifier = Modifier.size(18.dp))
                        }
                    },
                )
            }
        }
    }
}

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
 * One library card in the approved two-tone design.
 *
 * Structure: a media section (3:4, the lighter surface) above a title section (the darker
 * surface). The media section is the only part that is 3:4; the title adds its own height, so the
 * whole card is taller than 3:4.
 *
 * Launcher icons are the only artwork the application can read today. Each one is fitted, never
 * cropped or stretched, inside a circle sized from the card width. A future artwork source can fill
 * the same media box with [ContentScale.Crop] without changing this card's structure; no artwork is
 * downloaded, bundled or scraped now.
 *
 * Circles are built from a square box plus [CircleShape], so no parent constraint can turn them into
 * ovals. The favorite control keeps a 48 dp touch target around its 32 dp badge. The favorite
 * control is a sibling overlay, so it never triggers a card action.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GameSpaceGameCard(
    game: Game,
    isInstalled: Boolean,
    isFavorite: Boolean?,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    iconProvider: GameIconProvider? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val artwork = rememberGameArtwork(iconProvider, game.packageName)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ArvexSpacing.medium))
            .testTag(gameSpaceCardTestTag(game.packageName))
            .combinedClickable(
                onClickLabel = stringResource(R.string.gamespace_manage_launch),
                onLongClickLabel = stringResource(R.string.gamespace_card_long_press),
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics { contentDescription = game.displayName },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(CARD_MEDIA_ASPECT_RATIO)
                .background(ArvexColors.surfaceElevated),
        ) {
            // A fixed square size keeps the circle 1:1 whatever the cell width is.
            val iconSize = (maxWidth * CARD_ICON_WIDTH_FRACTION).coerceIn(56.dp, 132.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(iconSize)
                    .clip(CircleShape)
                    .background(ArvexColors.surface)
                    .testTag(GameSpaceArtworkContainerTestTag),
                contentAlignment = Alignment.Center,
            ) {
                if (artwork != null) {
                    Image(
                        painter = artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .testTag(GameSpaceArtworkTestTag),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.arvex_nav_gamepad),
                        contentDescription = null,
                        tint = ArvexColors.onSurfaceVariant,
                        modifier = Modifier.size(iconSize * 0.5f),
                    )
                }
            }

            if (isInstalled) {
                GameSpaceInstalledBadge(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(ArvexSpacing.small),
                )
            }

            if (isFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(ArvexSpacing.minTouchTarget),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ArvexColors.background.copy(alpha = 0.82f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (isFavorite) R.drawable.arvex_icon_favorite_filled
                                else R.drawable.arvex_icon_favorite_outline,
                            ),
                            contentDescription = stringResource(
                                if (isFavorite) R.string.gamespace_remove_favorite
                                else R.string.gamespace_add_favorite,
                                game.displayName,
                            ),
                            modifier = Modifier.size(18.dp),
                            tint = if (isFavorite) {
                                ArvexColors.accentText
                            } else {
                                ArvexColors.onBackground
                            },
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = CARD_TITLE_MIN_HEIGHT)
                .background(ArvexColors.surface)
                .padding(
                    horizontal = ArvexSpacing.medium,
                    vertical = ArvexSpacing.small,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = game.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = ArvexColors.onBackground,
                // Two lines keep every card's title section the same height; longer names end
                // in an ellipsis instead of changing the grid rhythm.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A compact circular installed marker; the check glyph carries the meaning for TalkBack. */
@Composable
private fun GameSpaceInstalledBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .size(26.dp)
            .testTag(GameSpaceInstalledBadgeTestTag),
        shape = CircleShape,
        color = ArvexColors.background.copy(alpha = 0.86f),
        contentColor = ArvexColors.success,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_check),
                contentDescription = stringResource(R.string.gamespace_installed),
                modifier = Modifier.size(16.dp),
                tint = ArvexColors.success,
            )
        }
    }
}

@Composable
private fun GameSpaceFavoritesLoadingState() {
    Column(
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
            text = stringResource(R.string.gamespace_favorites_loading),
            style = MaterialTheme.typography.bodyMedium,
            color = ArvexColors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun GameSpaceFavoritesFailedState() {
    ArvexEmptyState(
        title = stringResource(R.string.gamespace_favorites_failed_title),
        message = stringResource(R.string.gamespace_favorites_failed),
        icon = painterResource(R.drawable.arvex_icon_favorite_outline),
    )
}

@Composable
private fun GameSpaceFavoritesEmptyState() {
    ArvexEmptyState(
        title = stringResource(R.string.gamespace_favorites_empty_title),
        message = stringResource(R.string.gamespace_favorites_empty_message),
        icon = painterResource(R.drawable.arvex_icon_favorite_outline),
    )
}

@Composable
private fun GameSpaceFavoritesNotInstalledState() {
    ArvexEmptyState(
        title = stringResource(R.string.gamespace_favorites_not_installed_title),
        message = stringResource(R.string.gamespace_favorites_not_installed_message),
        icon = painterResource(R.drawable.arvex_icon_favorite_outline),
    )
}

@Composable
private fun GameSpacePlatformEmptyState() {
    ArvexEmptyState(
        title = stringResource(R.string.gamespace_platform_empty_title),
        message = stringResource(R.string.gamespace_platform_empty),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameSpaceFilterSheet(
    filter: GameAvailabilityFilter,
    favoritesOnly: Boolean,
    onFilterChange: (GameAvailabilityFilter) -> Unit,
    onFavoritesOnlyChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(Unit) { sheetState.show() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ArvexColors.surface,
        contentColor = ArvexColors.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ArvexSpacing.large)
                .padding(bottom = ArvexSpacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(ArvexSpacing.small),
        ) {
            Text(
                text = stringResource(R.string.gamespace_filter_button),
                style = MaterialTheme.typography.headlineSmall,
            )
            listOf(
                GameAvailabilityFilter.All to R.string.gamespace_filter_all,
                GameAvailabilityFilter.Available to R.string.gamespace_filter_available,
                GameAvailabilityFilter.Unavailable to R.string.gamespace_filter_unavailable,
            ).forEach { (option, label) ->
                FilterChip(
                    selected = filter == option,
                    onClick = {
                        onFilterChange(option)
                        onDismiss()
                    },
                    label = {
                        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
                    },
                    // Selection must not rely on fill color alone: a check marks the active
                    // option, and every row reserves the icon slot so labels stay aligned.
                    leadingIcon = {
                        if (filter == option) {
                            Icon(
                                painter = painterResource(R.drawable.arvex_icon_check),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = ArvexColors.onBackground,
                            )
                        } else {
                            Spacer(modifier = Modifier.size(18.dp))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = ArvexSpacing.minTouchTarget),
                )
            }

            // Favorites stays reachable after the old Favorites tab was replaced by the platform
            // selector. It composes with the availability choice above instead of replacing it.
            FilterChip(
                selected = favoritesOnly,
                onClick = {
                    onFavoritesOnlyChange(!favoritesOnly)
                    onDismiss()
                },
                label = {
                    Text(stringResource(R.string.gamespace_filter_favorites), style = MaterialTheme.typography.titleSmall)
                },
                leadingIcon = {
                    if (favoritesOnly) {
                        Icon(
                            painter = painterResource(R.drawable.arvex_icon_check),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = ArvexColors.onBackground,
                        )
                    } else {
                        Spacer(modifier = Modifier.size(18.dp))
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ArvexSpacing.minTouchTarget),
            )

            // Refresh lives here: the approved header holds only the title and Add, so the
            // filter sheet is Refresh's permanent home instead of an overflow menu.
            TextButton(
                onClick = {
                    onRefresh()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ArvexSpacing.minTouchTarget)
                    .testTag(GameSpaceRefreshTestTag),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = ArvexColors.onBackground,
                )
                Spacer(modifier = Modifier.size(ArvexSpacing.small))
                Text(
                    text = stringResource(R.string.gamespace_refresh),
                    style = MaterialTheme.typography.titleSmall,
                    color = ArvexColors.onBackground,
                )
            }
        }
    }
}

@Composable
private fun GameSpaceMessageBar(
    message: GameSpaceMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = message.gameName.orEmpty()
    val text = when (message.kind) {
        GameSpaceMessageKind.GameAdded ->
            stringResource(R.string.gamespace_message_added, name)

        GameSpaceMessageKind.GameHidden ->
            stringResource(R.string.gamespace_message_hidden, name)

        GameSpaceMessageKind.ActionFailed ->
            stringResource(R.string.gamespace_message_failed)

        // Launch failures name the real reason and never claim that the game started.
        GameSpaceMessageKind.LaunchNotInstalled ->
            stringResource(R.string.gamespace_launch_not_installed, name)

        GameSpaceMessageKind.LaunchDisabled ->
            stringResource(R.string.gamespace_launch_disabled, name)

        GameSpaceMessageKind.LaunchTargetMissing ->
            stringResource(R.string.gamespace_launch_target_missing, name)

        GameSpaceMessageKind.LaunchUnsupportedPlatform ->
            stringResource(R.string.gamespace_launch_unsupported_platform)

        GameSpaceMessageKind.LaunchRestricted ->
            stringResource(R.string.gamespace_launch_restricted, name)

        GameSpaceMessageKind.LaunchFailed ->
            stringResource(R.string.gamespace_launch_failed, name)

        GameSpaceMessageKind.AppInfoUnavailable ->
            stringResource(R.string.gamespace_app_info_unavailable)

        GameSpaceMessageKind.UninstallUnavailable ->
            stringResource(R.string.gamespace_uninstall_unavailable)
    }
    val tint = when (message.kind) {
        GameSpaceMessageKind.GameAdded,
        GameSpaceMessageKind.GameHidden -> ArvexColors.onBackground

        else -> ArvexColors.error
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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

@Composable
private fun activeFilterLabel(
    filter: GameAvailabilityFilter,
    favoritesOnly: Boolean = false,
): String? {
    val availabilityLabel = when (filter) {
        GameAvailabilityFilter.All -> null
        GameAvailabilityFilter.Available -> stringResource(R.string.gamespace_filter_available)
        GameAvailabilityFilter.Unavailable -> stringResource(R.string.gamespace_filter_unavailable)
    }
    val favoritesLabel = if (favoritesOnly) {
        stringResource(R.string.gamespace_filter_favorites)
    } else {
        null
    }
    // Return only the active option names here. The caller wraps them with the
    // "Filter games, %1$s selected" string, so returning a wrapped string would
    // nest it and the spoken label would never match the button.
    return when {
        availabilityLabel != null && favoritesLabel != null -> "$availabilityLabel, $favoritesLabel"
        availabilityLabel != null -> availabilityLabel
        favoritesLabel != null -> favoritesLabel
        else -> null
    }
}

private fun GameSortOrder.labelRes(): Int = when (this) {
    GameSortOrder.NameAscending -> R.string.gamespace_sort_name_az
    GameSortOrder.NameDescending -> R.string.gamespace_sort_name_za
    GameSortOrder.RecentlyLaunched -> R.string.gamespace_sort_recent
}

private fun platformLabelRes(platformId: PlatformId): Int = when (platformId) {
    PlatformId.Android -> R.string.gamespace_platform_android
    PlatformId.Steam -> R.string.gamespace_platform_steam
    PlatformId.Epic -> R.string.gamespace_platform_epic
    PlatformId.Emulators -> R.string.gamespace_platform_emulators
    else -> R.string.gamespace_platform_other
}

private fun platformIconRes(platformId: PlatformId): Int = when (platformId) {
    PlatformId.Android -> R.drawable.arvex_icon_android
    PlatformId.Steam -> R.drawable.arvex_icon_steam
    PlatformId.Epic -> R.drawable.arvex_icon_epic
    PlatformId.Emulators -> R.drawable.arvex_icon_emulator
    else -> R.drawable.arvex_icon_platform_other
}

private val CONTENT_MAX_WIDTH = 1200.dp
