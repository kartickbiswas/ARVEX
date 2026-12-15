package com.arvex.gaming.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.domain.BatteryReading
import com.arvex.gaming.core.domain.CpuReading
import com.arvex.gaming.core.domain.CpuUtilizationReading
import com.arvex.gaming.core.domain.FeaturedAction
import com.arvex.gaming.core.domain.FeaturedItem
import com.arvex.gaming.core.domain.FeaturedKind
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.MemoryReading
import com.arvex.gaming.core.domain.MetricReading
import com.arvex.gaming.core.domain.MetricUnavailability
import com.arvex.gaming.core.domain.PerformanceSnapshot
import com.arvex.gaming.core.domain.PlatformId
import com.arvex.gaming.core.domain.StorageReading
import com.arvex.gaming.core.domain.SuggestedGame
import com.arvex.gaming.core.domain.ThermalStatus
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import com.arvex.gaming.feature.game.GameHideDialogTestTag
import com.arvex.gaming.feature.game.GameManageAppInfoTestTag
import com.arvex.gaming.feature.game.GameManageFavoriteTestTag
import com.arvex.gaming.feature.game.GameManageHideTestTag
import com.arvex.gaming.feature.game.GameManageLaunchTestTag
import com.arvex.gaming.feature.game.GameManageUninstallTestTag
import com.arvex.gaming.feature.game.GameManagementSheetTestTag
import com.arvex.gaming.ui.theme.ARVEXTheme
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The real Home: a branded header, the editorial featured banner and four data sections, with honest
 * loading, empty and failure content. Every game tile is artwork-only but fully named for TalkBack,
 * the banner pages only by hand, and the only metrics shown are values Android actually reported.
 */
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val approvedSectionTitles = listOf(
        "Recently Played",
        "Installed Games",
        "Performance Overview",
        "Suggested Games",
    )

    @Test
    fun home_shows_the_approved_sections_in_order_without_discover() {
        render(HomeUiState())

        val headings = composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text
            }

        assertEquals(approvedSectionTitles, headings)
        assertTrue(headings.none { it.equals("Discover", ignoreCase = true) })
        // No valid catalog item means the banner is not drawn at all.
        composeRule.onNodeWithTag(HomeFeaturedTestTag).assertDoesNotExist()
    }

    @Test
    fun home_shows_the_approved_brand_and_no_search_glyph() {
        render(HomeUiState())

        composeRule.onNodeWithContentDescription("ARVEX, Beyond Games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search, not available yet").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Profile and settings, not available yet")
            .assertIsDisplayed()
    }

    @Test
    fun every_section_has_an_explicit_loading_state_and_no_spinner() {
        render(HomeUiState())

        composeRule.onNodeWithText("Reading your game history…").assertExists()
        composeRule.onNodeWithText("Looking for installed games…").assertExists()
        composeRule.onNodeWithText("Reading device status…").assertExists()
        composeRule.onNodeWithText("Checking suggestions against your library…").assertExists()
        composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo),
        ).assertCountEquals(0)
    }

    @Test
    fun empty_recent_and_installed_states_are_compact_and_honest() {
        render(
            HomeUiState(
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.AllInstalled,
            ),
        )

        scrollTo("Games you launch from ARVEX will appear here.").assertIsDisplayed()
        scrollTo("No supported games detected").assertIsDisplayed()
        scrollTo("Device status could not be read").assertIsDisplayed()
        scrollTo("Everything here is installed").assertIsDisplayed()
    }

    @Test
    fun each_failure_reason_is_shown_in_its_own_section() {
        render(
            HomeUiState(
                recent = HomeRecentState.LibraryUnavailable,
                installed = HomeInstalledState.Failed(
                    HomeLibraryFailure.Discovery(GameDiscoveryFailure.SECURITY_RESTRICTED),
                ),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.LibraryUnavailable,
            ),
        )

        scrollTo(
            "Your game library could not be read, so recent launches cannot be shown.",
        ).assertIsDisplayed()
        scrollTo("Installed games could not be shown").assertIsDisplayed()
        scrollTo("Android did not return the installed apps this time.").assertIsDisplayed()
        scrollTo("Device status could not be read").assertIsDisplayed()
        scrollTo("Suggestions stay hidden until installed games can be checked.")
            .assertIsDisplayed()
    }

    @Test
    fun a_history_failure_says_the_installed_games_are_still_available() {
        render(
            HomeUiState(
                recent = HomeRecentState.HistoryUnavailable,
                installed = HomeInstalledState.Content(listOf(amongUs)),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        scrollTo(
            "Launch history could not be read. Your installed games are still shown below.",
        ).assertIsDisplayed()
        composeRule.onNodeWithTag(homeGameTileTestTag(amongUs.packageName)).assertExists()
    }

    @Test
    fun recently_played_is_icon_only_but_fully_named_for_accessibility() {
        render(
            HomeUiState(
                recent = HomeRecentState.Content(listOf(amongUs, minecraftGame)),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        // Neither name is drawn anywhere on Home; both exist only as accessibility descriptions.
        composeRule.onAllNodesWithText(amongUs.displayName).assertCountEquals(0)
        composeRule.onAllNodesWithText(minecraftGame.displayName).assertCountEquals(0)
        composeRule.onNodeWithContentDescription(amongUs.displayName).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(minecraftGame.displayName).assertIsDisplayed()

        // Each tile is a button with the minimum 48 dp target.
        listOf(amongUs, minecraftGame).forEach { game ->
            val bounds = composeRule
                .onNodeWithTag(homeGameTileTestTag(game.packageName))
                .assert(hasClickAction())
                .fetchSemanticsNode()
                .boundsInRoot
            val density = composeRule.density.density
            assertTrue(
                "${game.displayName} must keep a 48 dp target",
                bounds.width / density >= 48f && bounds.height / density >= 48f,
            )
        }
    }

    @Test
    fun a_single_tap_launches_and_long_press_opens_management() {
        var launched: Game? = null
        var managed: Game? = null
        render(
            HomeUiState(
                recent = HomeRecentState.Content(listOf(amongUs)),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            onLaunch = { launched = it },
            onOpenManagement = { managed = it },
        )

        val tile = composeRule.onNodeWithTag(homeGameTileTestTag(amongUs.packageName))
        tile.performClick()
        assertEquals(amongUs, launched)

        tile.performTouchInput { longClick() }
        assertEquals(amongUs, managed)
    }

    @Test
    fun the_game_tile_exposes_named_click_and_long_click_actions() {
        render(
            HomeUiState(
                recent = HomeRecentState.Content(listOf(amongUs)),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        val tile = composeRule.onNodeWithContentDescription(amongUs.displayName)

        tile.assert(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        assertEquals(
            "Game options",
            tile.fetchSemanticsNode().config[SemanticsActions.OnLongClick].label,
        )
    }

    @Test
    fun installed_games_offer_view_all_and_manage_the_same_way() {
        var viewAll = 0
        var launched: Game? = null
        var managed: Game? = null
        render(
            HomeUiState(
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(listOf(amongUs)),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            onViewAllGames = { viewAll++ },
            onLaunch = { launched = it },
            onOpenManagement = { managed = it },
        )

        composeRule.onNodeWithText("View all").performClick()
        assertEquals(1, viewAll)

        composeRule.onNodeWithTag(homeGameTileTestTag(amongUs.packageName)).performClick()
        assertEquals(amongUs, launched)

        composeRule.onNodeWithTag(homeGameTileTestTag(amongUs.packageName))
            .performTouchInput { longClick() }
        assertEquals(amongUs, managed)
    }

    @Test
    fun a_failed_install_scan_offers_a_retry() {
        var refreshes = 0
        render(
            HomeUiState(
                installed = HomeInstalledState.Failed(HomeLibraryFailure.Overrides),
                recent = HomeRecentState.LibraryUnavailable,
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.LibraryUnavailable,
            ),
            onRefresh = { refreshes++ },
        )

        composeRule.onNodeWithText("Saved games could not be read, so the library cannot be shown accurately.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performScrollTo().performClick()

        assertEquals(1, refreshes)
    }

    @Test
    fun performance_overview_shows_only_real_values_without_visible_provenance() {
        render(
            HomeUiState(
                performance = HomePerformanceState.Content(performanceSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        listOf("Memory", "Battery", "CPU usage", "Thermal status").forEach { label ->
            composeRule.onNodeWithText(label, useUnmergedTree = true).assertExists()
        }
        // 75% memory, 80% battery, 45% system CPU. Storage stays out of Home.
        composeRule.onNodeWithText("75% used", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("45% used", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("80%", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("System-wide", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Slightly warm", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("6.0 GB used of 8.0 GB", useUnmergedTree = true).assertExists()
        listOf("Storage", "Processor", "arm64-v8a", "logical processors", "GB available")
            .forEach { gone ->
                composeRule.onAllNodesWithText(gone, substring = true, useUnmergedTree = true)
                    .assertCountEquals(0)
            }
        composeRule.onNodeWithText("not charging", substring = true, useUnmergedTree = true)
            .assertExists()
        // Battery temperature is a separate card with its own unit and label.
        composeRule.onNodeWithText("Battery temperature", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("30.0 °C", useUnmergedTree = true).assertExists()

        // Technical API source names and sample times stay in the model, not on Home cards.
        listOf("ActivityManager", "StatFs", "PowerManager", "battery broadcast", "Sampled")
            .forEach { forbidden ->
                composeRule.onAllNodesWithText(forbidden, substring = true, useUnmergedTree = true)
                    .assertCountEquals(0)
            }

        // No fabricated CPU clock, CPU temperature or FPS anywhere.
        listOf("GHz", "CPU temperature", "FPS").forEach { forbidden ->
            composeRule.onAllNodesWithText(forbidden, substring = true, useUnmergedTree = true)
                .assertCountEquals(0)
        }
    }

    @Test
    fun an_unsupported_cpu_counter_is_explained_once_without_an_empty_card() {
        render(
            HomeUiState(
                performance = HomePerformanceState.Content(cpuUnavailableSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        // The CPU card is not drawn; one compact line carries the state.
        composeRule.onAllNodesWithText("CPU usage", useUnmergedTree = true).assertCountEquals(1)
        composeRule.onAllNodesWithText("Unavailable", useUnmergedTree = true).assertCountEquals(1)
        composeRule.onNodeWithTag(HomeCpuUnavailableTestTag).performScrollTo().assertExists()
        composeRule.onNodeWithText("CPU usage").assertExists()
        // The long explanation lives in the details dialog.
        composeRule.onNodeWithText("Details").performScrollTo().performClick()
        composeRule.onNodeWithText(
            "CPU usage is not available on this device. Android does not expose system-wide CPU use to apps.",
        ).assertExists()
        // Memory and battery still render their real values.
        composeRule.onNodeWithText("75% used", useUnmergedTree = true).assertExists()
    }

    @Test
    fun unavailable_metrics_explain_the_limitation_instead_of_showing_a_number() {
        render(
            HomeUiState(
                performance = HomePerformanceState.Content(unavailableSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        // Four unavailable cards (memory, battery, battery temperature, thermal) plus the CPU
        // line, which also reads "Unavailable".
        composeRule.onAllNodesWithText("Unavailable", useUnmergedTree = true).assertCountEquals(5)
        composeRule.onAllNodesWithText(
            "Not supported by this Android version or device.",
            useUnmergedTree = true,
        ).assertCountEquals(4)
        composeRule.onNodeWithTag(HomeCpuUnavailableTestTag).assertExists()
        composeRule.onAllNodesWithText("% used", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("logical processors", substring = true).assertCountEquals(0)
    }

    @Test
    fun performance_details_dialog_explains_the_readings_and_closes() {
        render(
            HomeUiState(
                performance = HomePerformanceState.Content(cpuUnavailableSnapshot()),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        composeRule.onNodeWithText("Details").performScrollTo().performClick()

        composeRule.onNodeWithTag(HomePerformanceDetailsTestTag).assertExists()
        composeRule.onNodeWithText("About these readings").assertExists()
        composeRule.onNodeWithText(
            "Home reads these values from Android while the screen is visible, and refreshes " +
                "them about every 15 seconds.",
        ).assertExists()
        composeRule.onNodeWithText("Close").performClick()

        composeRule.onNodeWithTag(HomePerformanceDetailsTestTag).assertDoesNotExist()
    }

    @Test
    fun large_font_keeps_the_banner_copy_and_the_metric_labels() {
        render(
            HomeUiState(
                featured = featuredItems,
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Content(cpuUnavailableSnapshot()),
                suggested = HomeSuggestedState.Content(listOf(minecraftSuggestion)),
            ),
            fontScale = 2f,
        )

        composeRule.onNodeWithText("Welcome to ARVEX").assertExists()
        composeRule.onNodeWithText("Open Game Space").assertExists()
        composeRule.onNodeWithText("Battery temperature").performScrollTo().assertExists()
        composeRule.onNodeWithText("Details").performScrollTo().assertExists()
    }

    @Test
    fun the_performance_center_entry_is_compact_and_not_clickable() {
        render(HomeUiState(performance = HomePerformanceState.Failed))

        composeRule.onNodeWithTag(HomePerformanceCenterTestTag).assertExists()
        scrollTo("Performance Center").assertIsDisplayed()
        composeRule.onNodeWithText("Coming soon").assertExists()
        composeRule.onNodeWithTag(HomePerformanceCenterTestTag).assert(!hasClickAction())
    }

    @Test
    fun suggested_games_show_editorial_content_and_open_their_official_site() {
        var opened: SuggestedGame? = null
        render(
            HomeUiState(
                suggested = HomeSuggestedState.Content(listOf(minecraftSuggestion)),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
            ),
            onSuggestionClick = { opened = it },
        )

        composeRule.onNodeWithText("Suggested Games").performScrollTo().assertIsDisplayed()
        // The subtitle is gone: title, genre and platform already say what the card is.
        composeRule.onNodeWithText("Curated locally. Opens each game’s official site.")
            .assertDoesNotExist()
        composeRule.onNodeWithTag(homeSuggestionTestTag(minecraftSuggestion.id))
            .performScrollTo()
            .performClick()

        assertEquals(minecraftSuggestion, opened)
        composeRule.onNodeWithText("Minecraft").assertExists()
        composeRule.onNodeWithText("Sandbox · Android").assertExists()
        composeRule.onNodeWithContentDescription("Official site").assertExists()
        // A suggestion is not a store offer: no price, discount or sponsored label.
        composeRule.onAllNodesWithText("\$", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Sponsored", substring = true).assertCountEquals(0)
    }

    @Test
    fun an_empty_suggestion_catalog_is_reported_as_missing_content() {
        render(
            HomeUiState(
                suggested = HomeSuggestedState.EmptyCatalog,
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
            ),
        )
        scrollTo("No suggestions are bundled in this build.").assertIsDisplayed()
    }

    @Test
    fun an_all_installed_catalog_is_not_reported_as_an_empty_catalog() {
        render(
            HomeUiState(
                suggested = HomeSuggestedState.AllInstalled,
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
            ),
        )
        scrollTo("Everything here is installed").assertIsDisplayed()
        composeRule.onNodeWithText(
            "You already have every suggested game in your library.",
        ).assertIsDisplayed()
        composeRule.onAllNodesWithText("No suggestions are bundled in this build.")
            .assertCountEquals(0)
    }

    @Test
    fun the_management_sheet_on_home_manages_without_launching_or_favoriting() {
        var appInfo = 0
        var uninstalled = 0
        var hidden: Game? = null
        render(
            HomeUiState(
                managementGame = amongUs,
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            onRequestAppInfo = { appInfo++ },
            onRequestUninstall = { uninstalled++ },
            onHide = { hidden = it },
        )

        composeRule.onNodeWithTag(GameManagementSheetTestTag).assertExists()
        composeRule.onNodeWithTag(GameManageLaunchTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(GameManageFavoriteTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(GameManageAppInfoTestTag).assertExists()
        composeRule.onNodeWithTag(GameManageHideTestTag).assertExists()
        composeRule.onNodeWithTag(GameManageUninstallTestTag).assertExists()

        composeRule.onNodeWithTag(GameManageAppInfoTestTag).performClick()
        composeRule.onNodeWithTag(GameManageUninstallTestTag).performClick()
        composeRule.onNodeWithTag(GameManageHideTestTag).performClick()
        composeRule.onNodeWithTag(GameHideDialogTestTag).assertExists()
        composeRule.onNodeWithText("Hide").performClick()

        assertEquals(1, appInfo)
        assertEquals(1, uninstalled)
        assertEquals(amongUs, hidden)
    }

    @Test
    fun the_action_message_can_be_dismissed() {
        var dismissed = 0
        render(
            HomeUiState(message = HomeMessage(HomeMessageKind.GameHidden, "Among Us")),
            onDismissMessage = { dismissed++ },
        )

        composeRule.onNodeWithTag(HomeMessageTestTag).assertExists()
        composeRule.onNodeWithText("Among Us was hidden. Add it back later from Game Space.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Dismiss").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun home_stays_complete_at_200_percent_font_scale() {
        render(
            HomeUiState(
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.AllInstalled,
            ),
            fontScale = 2f,
        )

        approvedSectionTitles.forEach { title ->
            composeRule.onNodeWithText(title).assertExists()
        }
        scrollTo("Games you launch from ARVEX will appear here.").assertIsDisplayed()
        scrollTo("Everything here is installed").assertIsDisplayed()
    }

    @Test
    fun home_works_in_a_compact_landscape_window() {
        render(
            HomeUiState(
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            widthDp = 640,
            heightDp = 360,
        )

        composeRule.onNodeWithContentDescription("ARVEX, Beyond Games").assertIsDisplayed()
        composeRule.onNodeWithText("Suggested Games").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun the_featured_banner_pages_by_hand_and_only_its_action_is_clickable() {
        var opened: FeaturedItem? = null
        render(
            HomeUiState(
                featured = featuredItems,
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
            onFeaturedAction = { opened = it },
        )

        composeRule.onNodeWithTag(HomeFeaturedTestTag).assertIsDisplayed()
        composeRule.onNodeWithText("Welcome to ARVEX").assertIsDisplayed()
        composeRule.onNodeWithText("Open Game Space").assertIsDisplayed()
        composeRule.onNodeWithTag(HomeFeaturedDotsTestTag).assertExists()

        composeRule.onNodeWithTag(homeFeaturedPageTestTag("welcome")).performClick()
        assertEquals("welcome", opened?.id)

        // Paging is manual only: the test has to swipe to reach the second page.
        composeRule.onNodeWithTag(HomeFeaturedTestTag).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Page 2 of 2").assertExists()
        composeRule.onNodeWithTag(homeFeaturedPageTestTag("performance-preview"))
            .assert(!hasClickAction())
    }

    @Test
    fun an_empty_featured_catalog_hides_the_banner_section() {
        render(
            HomeUiState(
                featured = emptyList(),
                recent = HomeRecentState.Content(emptyList()),
                installed = HomeInstalledState.Content(emptyList()),
                performance = HomePerformanceState.Failed,
                suggested = HomeSuggestedState.EmptyCatalog,
            ),
        )

        composeRule.onNodeWithTag(HomeFeaturedTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(HomeFeaturedDotsTestTag).assertDoesNotExist()
        composeRule.onNodeWithText("Welcome to ARVEX").assertDoesNotExist()
    }

    private fun scrollTo(text: String) =
        composeRule.onNodeWithText(text).performScrollTo()

    private fun render(
        state: HomeUiState,
        widthDp: Int = 360,
        heightDp: Int = 900,
        fontScale: Float = 1f,
        onLaunch: (Game) -> Unit = {},
        onOpenManagement: (Game) -> Unit = {},
        onDismissManagement: () -> Unit = {},
        onViewAllGames: () -> Unit = {},
        onFeaturedAction: (FeaturedItem) -> Unit = {},
        onSuggestionClick: (SuggestedGame) -> Unit = {},
        onDismissMessage: () -> Unit = {},
        onRequestAppInfo: (Game) -> Unit = {},
        onRequestUninstall: (Game) -> Unit = {},
        onHide: (Game) -> Unit = {},
        onRefresh: () -> Unit = {},
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ARVEXTheme {
                    Box(modifier = Modifier.width(widthDp.dp).height(heightDp.dp)) {
                        HomeScreen(
                            state = state,
                            onLaunch = onLaunch,
                            onOpenManagement = onOpenManagement,
                            onDismissManagement = onDismissManagement,
                            onViewAllGames = onViewAllGames,
                            onFeaturedAction = onFeaturedAction,
                            onSuggestionClick = onSuggestionClick,
                            onDismissMessage = onDismissMessage,
                            onRequestAppInfo = onRequestAppInfo,
                            onRequestUninstall = onRequestUninstall,
                            onHide = onHide,
                            onRefresh = onRefresh,
                        )
                    }
                }
            }
        }
    }

    private companion object {
        val featuredItems = listOf(
            FeaturedItem(
                id = "welcome",
                kind = FeaturedKind.Announcement,
                title = "Welcome to ARVEX",
                subtitle = "Your games, launch history and library in one place.",
                artworkKey = "featured_welcome",
                action = FeaturedAction.OpenGameSpace,
            ),
            FeaturedItem(
                id = "performance-preview",
                kind = FeaturedKind.Module,
                title = "Performance Center",
                subtitle = "Detailed monitoring is not available yet.",
                artworkKey = "featured_performance_center",
                action = FeaturedAction.None,
            ),
        )

        val amongUs = game("Among Us", "com.innersloth.spacemafia")
        val minecraftGame = game("Minecraft", "com.mojang.minecraftpe")

        val minecraftSuggestion = SuggestedGame(
            id = "minecraft",
            title = "Minecraft",
            platformId = PlatformId.Android,
            genre = "Sandbox",
            packageName = PackageName("com.mojang.minecraftpe"),
            officialUrl = "https://www.minecraft.net/en-us",
        )

        fun game(name: String, packageName: String) = Game(
            packageName = PackageName(packageName),
            displayName = name,
            launchComponent = null,
            category = GameCategory.GAME,
            classificationSource = GameClassificationSource.ANDROID_CATEGORY,
            userOverride = UserOverrideState.NONE,
            availability = GameAvailability.AVAILABLE,
        )

        fun performanceSnapshot() = PerformanceSnapshot(
            memory = MetricReading.Available(
                MemoryReading(
                    totalBytes = 8L * 1024 * 1024 * 1024,
                    availableBytes = 2L * 1024 * 1024 * 1024,
                ),
            ),
            battery = MetricReading.Available(
                BatteryReading(percent = 80, isCharging = false, temperatureCelsius = 30f),
            ),
            storage = MetricReading.Available(
                StorageReading(
                    totalBytes = 128L * 1024 * 1024 * 1024,
                    availableBytes = 32L * 1024 * 1024 * 1024,
                ),
            ),
            cpu = MetricReading.Available(
                CpuReading(logicalProcessors = 8, supportedAbis = listOf("arm64-v8a")),
            ),
            cpuUtilization = MetricReading.Available(CpuUtilizationReading(percent = 45)),
            thermal = MetricReading.Available(ThermalStatus.LIGHT),
            sampledAt = Instant.parse("2026-12-14T10:00:00Z"),
        )

        fun unavailableSnapshot() = PerformanceSnapshot(
            memory = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            battery = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            storage = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            cpu = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            cpuUtilization = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            thermal = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
            sampledAt = Instant.parse("2026-12-14T10:00:00Z"),
        )

        /** Real values plus an unsupported CPU counter: the normal case on the verified device. */
        fun cpuUnavailableSnapshot() = performanceSnapshot().copy(
            cpuUtilization = MetricReading.Unavailable(MetricUnavailability.NOT_SUPPORTED),
        )
    }
}
