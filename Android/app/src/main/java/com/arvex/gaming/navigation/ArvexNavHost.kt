package com.arvex.gaming.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.arvex.gaming.feature.gamespace.GameSpaceRoute
import com.arvex.gaming.feature.home.HomeRoute
import com.arvex.gaming.feature.portal.PortalScreen
import com.arvex.gaming.feature.store.StoreScreen
import com.arvex.gaming.feature.tools.ToolsScreen

/**
 * The single navigation graph of ARVEX: one destination per approved top-level route.
 *
 * The controller is owned by the caller (the application shell) and passed in, so the back stack and
 * navigation events stay outside this composable. The graph registers exactly [arvexNavDestinations]
 * and starts at [TopLevelDestination.startDestination].
 */
@Composable
fun ArvexNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.startDestination.route,
        modifier = modifier,
    ) {
        arvexNavDestinations.forEach { destination ->
            composable(destination.route) {
                DestinationContent(
                    destination = destination,
                    navController = navController,
                )
            }
        }
    }
}

/**
 * Routes each destination to its own screen. Kept as one exhaustive `when` so route matching is
 * explicit: a destination without a screen is a compile error, not a silent fallback.
 *
 * All destinations are top-level with an app-level navigation rail/bar, so no screen shows its
 * own back action.
 */
@Composable
private fun DestinationContent(
    destination: TopLevelDestination,
    navController: NavHostController,
) {
    when (destination) {
        TopLevelDestination.Home -> HomeRoute(
            onOpenGameSpace = {
                navController.navigateToTopLevelDestination(TopLevelDestination.GameSpace)
            },
        )

        TopLevelDestination.GameSpace -> GameSpaceRoute()
        TopLevelDestination.Portal -> PortalScreen()
        TopLevelDestination.Store -> StoreScreen()
        TopLevelDestination.Tools -> ToolsScreen()
    }
}
