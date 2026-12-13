package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.designsystem.component.ArvexEmptyState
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

/** Stable hook for the compact add action, including its 48 dp touch target. */
const val GameSpaceAddButtonTestTag: String = "arvex.gamespace.add"

/** Stable hook for the filter action inside the search field. */
const val GameSpaceSearchFilterTestTag: String = "arvex.gamespace.search_filter"

/** Stable hook for the independent filter action in the bottom control row. */
const val GameSpaceBottomFilterTestTag: String = "arvex.gamespace.bottom_filter"

/** Stable hook for the current-sort control. */
const val GameSpaceSortControlTestTag: String = "arvex.gamespace.sort"

/** Stable hook for one library tab. */
internal fun gameSpaceTabTestTag(tab: GameSpaceTab): String =
    "arvex.gamespace.tab.${tab.name}"

/** Stable hook for one library card, keyed by package identity. */
internal fun gameSpaceCardTestTag(packageName: PackageName): String =
    "arvex.gamespace.card.${packageName.value}"

/** Stable hook for a card's launcher artwork, so a test can prove the icon was really drawn. */
internal const val GameSpaceArtworkTestTag: String = "arvex.gamespace.artwork"

/** Portrait cover proportion taken from the approved reference cards. */
private const val CARD_ARTWORK_ASPECT_RATIO = 0.68f

/**
 * The installed-game library.
 *
 * The composable is stateless: every value comes from [state] and every action leaves through a
 * callback, so a test can render any phase without a repository, a device or a real scan.
 *
 * Layout follows the reference: a compact app bar, underlined library tabs, a pill search field and
 * a portrait card grid with pinned sort/filter controls. The global ARVEX navigation remains owned by
 * the shell; only this screen's back affordance is wired through [onNavigateBack].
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
    onSourceSelect: (GameSpaceSource) -> Unit,
    onRefresh: () -> Unit,
    onOpenAddGames: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit = {},
    onToggleFavorite: (Game) -> Unit = {},
    onTabSelect: (GameSpaceTab) -> Unit = {},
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
    val appBarPadding = (horizontalPadding - ArvexSpacing.medium)
        .coerceAtLeast(ArvexSpacing.extraSmall)

    var isFilterSheetVisible by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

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
            Column(
                modifier = Modifier
                    .widthIn(max = CONTENT_MAX_WIDTH)
                    .fillMaxSize(),
            ) {
                GameSpaceTopBar(
                    availableSources = state.availableSources,
                    selectedSource = state.selectedSource,
                    onNavigateBack = onNavigateBack,
                    onAddGames = onOpenAddGames,
                    onSearchClick = {
                        searchFocusRequester.requestFocus()
                        keyboardController?.show()
                    },
                    onRefresh = onRefresh,
                    onSourceSelect = onSourceSelect,
                    modifier = Modifier.padding(horizontal = appBarPadding),
                )

                GameSpaceTabs(
                    selectedTab = state.selectedTab,
                    onTabSelect = { tab ->
                        // Leaving the search field should not leave the keyboard covering the
                        // selected tab's content.
                        focusManager.clearFocus()
                        onTabSelect(tab)
                    },
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )

                GameSpaceSearchField(
                    query = state.query,
                    filter = state.filter,
                    onQueryChange = onQueryChange,
                    onClearQuery = onClearQuery,
                    onFilterClick = {
                        focusManager.clearFocus()
                        isFilterSheetVisible = true
                    },
                    focusRequester = searchFocusRequester,
                    modifier = Modifier.padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        top = ArvexSpacing.medium,
                        bottom = ArvexSpacing.small,
                    ),
                )

                if (
                    state.selectedTab != GameSpaceTab.Favorites &&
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
                        columns = GridCells.Fixed(rememberColumnCount(widthClass)),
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
                            state.selectedTab == GameSpaceTab.Collections ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceCollectionsState()
                                }

                            !state.isLoaded -> item(span = { GridItemSpan(maxLineSpan) }) {
                                GameSpaceStatusPanel(
                                    phase = state.phase,
                                    onRefresh = onRefresh,
                                )
                            }

                            state.selectedTab == GameSpaceTab.Favorites &&
                                state.favoriteState is GameSpaceFavoritesUiState.Loading ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesLoadingState()
                                }

                            state.selectedTab == GameSpaceTab.Favorites &&
                                state.favoriteState is GameSpaceFavoritesUiState.Failed ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesFailedState()
                                }

                            state.selectedTab == GameSpaceTab.Favorites &&
                                state.favoriteState is GameSpaceFavoritesUiState.Available &&
                                state.favoriteState.packages.isEmpty() ->
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GameSpaceFavoritesEmptyState()
                                }

                            state.selectedTab == GameSpaceTab.Favorites &&
                                state.favoriteState is GameSpaceFavoritesUiState.Available &&
                                state.installedFavoriteCount == 0 ->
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
                                        if (state.isSearchActive) {
                                            R.string.gamespace_no_matches_message
                                        } else {
                                            R.string.gamespace_no_matches_filter_message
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
                                )
                            }
                        }
                    }
                }

                GameSpaceBottomControls(
                    sortOrder = state.sortOrder,
                    filter = state.filter,
                    onSortOrderChange = onSortOrderChange,
                    onFilterClick = {
                        focusManager.clearFocus()
                        isFilterSheetVisible = true
                    },
                    modifier = Modifier.padding(
                        horizontal = horizontalPadding,
                        vertical = ArvexSpacing.medium,
                    ),
                )
            }
        }
    }

    if (isFilterSheetVisible) {
        GameSpaceFilterSheet(
            filter = state.filter,
            onFilterChange = onFilterChange,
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
}

/**
 * Compact reference app bar: back, title, a small add action, search and overflow.
 *
 * Refresh lives in the overflow so it is available without the permanent header button the
 * reference omits. The source list is also honest: only sources the pipeline actually provides are
 * offered, and the current one is checked.
 */
@Composable
private fun GameSpaceTopBar(
    availableSources: List<GameSpaceSource>,
    selectedSource: GameSpaceSource,
    onNavigateBack: () -> Unit,
    onAddGames: () -> Unit,
    onSearchClick: () -> Unit,
    onRefresh: () -> Unit,
    onSourceSelect: (GameSpaceSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigateBack) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_back),
                contentDescription = stringResource(R.string.gamespace_back),
                modifier = Modifier.size(22.dp),
            )
        }

        Text(
            text = stringResource(R.string.gamespace_title),
            modifier = Modifier
                .weight(1f)
                .padding(start = ArvexSpacing.extraSmall),
            style = MaterialTheme.typography.titleLarge,
            color = ArvexColors.onBackground,
            // Two lines keep the destination title readable at 200% font scale without hiding
            // the search and overflow actions.
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        GameSpaceAddButton(onClick = onAddGames)

        IconButton(onClick = onSearchClick) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_search),
                contentDescription = stringResource(R.string.gamespace_search_action),
                modifier = Modifier.size(22.dp),
                tint = ArvexColors.onBackground,
            )
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    painter = painterResource(R.drawable.arvex_icon_more_vert),
                    contentDescription = stringResource(R.string.gamespace_more_options),
                    modifier = Modifier.size(22.dp),
                    tint = ArvexColors.onBackground,
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = ArvexColors.surfaceElevated,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.gamespace_refresh)) },
                    onClick = {
                        menuExpanded = false
                        onRefresh()
                    },
                )
                HorizontalDivider(color = ArvexColors.outline)
                availableSources.forEach { source ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(
                                    R.string.gamespace_source_item,
                                    stringResource(source.labelRes()),
                                ),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onSourceSelect(source)
                        },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.arvex_icon_phone),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = ArvexColors.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (source == selectedSource) {
                                Icon(
                                    painter = painterResource(R.drawable.arvex_icon_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = ArvexColors.success,
                                )
                            }
                        },
                    )
                }
            }
        }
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
 * Compact underlined library tabs.
 *
 * A custom row is used instead of a fixed-height tab component so labels can wrap at 200% font
 * scale instead of being clipped. Each tab keeps a 48 dp minimum target.
 */
@Composable
private fun GameSpaceTabs(
    selectedTab: GameSpaceTab,
    onTabSelect: (GameSpaceTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            GameSpaceTab.entries.forEach { tab ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = ArvexSpacing.minTouchTarget)
                        .testTag(gameSpaceTabTestTag(tab))
                        .selectable(
                            selected = tab == selectedTab,
                            role = Role.Tab,
                            onClick = { onTabSelect(tab) },
                        )
                        .padding(
                            horizontal = ArvexSpacing.extraSmall,
                            vertical = ArvexSpacing.small,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(tab.labelRes()),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (tab == selectedTab) {
                            ArvexColors.onBackground
                        } else {
                            ArvexColors.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            GameSpaceTab.entries.forEach { tab ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    if (tab == selectedTab) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(2.dp)
                                .background(ArvexColors.primary),
                        )
                    } else {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        }
    }
}

/**
 * Search with the filter control inside the field.
 *
 * The search icon in the app bar requests focus on this field. Both trailing actions keep their own
 * 48 dp target and their own description; the filter sheet clears focus first so it never fights the
 * keyboard.
 */
@Composable
private fun GameSpaceSearchField(
    query: String,
    filter: GameAvailabilityFilter,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onFilterClick: () -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(GameSpaceSearchTestTag)
            .focusRequester(focusRequester),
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilter = activeFilterLabel(filter)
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
 * The pinned bottom control row: the current sort mode on the left, an independent availability
 * filter on the right. Sorting opens a small menu instead of adding another permanent control.
 */
@Composable
private fun GameSpaceBottomControls(
    sortOrder: GameSortOrder,
    filter: GameAvailabilityFilter,
    onSortOrderChange: (GameSortOrder) -> Unit,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ArvexSpacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            var menuExpanded by remember { mutableStateOf(false) }

            Surface(
                onClick = {
                    focusManager.clearFocus()
                    menuExpanded = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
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
                        painter = painterResource(R.drawable.arvex_icon_chevron_right),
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

        GameSpaceBottomFilterButton(
            filter = filter,
            onClick = onFilterClick,
        )
    }
}

@Composable
private fun GameSpaceBottomFilterButton(
    filter: GameAvailabilityFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilter = activeFilterLabel(filter)
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(52.dp)
            .testTag(GameSpaceBottomFilterTestTag),
        shape = RoundedCornerShape(ArvexSpacing.large),
        color = if (activeFilter == null) {
            ArvexColors.surfaceElevated
        } else {
            ArvexColors.primaryContainer
        },
        contentColor = if (activeFilter == null) {
            ArvexColors.onSurfaceVariant
        } else {
            ArvexColors.accentText
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (activeFilter == null) ArvexColors.outline else ArvexColors.primary,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.arvex_icon_filter),
                contentDescription = when (activeFilter) {
                    null -> stringResource(R.string.gamespace_filter_bottom)
                    else -> stringResource(R.string.gamespace_filter_bottom_active, activeFilter)
                },
                modifier = Modifier.size(22.dp),
            )
        }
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
 * One library card: a portrait cover surface, the game title in a fixed-height panel and compact
 * installed/favorite indicators.
 *
 * Launcher icons are the only artwork the application can read, so they are fitted, never cropped or
 * stretched, inside the same portrait cover area a real cover would occupy. A real cover is not
 * bundled or downloaded: the Store has no approved cover-art source yet. The favorite control is a
 * sibling overlay, so it never triggers a card action.
 */
@Composable
internal fun GameSpaceGameCard(
    game: Game,
    isInstalled: Boolean,
    isFavorite: Boolean?,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    iconProvider: GameIconProvider? = null,
) {
    val artwork = rememberGameArtwork(iconProvider, game.packageName)
    val titleLines = rememberReservedTitleLines()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(gameSpaceCardTestTag(game.packageName)),
        shape = RoundedCornerShape(ArvexSpacing.medium),
        colors = CardDefaults.cardColors(containerColor = ArvexColors.surfaceElevated),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(CARD_ARTWORK_ASPECT_RATIO)
                    .background(ArvexColors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (artwork != null) {
                    Image(
                        painter = artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag(GameSpaceArtworkTestTag),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.arvex_nav_gamepad),
                        contentDescription = null,
                        tint = ArvexColors.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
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
                            .padding(ArvexSpacing.extraSmall)
                            .size(ArvexSpacing.minTouchTarget),
                    ) {
                        // Quiet 28 dp badge inside the 48 dp touch target.
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(
                                    color = ArvexColors.background.copy(alpha = 0.82f),
                                    shape = CircleShape,
                                ),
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
                                modifier = Modifier.size(15.dp),
                                tint = if (isFavorite) {
                                    ArvexColors.accentText
                                } else {
                                    ArvexColors.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }

            Text(
                text = game.displayName,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = ArvexSpacing.small,
                        vertical = ArvexSpacing.small,
                    ),
                // Every card reserves exactly the same title height, so a short name and a
                // long one can never change their card's size.
                minLines = titleLines,
                maxLines = titleLines,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleSmall,
                color = ArvexColors.onBackground,
            )
        }
    }
}

/** A compact installed marker; the check glyph carries the meaning for TalkBack. */
@Composable
private fun GameSpaceInstalledBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(22.dp),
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
                modifier = Modifier.size(13.dp),
                tint = ArvexColors.success,
            )
        }
    }
}

/**
 * Two reserved title lines at the default font scale, more when the user scales text up.
 *
 * The count only ever depends on the font scale, never on a game's name, so every card in one grid
 * reserves the same height while long names still wrap instead of being cut off.
 */
@Composable
private fun rememberReservedTitleLines(): Int {
    val fontScale = LocalDensity.current.fontScale
    return when {
        fontScale <= 1.3f -> 2
        fontScale <= 1.75f -> 3
        else -> 4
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
private fun GameSpaceCollectionsState() {
    ArvexEmptyState(
        title = stringResource(R.string.gamespace_collections_title),
        message = stringResource(R.string.gamespace_collections_message),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameSpaceFilterSheet(
    filter: GameAvailabilityFilter,
    onFilterChange: (GameAvailabilityFilter) -> Unit,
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
        }
    }
}

@Composable
private fun GameSpaceMessageBar(
    message: GameSpaceMessage,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text = when (message.kind) {
        GameSpaceMessageKind.GameAdded ->
            stringResource(R.string.gamespace_message_added, message.gameName.orEmpty())

        GameSpaceMessageKind.GameHidden ->
            stringResource(R.string.gamespace_message_hidden, message.gameName.orEmpty())

        GameSpaceMessageKind.ActionFailed ->
            stringResource(R.string.gamespace_message_failed)
    }
    val tint = if (message.kind == GameSpaceMessageKind.ActionFailed) {
        ArvexColors.error
    } else {
        ArvexColors.onBackground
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
private fun activeFilterLabel(filter: GameAvailabilityFilter): String? = when (filter) {
    GameAvailabilityFilter.All -> null
    GameAvailabilityFilter.Available -> stringResource(R.string.gamespace_filter_available)
    GameAvailabilityFilter.Unavailable -> stringResource(R.string.gamespace_filter_unavailable)
}

private fun GameSpaceTab.labelRes(): Int = when (this) {
    GameSpaceTab.AllGames -> R.string.gamespace_tab_all
    GameSpaceTab.Favorites -> R.string.gamespace_tab_favorites
    GameSpaceTab.Collections -> R.string.gamespace_tab_collections
}

private fun GameSortOrder.labelRes(): Int = when (this) {
    GameSortOrder.NameAscending -> R.string.gamespace_sort_name_az
    GameSortOrder.NameDescending -> R.string.gamespace_sort_name_za
}

private fun GameSpaceSource.labelRes(): Int = when (this) {
    GameSpaceSource.Phone -> R.string.gamespace_source_phone
}

private val CONTENT_MAX_WIDTH = 1200.dp
