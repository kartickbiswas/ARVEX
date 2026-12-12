package com.arvex.gaming.navigation

import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController

/**
 * Selects a top-level destination from the application shell.
 *
 * This is the single navigation action for the five approved destinations (ADR 0008). It is an
 * extension on [NavHostController] so navigation stays outside individual feature screens: the
 * shell owns the controller and calls this action, and no screen knows about other destinations.
 *
 * Behaviour, in one place:
 * - [NavHostController.navigate] moves to the selected destination route.
 * - `popUpTo` the graph's start destination with `saveState = true` keeps one top-level back stack:
 *   the previous destination, and anything nested under it, is popped and its state is saved.
 * - `launchSingleTop = true` means selecting the destination that is already on top reuses that
 *   entry instead of adding a duplicate.
 * - `restoreState = true` restores a destination's saved back stack and state when it is selected
 *   again.
 *
 * Because Home is the graph's start destination, it is never popped and stays the root of the back
 * stack. System Back from a non-Home destination therefore returns to Home, and Back on Home is
 * left to normal Activity behaviour. No custom back handling is added here.
 */
fun NavHostController.navigateToTopLevelDestination(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
