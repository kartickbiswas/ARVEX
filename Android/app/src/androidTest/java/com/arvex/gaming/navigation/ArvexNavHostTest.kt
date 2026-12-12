package com.arvex.gaming.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import java.util.Collections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end navigation behaviour of the real [ArvexNavHost] graph on a device.
 *
 * Assertions read [NavHostController] state or query the rendered destination title, so they fail if
 * the graph and the UI become disconnected rather than passing against a mock.
 */
@RunWith(AndroidJUnit4::class)
class ArvexNavHostTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var controller: NavHostController

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    /**
     * On-screen destination title. The compact "Games" label is navigation-only. Home has no title
     * of its own; the first approved Home section identifies the screen.
     */
    private fun titleOf(destination: TopLevelDestination): String = when (destination) {
        TopLevelDestination.Home -> context.getString(R.string.home_section_recently_played)
        TopLevelDestination.GameSpace -> context.getString(R.string.destination_game_space)
        TopLevelDestination.Portal -> context.getString(R.string.destination_portal)
        TopLevelDestination.Store -> context.getString(R.string.destination_store)
        TopLevelDestination.Tools -> context.getString(R.string.destination_tools)
    }

    private fun launchGraph() {
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexNavHost(navController = controller)
            }
        }
        composeRule.waitForIdle()
    }

    private fun currentRoute(): String? = controller.currentDestination?.route

    private fun assertOn(destination: TopLevelDestination) {
        composeRule.waitForIdle()
        assertEquals(
            "${destination.id}: expected route ${destination.route}, was ${currentRoute()}",
            destination.route,
            currentRoute(),
        )
        composeRule.onNodeWithText(titleOf(destination)).assertIsDisplayed()
    }

    @Test
    fun home_is_the_initial_destination() {
        launchGraph()
        assertOn(TopLevelDestination.Home)
    }

    @Test
    fun the_graph_registers_exactly_the_five_approved_routes() {
        launchGraph()
        val registered = mutableListOf<String>()
        controller.graph.forEach { destination -> destination.route?.let(registered::add) }
        assertEquals(TopLevelDestination.entries.map { it.route }.toSet(), registered.toSet())
        assertEquals(TopLevelDestination.entries.size, registered.size)
    }

    @Test
    fun every_route_resolves_to_its_own_destination() {
        launchGraph()
        TopLevelDestination.entries.forEach { destination ->
            composeRule.runOnIdle { controller.navigate(destination.route) }
            assertOn(destination)
            assertEquals(destination, TopLevelDestination.fromRoute(currentRoute()))
        }
    }

    @Test
    fun navigating_from_home_to_each_destination_works() {
        launchGraph()
        assertOn(TopLevelDestination.Home)
        val others = TopLevelDestination.entries.filterNot { it == TopLevelDestination.Home }
        assertEquals(4, others.size)
        others.forEach { destination ->
            composeRule.runOnIdle { controller.navigate(destination.route) }
            assertOn(destination)
            composeRule.runOnIdle { controller.popBackStack() }
            assertOn(TopLevelDestination.Home)
        }
    }

    @Test
    fun navigating_between_non_home_destinations_works() {
        launchGraph()
        val others = TopLevelDestination.entries.filterNot { it == TopLevelDestination.Home }
        others.forEach { destination ->
            composeRule.runOnIdle { controller.navigate(destination.route) }
            assertOn(destination)
        }
    }

    @Test
    fun current_destination_updates_as_navigation_changes() {
        launchGraph()
        val visited = mutableListOf<String?>()
        TopLevelDestination.entries.forEach { destination ->
            composeRule.runOnIdle { controller.navigate(destination.route) }
            composeRule.waitForIdle()
            visited += currentRoute()
            composeRule.onNodeWithText(titleOf(destination)).assertIsDisplayed()
        }
        assertEquals(TopLevelDestination.entries.map { it.route }, visited)
    }

    @Test
    fun recomposition_does_not_reset_navigation_state() {
        val trigger = mutableIntStateOf(0)
        val observed = Collections.synchronizedList(mutableListOf<Int>())

        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                RecomposingHost(controller, trigger, observed)
            }
        }
        composeRule.waitForIdle()
        assertTrue("initial composition must be observed, was $observed", observed.contains(0))

        composeRule.runOnIdle { controller.navigate(TopLevelDestination.Store.route) }
        assertOn(TopLevelDestination.Store)
        val backStackBefore = controller.currentBackStack.value.map { it.destination.route }

        // Changing the state forces a genuine recomposition of the host that calls ArvexNavHost.
        composeRule.runOnIdle { trigger.intValue = 1 }
        composeRule.waitForIdle()

        assertTrue(
            "changing the trigger must recompose the host, observed $observed",
            observed.contains(1),
        )
        assertEquals(
            "recomposition must not reset the back stack",
            backStackBefore,
            controller.currentBackStack.value.map { it.destination.route },
        )
        assertOn(TopLevelDestination.Store)
    }
}

/**
 * Hosts [ArvexNavHost] with an external recomposition trigger.
 *
 * [recompositionTrigger] is read during composition, so writing it recomposes this scope and
 * re-invokes the graph with the same controller. Compositions are recorded through [SideEffect],
 * which runs after composition and does not write snapshot state, so observing cannot itself cause
 * another recomposition.
 */
@Composable
private fun RecomposingHost(
    controller: NavHostController,
    recompositionTrigger: State<Int>,
    observedCompositions: MutableList<Int>,
) {
    val trigger = recompositionTrigger.value
    SideEffect { observedCompositions += trigger }
    ArvexNavHost(navController = controller)
}
