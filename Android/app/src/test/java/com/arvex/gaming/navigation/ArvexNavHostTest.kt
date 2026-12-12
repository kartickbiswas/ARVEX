package com.arvex.gaming.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The navigation graph must be driven by the approved [TopLevelDestination] model rather than by a
 * second list of routes. These host JVM tests pin the routing contract that [ArvexNavHost] consumes.
 */
class ArvexNavHostTest {

    @Test
    fun `the graph registers exactly the five approved routes`() {
        assertEquals(
            listOf("arvex.home", "arvex.game_space", "arvex.portal", "arvex.store", "arvex.tools"),
            arvexNavDestinations.map { it.route },
        )
    }

    @Test
    fun `every registered route resolves to the destination that owns it`() {
        arvexNavDestinations.forEach { destination ->
            assertSame(
                "route ${destination.route} must resolve to its own destination",
                destination,
                TopLevelDestination.fromRoute(destination.route),
            )
        }
    }

    @Test
    fun `no registered route is unknown to the destination model`() {
        val approvedRoutes = TopLevelDestination.entries.map { it.route }.toSet()
        arvexNavDestinations.forEach { destination ->
            assertTrue(
                "route ${destination.route} is not an approved destination route",
                approvedRoutes.contains(destination.route),
            )
        }
    }

    @Test
    fun `the graph registers no duplicate routes`() {
        val routes = arvexNavDestinations.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }
}
