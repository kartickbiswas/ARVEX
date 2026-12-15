package com.arvex.gaming.feature.home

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
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.arvex.gaming.app.ArvexApplication
import com.arvex.gaming.core.data.game.GameManagementIntents
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.model.PackageName

/**
 * Connects the Home screen to the application container.
 *
 * This is the only place in the feature that touches the container, so [HomeScreen] stays a pure
 * function of its state and the navigation layer stays free of data-layer types.
 *
 * The ViewModel is scoped to the Home destination and its state is collected with
 * [collectAsStateWithLifecycle]. That lifecycle is what keeps the performance overview
 * foreground-only: when Home is not visible, the state subscription stops and the device flow is
 * cancelled.
 *
 * Android-only actions live here, next to the real Activity: app info uses the application context,
 * uninstall uses an Activity result so Android keeps its own confirmation dialog, and a suggestion
 * opens its verified official HTTPS destination. Package changes (install, uninstall, enable,
 * update) refresh the shared library, which is cheaper and more accurate than rescanning every time
 * the screen resumes.
 *
 * @param onOpenGameSpace the approved navigation to Game Space, used by the Installed Games
 *   "View all" action. The screen itself never knows about other destinations.
 */
@Composable
fun HomeRoute(
    onOpenGameSpace: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = remember(context) {
        (context.applicationContext as ArvexApplication).container
    }

    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) {
            HomeViewModel.factory(
                libraryRepository = container.gameLibrary,
                overridesRepository = container.userGameOverrides,
                activityRepository = container.gameActivity,
                performanceRepository = container.devicePerformance,
                suggestedCatalog = container.suggestedGames,
                featuredCatalog = container.featuredContent,
                launchCoordinator = container.gameLaunchCoordinator,
            )
        },
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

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

    HomeScreen(
        state = state,
        onLaunch = viewModel::launch,
        onOpenManagement = viewModel::onGameLongPress,
        onDismissManagement = viewModel::dismissManagement,
        onViewAllGames = onOpenGameSpace,
        onFeaturedAction = { item ->
            when (val action = item.action) {
                is FeaturedAction.OpenDestination -> {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, action.url.toUri()))
                    } catch (missing: ActivityNotFoundException) {
                        viewModel.onDestinationUnavailable(item)
                    } catch (restricted: SecurityException) {
                        viewModel.onDestinationUnavailable(item)
                    }
                }

                // An ARVEX announcement may open the approved internal destination.
                FeaturedAction.OpenGameSpace -> onOpenGameSpace()

                // Informative items are not actions; the screen draws them without a click.
                FeaturedAction.None -> Unit
            }
        },
        onSuggestionClick = { suggestion ->
            try {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, suggestion.officialUrl.toUri()),
                )
            } catch (missing: ActivityNotFoundException) {
                viewModel.onDestinationUnavailable(suggestion)
            } catch (restricted: SecurityException) {
                viewModel.onDestinationUnavailable(suggestion)
            }
        },
        onDismissMessage = viewModel::dismissMessage,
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
        onRefresh = viewModel::refresh,
        iconProvider = container.gameIcons,
        modifier = modifier,
    )
}
