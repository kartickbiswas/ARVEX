package com.arvex.gaming.feature.gamespace

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arvex.gaming.app.ArvexApplication

/**
 * Connects the Game Space screen to the application container.
 *
 * This is the only place in the feature that touches the container, so [GameSpaceScreen] stays a
 * pure function of its state and the navigation layer stays free of data-layer types.
 *
 * The ViewModel is scoped to this navigation destination. Its state is collected with
 * [collectAsStateWithLifecycle], so the upstream library scan stops while the screen is not visible
 * and resumes without a new scan during a short transition.
 *
 * Game Space is a top-level destination, so this route owns no back action.
 */
@Composable
fun GameSpaceRoute(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as ArvexApplication).container
    }

    val viewModel: GameSpaceViewModel = viewModel(
        factory = remember(container) {
            GameSpaceViewModel.factory(
                libraryRepository = container.gameLibrary,
                overridesRepository = container.userGameOverrides,
                candidateSource = container.gameCandidates,
                favoritesRepository = container.gameFavorites,
                platformRegistry = container.gamePlatforms,
            )
        },
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val candidates by viewModel.candidates.collectAsStateWithLifecycle()

    GameSpaceScreen(
        state = state,
        candidates = candidates,
        iconProvider = container.gameIcons,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::onClearQuery,
        onSortOrderChange = viewModel::onSortOrderChange,
        onFilterChange = viewModel::onFilterChange,
        onFavoritesOnlyChange = viewModel::onFavoritesOnlyChange,
        onPlatformSelect = viewModel::onPlatformSelect,
        onRefresh = viewModel::refresh,
        onOpenAddGames = viewModel::openAddGames,
        onAddGame = viewModel::add,
        onDismissAddGames = viewModel::dismissAddGames,
        onDismissMessage = viewModel::dismissMessage,
        onToggleFavorite = viewModel::onToggleFavorite,
        modifier = modifier,
    )
}
