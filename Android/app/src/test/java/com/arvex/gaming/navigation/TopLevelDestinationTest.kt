package com.arvex.gaming.navigation

import com.arvex.gaming.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour of the central five-destination navigation model defined by ADR 0008.
 *
 * These are host JVM tests, so no Android context is available to resolve a resource id to its text.
 * Each label and icon id is therefore compared against the app's generated `R` constant it is meant
 * to designate. That is an identity check rather than a value check: a hard-coded integer would fail
 * it, and so would a destination wired to the wrong `R.string` entry.
 */
class TopLevelDestinationTest {

    private val destinations: List<TopLevelDestination> = TopLevelDestination.entries

    @Test
    fun `there are exactly five top level destinations`() {
        assertEquals(5, destinations.size)
    }

    @Test
    fun `destination order is home game space portal store tools`() {
        assertEquals(
            listOf("home", "game_space", "portal", "store", "tools"),
            destinations.map { it.id },
        )
    }

    @Test
    fun `home is the start destination`() {
        assertSame(TopLevelDestination.Home, TopLevelDestination.startDestination)
    }

    @Test
    fun `every route identifier is unique and stable`() {
        val routes = destinations.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(
            setOf("arvex.home", "arvex.game_space", "arvex.portal", "arvex.store", "arvex.tools"),
            routes.toSet(),
        )
    }

    @Test
    fun `every destination has a non-zero full and compact label resource id`() {
        destinations.forEach { destination ->
            assertNotEquals(
                "${destination.id} full label resource id must be set",
                0,
                destination.labelRes,
            )
            assertNotEquals(
                "${destination.id} compact label resource id must be set",
                0,
                destination.compactLabelRes,
            )
        }
    }

    @Test
    fun `every full label quotes its own destination string resource`() {
        val expected = mapOf(
            TopLevelDestination.Home to R.string.destination_home,
            TopLevelDestination.GameSpace to R.string.destination_game_space,
            TopLevelDestination.Portal to R.string.destination_portal,
            TopLevelDestination.Store to R.string.destination_store,
            TopLevelDestination.Tools to R.string.destination_tools,
        )
        assertEquals(destinations.toSet(), expected.keys)
        expected.forEach { (destination, labelRes) ->
            assertEquals(
                "${destination.id} full label must quote R.string for that destination",
                labelRes,
                destination.labelRes,
            )
        }
    }

    @Test
    fun `game space is labelled game space in full and games when compact`() {
        assertEquals(R.string.destination_game_space, TopLevelDestination.GameSpace.labelRes)
        assertEquals(
            R.string.destination_game_space_compact,
            TopLevelDestination.GameSpace.compactLabelRes,
        )
    }

    @Test
    fun `the other destinations use the same label in full and compact form`() {
        val others = destinations.filterNot { it == TopLevelDestination.GameSpace }
        assertEquals(4, others.size)
        others.forEach { destination ->
            assertEquals(
                "${destination.id} compact label must match its full label",
                destination.labelRes,
                destination.compactLabelRes,
            )
        }
    }

    @Test
    fun `full labels are distinct across destinations`() {
        val fullLabels = destinations.map { it.labelRes }
        assertEquals(fullLabels.size, fullLabels.toSet().size)
    }

    @Test
    fun `every destination has a non-zero drawable icon resource and a stable icon key`() {
        destinations.forEach { destination ->
            assertNotEquals(
                "${destination.id} icon resource id must be set",
                0,
                destination.iconRes,
            )
            assertTrue(
                "${destination.id} must carry a stable icon key",
                destination.iconKey.isNotBlank(),
            )
        }
    }

    @Test
    fun `every icon quotes its own vector drawable resource`() {
        val expected = mapOf(
            TopLevelDestination.Home to R.drawable.arvex_nav_home,
            TopLevelDestination.GameSpace to R.drawable.arvex_nav_gamepad,
            TopLevelDestination.Portal to R.drawable.arvex_nav_portal,
            TopLevelDestination.Store to R.drawable.arvex_nav_store,
            TopLevelDestination.Tools to R.drawable.arvex_nav_tools,
        )
        assertEquals(destinations.toSet(), expected.keys)
        expected.forEach { (destination, iconRes) ->
            assertEquals(
                "${destination.id} icon must quote R.drawable for that destination",
                iconRes,
                destination.iconRes,
            )
        }
    }

    @Test
    fun `icon resources are distinct across destinations`() {
        val icons = destinations.map { it.iconRes }
        assertEquals(icons.size, icons.toSet().size)
    }
}
