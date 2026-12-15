package com.arvex.gaming.feature.gamespace

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arvex.gaming.app.ArvexApplication
import com.arvex.gaming.core.data.game.GameManagementIntents
import com.arvex.gaming.core.model.PackageName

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
 * Android-only actions live here, next to the real Activity: app details uses the application
 * context, and uninstall uses an Activity result so Android keeps its own confirmation dialog.
 * Package changes (install, uninstall, enable, update) refresh the library, which is cheaper and
 * more accurate than rescanning every time the screen resumes.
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
                launchCoordinator = container.gameLaunchCoordinator,
                activityRepository = container.gameActivity,
            )
        },
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val candidates by viewModel.candidates.collectAsStateWithLifecycle()
    val managementGame by viewModel.managementGame.collectAsStateWithLifecycle()

    val uninstallLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        // Android reports a confirmed removal. Cancelling leaves the library untouched.
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.dismissManagement()
            viewModel.refresh()
        }
    }

    // A package change anywhere (system settings, Play Store, another app) makes the scan stale.
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receivingContext: Context?, intent: Intent?) {
                val changed = intent?.data?.schemeSpecificPart ?: return
                if (PackageName.isValid(changed)) viewModel.refresh()
            }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    GameSpaceScreen(
        state = state,
        candidates = candidates,
        managementGame = managementGame,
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
        onLaunch = viewModel::launch,
        onOpenManagement = viewModel::onGameLongPress,
        onDismissManagement = viewModel::dismissManagement,
        onRequestAppInfo = { game ->
            try {
                context.startActivity(GameManagementIntents.appDetails(game.packageName.value))
            } catch (missing: ActivityNotFoundException) {
                viewModel.onAppInfoUnavailable()
            } catch (restricted: SecurityException) {
                viewModel.onAppInfoUnavailable()
            }
        },
        onRequestUninstall = { game ->
            try {
                uninstallLauncher.launch(
                    GameManagementIntents.uninstall(game.packageName.value),
                )
            } catch (missing: ActivityNotFoundException) {
                viewModel.onUninstallUnavailable()
            } catch (restricted: SecurityException) {
                viewModel.onUninstallUnavailable()
            }
        },
        onHide = viewModel::hide,
        modifier = modifier,
    )
}
