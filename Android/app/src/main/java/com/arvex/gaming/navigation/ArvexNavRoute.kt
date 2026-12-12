package com.arvex.gaming.navigation

/**
 * The routes registered by [ArvexNavHost], in approved order.
 *
 * Derived from [TopLevelDestination] so the graph cannot drift from the destination model: adding,
 * removing or renaming a destination changes the registered graph in exactly one place.
 */
internal val arvexNavDestinations: List<TopLevelDestination> = TopLevelDestination.entries
