package com.arvex.gaming.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The compact bottom navigation of the adaptive shell, hosted with the real [ArvexNavHost] graph.
 *
 * Assertions read the rendered semantics tree and the real [NavHostController] back stack, so a stub
 * shell or a disconnected item cannot make these tests pass.
 */
@RunWith(AndroidJUnit4::class)
class ArvexAdaptiveNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun compactLabelOf(destination: TopLevelDestination): String =
        context.getString(destination.compactLabelRes)

    private fun launchShell(widthClass: ArvexWidthClass = ArvexWidthClass.Compact) {
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexAdaptiveNavigation(
                    navController = controller,
                    widthClass = widthClass,
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun currentRoute(): String? = controller.currentDestination?.route

    private fun backStackRoutes(): List<String> =
        controller.currentBackStack.value.mapNotNull { it.destination.route }

    private fun navItem(label: String) = composeRule.onNode(hasText(label) and isSelectable())

    private fun select(label: String) {
        navItem(label).performClick()
        composeRule.waitForIdle()
    }

    /** The five navigation items in visual order (left to right), read from the semantics tree. */
    private fun navigationItemsInVisualOrder() =
        composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes()
            .sortedBy { node -> node.boundsInRoot.left }

    private fun itemLabels(): List<String> = navigationItemsInVisualOrder().map { node ->
        node.config.getOrNull(SemanticsProperties.Text)
            ?.joinToString(separator = "") { it.text }
            .orEmpty()
    }

    @Test
    fun compact_width_shows_the_bottom_navigation_bar() {
        launchShell()
        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertIsDisplayed()
    }

    @Test
    fun compact_bar_shows_exactly_five_destinations_in_approved_order() {
        launchShell()

        val expected = listOf(
            TopLevelDestination.Home,
            TopLevelDestination.GameSpace,
            TopLevelDestination.Portal,
            TopLevelDestination.Store,
            TopLevelDestination.Tools,
        )
        assertEquals(
            "nav items must be the five approved destinations in order",
            expected.map(::compactLabelOf),
            itemLabels(),
        )
    }

    @Test
    fun home_is_selected_initially_and_the_others_are_not() {
        launchShell()

        navItem(compactLabelOf(TopLevelDestination.Home)).assertIsSelected()
        TopLevelDestination.entries
            .filterNot { it == TopLevelDestination.Home }
            .forEach { destination ->
                navItem(compactLabelOf(destination)).assertIsNotSelected()
            }
        assertEquals(TopLevelDestination.Home.route, currentRoute())
    }

    @Test
    fun selecting_games_navigates_to_game_space_and_updates_the_selection() {
        launchShell()
        assertEquals(TopLevelDestination.Home.route, currentRoute())

        select(compactLabelOf(TopLevelDestination.GameSpace))

        assertEquals(TopLevelDestination.GameSpace.route, currentRoute())
        navItem(compactLabelOf(TopLevelDestination.GameSpace)).assertIsSelected()
        navItem(compactLabelOf(TopLevelDestination.Home)).assertIsNotSelected()
        // The navigation label is "Games"; the destination title stays the full "Game Space".
        composeRule.onNodeWithText(context.getString(R.string.destination_game_space))
            .assertIsDisplayed()
    }

    @Test
    fun selecting_portal_store_and_tools_navigates_to_their_routes() {
        launchShell()

        listOf(
            TopLevelDestination.Portal,
            TopLevelDestination.Store,
            TopLevelDestination.Tools,
        ).forEach { destination ->
            select(compactLabelOf(destination))
            assertEquals(destination.route, currentRoute())
            navItem(compactLabelOf(destination)).assertIsSelected()
            assertEquals(
                "only Home and the selected destination may stay on the stack",
                listOf(TopLevelDestination.Home.route, destination.route),
                backStackRoutes(),
            )
        }
    }

    @Test
    fun reselecting_the_same_destination_does_not_duplicate_it() {
        launchShell()
        val games = compactLabelOf(TopLevelDestination.GameSpace)

        select(games)
        select(games)

        val routes = backStackRoutes()
        assertEquals(
            "reselecting Games must not add a second Game Space entry, was $routes",
            1,
            routes.count { it == TopLevelDestination.GameSpace.route },
        )
        assertEquals(
            listOf(TopLevelDestination.Home.route, TopLevelDestination.GameSpace.route),
            routes,
        )
        navItem(games).assertIsSelected()
    }

    @Test
    fun back_from_a_selected_destination_returns_home_and_updates_the_selection() {
        launchShell()
        select(compactLabelOf(TopLevelDestination.Store))

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertEquals(TopLevelDestination.Home.route, currentRoute())
        navItem(compactLabelOf(TopLevelDestination.Home)).assertIsSelected()
    }

    @Test
    fun navigation_items_expose_labels_selected_state_and_the_tab_role() {
        launchShell()

        val items = navigationItemsInVisualOrder()
        assertEquals(5, items.size)
        items.forEach { node ->
            assertEquals(Role.Tab, node.config.getOrNull(SemanticsProperties.Role))
        }

        val gameSpaceItem = navigationItemsInVisualOrder().first { node ->
            node.config.getOrNull(SemanticsProperties.Text)
                ?.any { it.text == compactLabelOf(TopLevelDestination.GameSpace) } == true
        }
        assertEquals(
            "the compact Games item must keep the full destination name for accessibility",
            listOf(context.getString(R.string.destination_game_space)),
            gameSpaceItem.config.getOrNull(SemanticsProperties.ContentDescription),
        )
    }

    @Test
    fun navigation_items_meet_the_48_dp_minimum_target() {
        launchShell()

        val minimum = 48.dp
        navigationItemsInVisualOrder().forEach { node ->
            val width = with(composeRule.density) { node.size.width.toDp() }
            val height = with(composeRule.density) { node.size.height.toDp() }
            assertTrue(
                "${itemLabels()} item must be at least $minimum, was ${width}x${height}",
                width >= minimum && height >= minimum,
            )
        }
    }

    /**
     * Compact to medium to expanded and back to compact. Only the presentation may change: the same
     * controller must survive and the current destination must stay on screen.
     */
    @Test
    fun switching_compact_medium_expanded_compact_preserves_the_controller_and_destination() {
        val widthClass = mutableStateOf(ArvexWidthClass.Compact)
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                ArvexAdaptiveNavigation(
                    navController = controller,
                    widthClass = widthClass.value,
                )
            }
        }
        composeRule.waitForIdle()

        val controllerBefore = controller
        select(compactLabelOf(TopLevelDestination.Store))
        assertEquals(TopLevelDestination.Store.route, currentRoute())

        listOf(
            ArvexWidthClass.Medium,
            ArvexWidthClass.Expanded,
            ArvexWidthClass.Compact,
        ).forEach { next ->
            composeRule.runOnIdle { widthClass.value = next }
            composeRule.waitForIdle()

            assertSame(
                "changing to $next must not recreate the navigation controller",
                controllerBefore,
                controller,
            )
            assertEquals(
                "changing to $next must not reset the back stack",
                listOf(TopLevelDestination.Home.route, TopLevelDestination.Store.route),
                backStackRoutes(),
            )
            assertEquals(
                "changing to $next must keep the current destination",
                TopLevelDestination.Store.route,
                currentRoute(),
            )
        }
    }

    @Test
    fun medium_width_shows_the_rail_and_not_the_bottom_bar() {
        launchShell(widthClass = ArvexWidthClass.Medium)

        composeRule.onNodeWithTag(ArvexNavigationRailTestTag).assertIsDisplayed()
        composeRule.onNodeWithTag(ArvexBottomBarTestTag).assertDoesNotExist()
        assertEquals(5, composeRule.onAllNodes(isSelectable()).fetchSemanticsNodes().size)
    }
}
