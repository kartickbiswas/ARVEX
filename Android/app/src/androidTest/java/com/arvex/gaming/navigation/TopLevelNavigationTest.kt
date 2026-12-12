package com.arvex.gaming.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Top-level navigation behaviour of the real [ArvexNavHost] graph on a device: selecting the five
 * destinations, single-top selection, the saved per-destination back stack, and system Back.
 *
 * Every assertion reads the real [NavHostController] back stack or the rendered screen, so a mock
 * or a stub cannot make these tests pass.
 */
@RunWith(AndroidJUnit4::class)
class TopLevelNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var controller: NavHostController

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    // Home has no screen title; its first approved section identifies it.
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

    private fun select(destination: TopLevelDestination) {
        composeRule.runOnIdle { controller.navigateToTopLevelDestination(destination) }
        composeRule.waitForIdle()
    }

    private fun backStackRoutes(): List<String> =
        controller.currentBackStack.value.mapNotNull { it.destination.route }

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

    private fun pressSystemBack() {
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun home_is_the_root_of_the_back_stack() {
        launchGraph()
        assertOn(TopLevelDestination.Home)
        assertEquals(listOf(TopLevelDestination.Home.route), backStackRoutes())
    }

    @Test
    fun selecting_game_space_from_home_keeps_home_below_it() {
        launchGraph()
        assertOn(TopLevelDestination.Home)
        select(TopLevelDestination.GameSpace)
        assertOn(TopLevelDestination.GameSpace)
        assertEquals(
            listOf(TopLevelDestination.Home.route, TopLevelDestination.GameSpace.route),
            backStackRoutes(),
        )
    }

    @Test
    fun selecting_portal_from_game_space_keeps_home_as_root() {
        launchGraph()
        select(TopLevelDestination.GameSpace)
        assertOn(TopLevelDestination.GameSpace)
        select(TopLevelDestination.Portal)
        assertOn(TopLevelDestination.Portal)
        assertEquals(
            listOf(TopLevelDestination.Home.route, TopLevelDestination.Portal.route),
            backStackRoutes(),
        )
    }

    @Test
    fun selecting_store_and_tools_works() {
        launchGraph()
        select(TopLevelDestination.Store)
        assertOn(TopLevelDestination.Store)
        select(TopLevelDestination.Tools)
        assertOn(TopLevelDestination.Tools)
        assertEquals(
            listOf(TopLevelDestination.Home.route, TopLevelDestination.Tools.route),
            backStackRoutes(),
        )
    }

    @Test
    fun switching_between_all_top_level_destinations_never_accumulates_entries() {
        launchGraph()
        TopLevelDestination.entries
            .filterNot { it == TopLevelDestination.Home }
            .forEach { destination ->
                select(destination)
                assertOn(destination)
                assertEquals(
                    listOf(TopLevelDestination.Home.route, destination.route),
                    backStackRoutes(),
                )
            }
    }

    @Test
    fun repeating_the_current_selection_does_not_create_duplicate_entries() {
        launchGraph()
        select(TopLevelDestination.Store)
        assertOn(TopLevelDestination.Store)

        select(TopLevelDestination.Store)
        assertOn(TopLevelDestination.Store)

        val routes = backStackRoutes()
        assertEquals(
            "repeated selection must not add a second Store entry, was $routes",
            1,
            routes.count { it == TopLevelDestination.Store.route },
        )
        assertEquals(
            "repeated selection must not change the back stack, was $routes",
            listOf(TopLevelDestination.Home.route, TopLevelDestination.Store.route),
            routes,
        )
    }

    @Test
    fun back_from_game_space_returns_home() {
        launchGraph()
        select(TopLevelDestination.GameSpace)
        pressSystemBack()
        assertOn(TopLevelDestination.Home)
        assertEquals(listOf(TopLevelDestination.Home.route), backStackRoutes())
    }

    @Test
    fun back_from_portal_returns_home() {
        launchGraph()
        select(TopLevelDestination.Portal)
        pressSystemBack()
        assertOn(TopLevelDestination.Home)
    }

    @Test
    fun back_from_store_returns_home() {
        launchGraph()
        select(TopLevelDestination.Store)
        pressSystemBack()
        assertOn(TopLevelDestination.Home)
    }

    @Test
    fun back_from_tools_returns_home() {
        launchGraph()
        select(TopLevelDestination.Tools)
        pressSystemBack()
        assertOn(TopLevelDestination.Home)
    }

    /**
     * Home is the start destination, so the navigation graph cannot pop it. A system Back on Home
     * must reach normal Activity handling, which finishes the Activity; no custom exit dialog and
     * no predictive-back override is installed.
     */
    @Test
    fun back_on_home_follows_normal_activity_behaviour() {
        launchGraph()
        assertOn(TopLevelDestination.Home)
        assertEquals(listOf(TopLevelDestination.Home.route), backStackRoutes())

        // The framework delivers onDestroy after the task is removed, so wait for the real
        // lifecycle event instead of reading the scenario state at an arbitrary moment.
        val destroyed = CountDownLatch(1)
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
                override fun onDestroy(owner: LifecycleOwner) {
                    destroyed.countDown()
                }
            })
        }

        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        assertTrue(
            "Back on Home must destroy the Activity within 5 seconds",
            destroyed.await(5, TimeUnit.SECONDS),
        )
        assertEquals(
            "Back on Home must be handled by the Activity, so the Activity must finish",
            Lifecycle.State.DESTROYED,
            composeRule.activityRule.scenario.state,
        )
    }

    /**
     * Saved-stack proof. The production destinations have no nested screens yet, so this test hosts
     * a test-only nested graph under the real Game Space route and writes a marker into the child
     * entry's `SavedStateHandle`. The marker exists only in that entry's saved state: if the back
     * stack were merely navigated to the same route again, the marker would be absent.
     */
    @Test
    fun switching_away_saves_the_stack_and_returning_restores_it() {
        launchSavedStateGraph()

        composeRule.runOnIdle {
            controller.navigateToTopLevelDestination(TopLevelDestination.GameSpace)
            controller.navigate(GameSpaceChildRoute)
        }
        composeRule.waitForIdle()
        assertEquals(GameSpaceChildRoute, currentRoute())

        composeRule.runOnIdle {
            controller.currentBackStackEntry?.savedStateHandle?.set(StateMarkerKey, "kept")
        }

        select(TopLevelDestination.Portal)
        assertOnRoute(TopLevelDestination.Portal.route)
        assertTrue(
            "the Game Space child must be popped and saved while Portal is shown, was " +
                backStackRoutes(),
            backStackRoutes().none { it == GameSpaceChildRoute },
        )

        select(TopLevelDestination.GameSpace)

        val restoredEntry = controller.getBackStackEntry(GameSpaceChildRoute)
        assertEquals(
            "the restored child entry must keep the state it had before the switch",
            "kept",
            restoredEntry.savedStateHandle.get<String>(StateMarkerKey),
        )
        assertEquals(
            "restoring a saved destination must restore its child, not just the graph root",
            GameSpaceChildRoute,
            currentRoute(),
        )
        composeRule.onNodeWithText(ChildLabel).assertIsDisplayed()
    }

    @Test
    fun selecting_an_already_restored_destination_does_not_duplicate_its_saved_stack() {
        launchSavedStateGraph()

        composeRule.runOnIdle {
            controller.navigateToTopLevelDestination(TopLevelDestination.GameSpace)
            controller.navigate(GameSpaceChildRoute)
        }
        composeRule.waitForIdle()
        assertEquals(GameSpaceChildRoute, currentRoute())

        select(TopLevelDestination.Home)
        select(TopLevelDestination.GameSpace)
        assertEquals(GameSpaceChildRoute, currentRoute())

        select(TopLevelDestination.GameSpace)

        val childCount = controller.currentBackStack.value.count {
            it.destination.route == GameSpaceChildRoute
        }
        assertEquals("restored child must not be duplicated, was ${backStackRoutes()}", 1, childCount)
        assertEquals(GameSpaceChildRoute, currentRoute())
    }

    private fun assertOnRoute(route: String) {
        composeRule.waitForIdle()
        assertEquals(route, currentRoute())
    }

    private fun launchSavedStateGraph() {
        composeRule.setContent {
            ARVEXTheme {
                controller = rememberNavController()
                SavedStateTestNavHost(controller)
            }
        }
        composeRule.waitForIdle()
    }
}

/** Test-only nested graph used to prove that a saved top-level stack is actually restored. */
@Composable
private fun SavedStateTestNavHost(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.startDestination.route,
    ) {
        composable(TopLevelDestination.Home.route) { TestDestinationLabel("home") }
        navigation(
            route = TopLevelDestination.GameSpace.route,
            startDestination = GameSpaceRootRoute,
        ) {
            composable(GameSpaceRootRoute) { TestDestinationLabel("game space root") }
            composable(GameSpaceChildRoute) { TestDestinationLabel(ChildLabel) }
        }
        composable(TopLevelDestination.Portal.route) { TestDestinationLabel("portal") }
        composable(TopLevelDestination.Store.route) { TestDestinationLabel("store") }
        composable(TopLevelDestination.Tools.route) { TestDestinationLabel("tools") }
    }
}

@Composable
private fun TestDestinationLabel(label: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = label)
    }
}

private const val GameSpaceRootRoute = "test.arvex.game_space.root"
private const val GameSpaceChildRoute = "test.arvex.game_space.child"
private const val ChildLabel = "game space child"
private const val StateMarkerKey = "test_marker"
