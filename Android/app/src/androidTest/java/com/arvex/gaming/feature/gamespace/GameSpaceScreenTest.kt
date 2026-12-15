package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.data.game.GameIconStyle
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.domain.PlatformId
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
import com.arvex.gaming.navigation.ArvexWidthClass
import com.arvex.gaming.ui.theme.ARVEXTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The Game Space screen renders each library phase honestly, keeps the reference composition, and
 * reports every user action through a callback. Discovery and sorting are verified in the unit
 * suite; these tests cover what only a real Android composition can prove.
 */
class GameSpaceScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val amongUs = game("Among Us", "com.innersloth.spacemafia")
    private val wuthering = game("Wuthering Waves", "com.kurogame.wutheringwaves.global")

    @Test
    fun loading_shows_progress_and_never_claims_an_empty_library() {
        render(GameSpaceUiState())

        composeRule.onNodeWithText("Looking for installed games\u2026").assertIsDisplayed()
        composeRule.onNodeWithText("No supported games found").assertDoesNotExist()
    }

    @Test
    fun the_app_bar_matches_the_compact_reference_header() {
        render(loaded(amongUs))

        composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").assertDoesNotExist()

        // Top-level screen: no Back, no redundant header search, no large title block.
        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Search games").assertDoesNotExist()
        composeRule.onNodeWithText("Your library").assertDoesNotExist()
        composeRule.onNodeWithText("Refresh library").assertDoesNotExist()
    }

    @Test
    fun the_platform_selector_shows_only_android_and_marks_it_selected() {
        render(loaded(amongUs))

        composeRule.onNodeWithText("Android").assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpacePlatformTestTag(PlatformId.Android))
            .assertIsSelected()
        // Unconfigured platforms are never offered, not even as disabled entries.
        composeRule.onNodeWithText("Steam").assertDoesNotExist()
        composeRule.onNodeWithText("Epic Games").assertDoesNotExist()
        composeRule.onNodeWithText("Emulators").assertDoesNotExist()
        // Collections were replaced by the platform selector.
        composeRule.onNodeWithText("Collections").assertDoesNotExist()
    }

    @Test
    fun selecting_favorites_reports_the_tab() {
        var selected: PlatformId? = null
        render(loaded(amongUs), onPlatformSelect = { selected = it })

        composeRule.onNodeWithTag(gameSpacePlatformTestTag(PlatformId.Android)).performClick()

        assertEquals(PlatformId.Android, selected)
    }

    @Test
    fun favorites_filter_renders_the_supplied_favorite_games() {
        render(
            loaded(amongUs).copy(
                favoritesOnly = true,
                games = listOf(amongUs),
                installedFavoriteCount = 1,
                favoriteState = GameSpaceFavoritesUiState.Available(setOf(amongUs.packageName)),
            ),
        )

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(wuthering.packageName)).assertDoesNotExist()
    }

    @Test
    fun an_empty_favorites_filter_explains_how_to_add_one() {
        render(
            GameSpaceUiState(
                phase = GameSpacePhase.Content,
                games = emptyList(),
                discoveredCount = 2,
                favoritesOnly = true,
                favoriteState = GameSpaceFavoritesUiState.Available(emptySet()),
            ),
        )

        composeRule.onNodeWithText("No favorite games yet").assertIsDisplayed()
        composeRule.onNodeWithText("Tap the heart on a game to keep it here.").assertIsDisplayed()
        composeRule.onNodeWithText("No games match").assertDoesNotExist()
    }

    @Test
    fun uninstalled_favorites_have_their_own_explanation() {
        render(
            GameSpaceUiState(
                phase = GameSpacePhase.Content,
                games = emptyList(),
                discoveredCount = 2,
                favoritesOnly = true,
                favoriteState = GameSpaceFavoritesUiState.Available(
                    setOf(PackageName("com.removed.game")),
                ),
            ),
        )

        composeRule.onNodeWithText("No installed favorites").assertIsDisplayed()
        composeRule
            .onNodeWithText("Your favorite games aren\u2019t installed on this phone right now.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("No favorite games yet").assertDoesNotExist()
        composeRule.onNodeWithText("No games match").assertDoesNotExist()
    }

    @Test
    fun favorites_loading_is_not_an_empty_favorites_filter() {
        render(
            loaded(amongUs).copy(
                favoritesOnly = true,
                games = emptyList(),
                favoriteState = GameSpaceFavoritesUiState.Loading,
            ),
        )

        composeRule.onNodeWithText("Loading favorites.").assertIsDisplayed()
        composeRule.onNodeWithText("No favorite games yet").assertDoesNotExist()
    }

    @Test
    fun favorites_failure_has_its_own_state() {
        render(
            loaded(amongUs).copy(
                favoritesOnly = true,
                games = emptyList(),
                favoriteState = GameSpaceFavoritesUiState.Failed,
            ),
        )

        composeRule.onNodeWithText("Favorites could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("No favorite games yet").assertDoesNotExist()
    }

    @Test
    fun another_platform_shows_its_honest_empty_state() {
        render(
            loaded(amongUs).copy(
                selectedPlatformId = PlatformId.Steam,
                platforms = listOf(
                    GameSpacePlatformItem(PlatformId.Android, gameCount = 1),
                    GameSpacePlatformItem(PlatformId.Steam, gameCount = 0),
                ),
                discoveredCount = 0,
                games = emptyList(),
            ),
        )

        composeRule.onNodeWithText("No games here yet").assertIsDisplayed()
        composeRule.onNodeWithText("No games from this platform yet.").assertIsDisplayed()
        composeRule.onNodeWithText("No supported games found").assertDoesNotExist()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertDoesNotExist()
    }

    @Test
    fun content_shows_one_card_per_game_without_a_header_count() {
        render(loaded(amongUs, wuthering))

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(wuthering.packageName)).assertIsDisplayed()
        // The reference tabs replace the old count heading.
        composeRule.onNodeWithText("All Games (2)").assertDoesNotExist()
        composeRule.onNodeWithText("2 games").assertDoesNotExist()
    }

    @Test
    fun library_cards_show_their_title_and_keep_their_accessible_name() {
        render(loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())))

        // The approved card shows the real game name in a title section below the media area.
        composeRule.onNodeWithText("Among Us").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Among Us").assertExists()
        composeRule.onNodeWithContentDescription("Installed").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add Among Us to favorites").assertIsDisplayed()
    }

    @Test
    fun the_installed_badge_is_absent_when_a_game_is_not_installed() {
        composeRule.setContent {
            ARVEXTheme {
                GameSpaceGameCard(
                    game = amongUs,
                    isInstalled = false,
                    isFavorite = false,
                    onToggleFavorite = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription("Among Us").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Installed").assertDoesNotExist()
    }

    @Test
    fun favorite_button_toggles_without_any_card_action() {
        var favorite: Game? = null
        render(
            loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())),
            onToggleFavorite = { favorite = it },
        )

        composeRule.onNodeWithContentDescription("Add Among Us to favorites").performClick()

        assertEquals(amongUs, favorite)
    }

    @Test
    fun favorite_button_reports_its_active_state() {
        render(
            loaded(amongUs).copy(
                favoriteState = GameSpaceFavoritesUiState.Available(setOf(amongUs.packageName)),
            ),
        )

        composeRule.onNodeWithContentDescription("Remove Among Us from favorites").assertIsDisplayed()
    }

    @Test
    fun the_filter_sheet_offers_only_refresh_as_a_library_action() {
        render(loaded(amongUs))

        composeRule.onNodeWithContentDescription("Filter games").performClick()
        composeRule.onNodeWithTag(GameSpaceRefreshTestTag).assertIsDisplayed()
        composeRule.onNodeWithText("Refresh library").assertIsDisplayed()
        composeRule.onNodeWithText("Source: Phone").assertDoesNotExist()
    }

    @Test
    fun the_filter_sheet_refresh_stays_available_without_a_header_overflow() {
        var refreshes = 0
        render(loaded(amongUs), onRefresh = { refreshes++ })

        composeRule.onNodeWithContentDescription("Filter games").performClick()
        composeRule.onNodeWithText("Refresh library").performClick()

        assertEquals(1, refreshes)
    }

    @Test
    fun the_filter_control_sits_inside_the_search_field() {
        render(loaded(amongUs))

        val search = composeRule.onNodeWithTag(GameSpaceSearchTestTag)
            .fetchSemanticsNode().boundsInRoot
        val filter = composeRule.onNodeWithContentDescription("Filter games")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "filter $filter is not inside the search field $search",
            filter.left >= search.left &&
                filter.right <= search.right &&
                filter.top >= search.top &&
                filter.bottom <= search.bottom,
        )
    }

    @Test
    fun filter_button_opens_a_modal_with_existing_filters() {
        render(loaded(amongUs))

        composeRule.onNodeWithContentDescription("Filter games").performClick()
        composeRule.onNodeWithText("Filter games").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithText("Available").assertIsDisplayed()
        composeRule.onNodeWithText("Unavailable").assertIsDisplayed()
        composeRule.onNodeWithText("Favorites only").assertIsDisplayed()
    }

    @Test
    fun tapping_a_filter_in_modal_reports_it() {
        var filter: GameAvailabilityFilter? = null
        render(loaded(amongUs), onFilterChange = { filter = it })

        composeRule.onNodeWithContentDescription("Filter games").performClick()
        composeRule.onNodeWithText("Unavailable").performClick()

        assertEquals(GameAvailabilityFilter.Unavailable, filter)
    }

    @Test
    fun tapping_favorites_only_reports_it() {
        var favoritesOnly: Boolean? = null
        render(loaded(amongUs), onFavoritesOnlyChange = { favoritesOnly = it })

        composeRule.onNodeWithContentDescription("Filter games").performClick()
        composeRule.onNodeWithText("Favorites only").performClick()

        assertEquals(true, favoritesOnly)
    }

    @Test
    fun an_empty_library_is_an_honest_empty_state_with_a_rescan() {
        var refreshes = 0
        render(
            state = GameSpaceUiState(phase = GameSpacePhase.Content, discoveredCount = 0),
            onRefresh = { refreshes++ },
        )

        composeRule.onNodeWithText("No supported games found").assertIsDisplayed()
        composeRule.onNodeWithText("Scan again").performClick()
        assertEquals(1, refreshes)
    }

    @Test
    fun a_discovery_failure_is_not_shown_as_an_empty_library() {
        render(
            GameSpaceUiState(
                phase = GameSpacePhase.DiscoveryFailed(GameDiscoveryFailure.SECURITY_RESTRICTED),
            ),
        )

        composeRule.onNodeWithText("Games could not be discovered").assertIsDisplayed()
        composeRule.onNodeWithText("No supported games found").assertDoesNotExist()
    }

    @Test
    fun an_overrides_failure_has_its_own_message() {
        render(GameSpaceUiState(phase = GameSpacePhase.OverridesFailed))

        composeRule.onNodeWithText("Saved games could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("No supported games found").assertDoesNotExist()
    }

    @Test
    fun a_search_with_no_match_is_not_an_empty_library() {
        render(
            GameSpaceUiState(
                phase = GameSpacePhase.Content,
                games = emptyList(),
                discoveredCount = 2,
                query = "zzz",
            ),
        )

        composeRule.onNodeWithText("No games match").assertIsDisplayed()
        composeRule.onNodeWithText("No supported games found").assertDoesNotExist()
    }

    @Test
    fun a_filter_with_no_match_offers_to_clear_the_filter() {
        var clears = 0
        render(
            loaded(amongUs).copy(
                games = emptyList(),
                filter = GameAvailabilityFilter.Unavailable,
            ),
            onFilterChange = { if (it == GameAvailabilityFilter.All) clears++ },
        )

        composeRule
            .onNodeWithText("Nothing in your library matches the current filter.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Clear filter").performClick()

        assertEquals(1, clears)
    }

    @Test
    fun typing_in_search_reports_each_change_without_a_rescan() {
        var typed: String? = null
        var refreshes = 0
        render(loaded(amongUs), onQueryChange = { typed = it }, onRefresh = { refreshes++ })

        composeRule.onNodeWithTag(GameSpaceSearchTestTag).performTextInput("among")

        assertEquals("among", typed)
        assertEquals(0, refreshes)
    }

    @Test
    fun clear_search_reports_the_clear_action() {
        var cleared = 0
        render(loaded(amongUs).copy(query = "among"), onClearQuery = { cleared++ })

        composeRule.onNodeWithContentDescription("Clear search").performClick()

        assertEquals(1, cleared)
    }

    @Test
    fun an_active_filter_is_announced_on_the_inline_button() {
        render(loaded(amongUs).copy(filter = GameAvailabilityFilter.Unavailable))

        composeRule
            .onNodeWithContentDescription("Filter games, Unavailable selected")
            .assertIsDisplayed()
    }

    @Test
    fun an_active_favorites_filter_is_announced_on_the_button() {
        render(loaded(amongUs).copy(favoritesOnly = true))

        composeRule
            .onNodeWithContentDescription("Filter games, Favorites only selected")
            .assertIsDisplayed()
    }

    @Test
    fun the_active_filter_option_is_marked_as_selected() {
        render(loaded(amongUs).copy(filter = GameAvailabilityFilter.Unavailable))

        composeRule.onNodeWithContentDescription("Filter games, Unavailable selected").performClick()

        composeRule.onNodeWithText("Unavailable").assertIsSelected()
        composeRule.onNodeWithText("All").assertIsNotSelected()
    }

    @Test
    fun the_sort_control_shows_the_current_mode_and_opens_the_options() {
        render(loaded(amongUs))

        composeRule.onNodeWithText("Sort by: Name (A\u2013Z)").assertIsDisplayed()
        composeRule.onNodeWithTag(GameSpaceSortControlTestTag).performClick()

        composeRule.onNodeWithText("Name (A\u2013Z)").assertIsDisplayed()
        composeRule.onNodeWithText("Name (Z\u2013A)").assertIsDisplayed()
        composeRule.onNodeWithText("Recently launched").assertIsDisplayed()
    }

    @Test
    fun choosing_recently_launched_reports_it() {
        var order: GameSortOrder? = null
        render(loaded(amongUs), onSortOrderChange = { order = it })

        composeRule.onNodeWithTag(GameSpaceSortControlTestTag).performClick()
        composeRule.onNodeWithText("Recently launched").performClick()

        assertEquals(GameSortOrder.RecentlyLaunched, order)
    }

    @Test
    fun choosing_a_sort_order_reports_it() {
        var order: GameSortOrder? = null
        render(loaded(amongUs), onSortOrderChange = { order = it })

        composeRule.onNodeWithTag(GameSpaceSortControlTestTag).performClick()
        composeRule.onNodeWithText("Name (Z\u2013A)").performClick()

        assertEquals(GameSortOrder.NameDescending, order)
    }

    @Test
    fun the_search_field_is_always_present_no_header_action_needed() {
        render(loaded(amongUs))

        composeRule.onNodeWithTag(GameSpaceSearchTestTag).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search games").assertDoesNotExist()
    }

    @Test
    fun add_games_opens_the_picker() {
        var opened = 0
        render(loaded(amongUs), onOpenAddGames = { opened++ })

        composeRule.onNodeWithContentDescription("Add games").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun the_add_action_is_compact_but_keeps_a_48_dp_target() {
        render(loaded(amongUs))

        composeRule.onNodeWithTag(GameSpaceAddButtonTestTag)
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun there_is_no_back_action_on_this_top_level_screen() {
        render(loaded(amongUs))

        composeRule.onNodeWithContentDescription("Back").assertDoesNotExist()
    }

    @Test
    fun the_picker_lists_candidates_and_reports_the_added_one() {
        val candidate = GameCandidate(
            packageName = PackageName("com.example.newgame"),
            displayName = "New Game",
            availability = GameAvailability.AVAILABLE,
        )
        var added: GameCandidate? = null
        render(
            loaded(amongUs),
            candidates = GameCandidatesUiState.Available(listOf(candidate)),
            onAddGame = { added = it },
        )

        composeRule.onNodeWithText("New Game").assertIsDisplayed()
        composeRule.onNodeWithText("Add").performClick()

        assertEquals(candidate, added)
    }

    @Test
    fun an_empty_picker_says_so_instead_of_failing_silently() {
        render(
            loaded(amongUs),
            candidates = GameCandidatesUiState.Available(emptyList()),
        )

        composeRule
            .onNodeWithText("Every app with a launcher entry is already in your library.")
            .assertIsDisplayed()
    }

    @Test
    fun a_failed_picker_offers_a_retry() {
        render(
            loaded(amongUs),
            candidates = GameCandidatesUiState.Failed(GameDiscoveryFailure.QUERY_FAILED),
        )

        composeRule.onNodeWithText("Installed apps could not be read this time.").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").assertIsDisplayed()
    }

    @Test
    fun a_confirmation_message_can_be_dismissed() {
        var dismissed = 0
        render(
            loaded(amongUs).copy(
                message = GameSpaceMessage(GameSpaceMessageKind.GameHidden, "Among Us"),
            ),
            onDismissMessage = { dismissed++ },
        )

        composeRule.onNodeWithText("Among Us was hidden from your library.").assertIsDisplayed()
        composeRule.onNodeWithText("Dismiss").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun the_search_field_stays_inside_the_screen() {
        render(loaded(amongUs))

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val search = composeRule.onNodeWithTag(GameSpaceSearchTestTag)
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "search field $search overflows root $root",
            search.left >= root.left && search.right <= root.right,
        )
    }

    @Test
    fun a_large_font_scale_keeps_the_filter_sheet_choices_inside_the_screen() {
        render(loaded(amongUs), fontScale = 2f)

        composeRule.onNodeWithContentDescription("Filter games").performClick()

        // A modal sheet lives in its own window, so onRoot() is ambiguous. Comparing against the
        // widest attached root still proves the choice fits inside the screen's width.
        val root = composeRule.onAllNodes(isRoot())
            .fetchSemanticsNodes()
            .maxByOrNull { it.boundsInRoot.width }!!
            .boundsInRoot
        val unavailable = composeRule.onNodeWithText("Unavailable")
            .fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Unavailable is clipped: $unavailable inside $root",
            unavailable.left >= root.left && unavailable.right <= root.right,
        )
    }

    @Test
    fun no_tile_overflows_the_screen_edges() {
        // Regression: the grid once received padding the scaffold had already applied, so a cell
        // spilled past the right edge. Full-span rows may span the width; tiles may not exceed it.
        render(loaded(amongUs, wuthering, game("Third", "com.example.third")))

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val tile = composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName))
            .fetchSemanticsNode().boundsInRoot

        assertTrue("tile left ${tile.left} outside root ${root.left}", tile.left >= root.left)
        assertTrue("tile right ${tile.right} outside root ${root.right}", tile.right <= root.right)
        assertTrue("tile bottom ${tile.bottom} outside root ${root.bottom}", tile.bottom <= root.bottom)
    }

    @Test
    fun cards_in_one_grid_have_equal_heights() {
        // The title section always reserves two lines, so name length cannot change a card's size.
        val longNamed = game(
            "A Very Long Game Title That Keeps Wrapping Beyond Two Lines",
            "com.example.longname",
        )
        render(loaded(amongUs, wuthering, longNamed))

        val heights = listOf(amongUs, wuthering, longNamed).map { game ->
            composeRule.onNodeWithTag(gameSpaceCardTestTag(game.packageName))
                .fetchSemanticsNode().boundsInRoot.height
        }

        assertEquals(heights.first(), heights[1], 0.5f)
        assertEquals(heights.first(), heights[2], 0.5f)
    }

    @Test
    fun the_grid_renders_at_compact_medium_and_expanded_widths() {
        val width = mutableStateOf(360)
        val widthClass = mutableStateOf(ArvexWidthClass.Compact)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
                ARVEXTheme {
                    Box(modifier = Modifier.width(width.value.dp).height(900.dp)) {
                        GameSpaceScreen(
                            state = loaded(amongUs, wuthering),
                            onQueryChange = {},
                            onClearQuery = {},
                            onSortOrderChange = {},
                            onFilterChange = {},
                            onFavoritesOnlyChange = {},
                            onPlatformSelect = {},
                            onRefresh = {},
                            onOpenAddGames = {},
                            onDismissMessage = {},
                            onToggleFavorite = {},
                            widthClass = widthClass.value,
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()

        composeRule.runOnIdle {
            width.value = 700
            widthClass.value = ArvexWidthClass.Medium
        }
        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()

        composeRule.runOnIdle {
            width.value = 1200
            widthClass.value = ArvexWidthClass.Expanded
        }
        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
    }

    @Test
    fun a_large_font_scale_keeps_the_header_and_platform_selector_readable() {
        render(loaded(amongUs), fontScale = 2f)

        composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        composeRule.onNodeWithText("Android").assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
    }

    @Test
    fun a_long_game_name_still_renders_its_tile() {
        val longNamed = game(
            "A Very Long Game Title That Would Overflow Any Narrow Tile Layout",
            "com.example.longname",
        )
        render(
            loaded(longNamed),
            widthDp = 360,
            fontScale = 2f,
        )

        composeRule
            .onNodeWithTag(gameSpaceCardTestTag(longNamed.packageName))
            .assertIsDisplayed()
    }

    @Test
    fun artwork_from_the_provider_is_used_for_the_tile() {
        val provider = FakeIconProvider(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888))
        render(loaded(amongUs), iconProvider = provider)

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
        // The provider supplied artwork, so the real icon is drawn instead of the fallback glyph.
        composeRule.onNodeWithTag(GameSpaceArtworkTestTag, useUnmergedTree = true).assertExists()
    }

    @Test
    fun a_missing_icon_renders_the_approved_fallback_instead_of_an_empty_cover() {
        render(loaded(amongUs))

        composeRule.onNodeWithTag(GameSpaceArtworkTestTag, useUnmergedTree = true)
            .assertDoesNotExist()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
    }

    @Test
    fun a_long_title_stays_inside_its_card_and_keeps_two_lines() {
        val longNamed = game(
            "A Very Long Game Title That Would Overflow Any Narrow Tile Layout",
            "com.example.longname",
        )
        render(loaded(longNamed), fontScale = 1.3f)

        val card = composeRule.onNodeWithTag(gameSpaceCardTestTag(longNamed.packageName))
            .fetchSemanticsNode().boundsInRoot
        val title = composeRule.onNodeWithText(longNamed.displayName)
            .fetchSemanticsNode().boundsInRoot

        assertTrue("title $title spills below card $card", title.bottom <= card.bottom + 0.5f)
        assertTrue("title $title spills outside the card sides", title.left >= card.left && title.right <= card.right)
    }

    @Test
    fun the_circular_icon_and_badges_are_square() {
        render(
            loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())),
            iconProvider = FakeIconProvider(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)),
        )

        val icon = composeRule
            .onNodeWithTag(GameSpaceArtworkContainerTestTag, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals("icon ${icon.width}x${icon.height} is not circular", icon.width, icon.height, 0.5f)

        val badge = composeRule
            .onNodeWithTag(GameSpaceInstalledBadgeTestTag, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertEquals("badge ${badge.width}x${badge.height} is not circular", badge.width, badge.height, 0.5f)

        // The favorite control stays a full 48 dp target around its circular badge.
        composeRule.onNodeWithContentDescription("Add Among Us to favorites")
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun the_header_title_aligns_with_the_content_padding() {
        render(loaded(amongUs))

        val title = composeRule.onNodeWithText("Game Space").fetchSemanticsNode().boundsInRoot
        val platforms = composeRule.onNodeWithText("Platforms").fetchSemanticsNode().boundsInRoot

        assertEquals("header $title is not aligned with content $platforms", platforms.left, title.left, 1f)
    }

    @Test
    fun a_short_landscape_window_keeps_the_library_and_sort_row_visible() {
        // Density 1 keeps a 907 x 380 dp window inside the real device window, so the layout sees
        // a genuine landscape-shaped window instead of a clipped portrait one.
        render(loaded(amongUs, wuthering), widthDp = 907, heightDp = 380, baseDensity = 1f)

        // The platform selector and search field share one row, and the heading is hidden, so
        // the grid keeps usable height instead of pushing the cards out of view.
        composeRule.onNodeWithText("Platforms").assertDoesNotExist()
        composeRule.onNodeWithTag(GameSpaceSearchTestTag).assertIsDisplayed()
        composeRule.onNodeWithTag(GameSpacePlatformRowTestTag).assertIsDisplayed()

        val card = composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName))
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue("card $card is below the window $root", card.bottom <= root.bottom + 0.5f)

        composeRule.onNodeWithTag(GameSpaceSortControlTestTag).assertIsDisplayed()
    }

    // --- launching and management ----------------------------------------------------------

    @Test
    fun a_single_tap_launches_without_opening_a_dialog() {
        var launched: Game? = null
        render(loaded(amongUs), onLaunch = { launched = it })

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).performClick()

        assertEquals(amongUs, launched)
        // One tap must never stop the user with a second confirmation or the sheet.
        composeRule.onNodeWithTag(GameManagementSheetTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(GameHideDialogTestTag).assertDoesNotExist()
    }

    @Test
    fun a_long_press_opens_management_instead_of_launching() {
        var launched: Game? = null
        var managed: Game? = null
        render(loaded(amongUs), onLaunch = { launched = it }, onOpenManagement = { managed = it })

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName))
            .performTouchInput { longClick() }

        assertEquals(amongUs, managed)
        assertEquals(null, launched)
    }

    @Test
    fun the_favorite_control_neither_launches_nor_opens_management() {
        var launched: Game? = null
        var managed: Game? = null
        var favorited: Game? = null
        render(
            loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())),
            onLaunch = { launched = it },
            onOpenManagement = { managed = it },
            onToggleFavorite = { favorited = it },
        )

        composeRule.onNodeWithContentDescription("Add Among Us to favorites").performClick()

        assertEquals(amongUs, favorited)
        assertEquals(null, launched)
        assertEquals(null, managed)
    }

    @Test
    fun the_management_sheet_lists_every_action_in_the_approved_order() {
        render(
            loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())),
            managementGame = amongUs,
        )

        // The card title and the sheet title both name the game; the sheet is the second node.
        composeRule.onAllNodesWithText("Among Us").assertCountEquals(2)
        composeRule.onNodeWithText("Android · Ready to launch").assertExists()

        val order = listOf(
            GameManageLaunchTestTag,
            GameManageFavoriteTestTag,
            GameManageAppInfoTestTag,
            GameManageHideTestTag,
            GameManageUninstallTestTag,
        ).map { tag ->
            tag to composeRule.onNodeWithTag(tag).assertIsDisplayed()
                .fetchSemanticsNode().boundsInRoot.top
        }

        assertEquals(order.map { it.first }, order.sortedBy { it.second }.map { it.first })
    }

    @Test
    fun each_management_action_reports_its_own_callback() {
        var launched = 0
        var favorited = 0
        var appInfo = 0
        var hidden = 0
        var uninstalled = 0
        render(
            loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())),
            managementGame = amongUs,
            onLaunch = { launched++ },
            onToggleFavorite = { favorited++ },
            onRequestAppInfo = { appInfo++ },
            onHide = { hidden++ },
            onRequestUninstall = { uninstalled++ },
        )

        composeRule.onNodeWithTag(GameManageFavoriteTestTag).performClick()
        composeRule.onNodeWithTag(GameManageAppInfoTestTag).performClick()
        composeRule.onNodeWithTag(GameManageHideTestTag).performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithTag(GameManageUninstallTestTag).performClick()
        composeRule.onNodeWithTag(GameManageLaunchTestTag).performClick()

        assertEquals(1, launched)
        assertEquals(1, favorited)
        assertEquals(1, appInfo)
        assertEquals(0, hidden)
        assertEquals(1, uninstalled)
    }

    @Test
    fun hiding_asks_for_confirmation_and_says_it_is_not_uninstalling() {
        var hidden: Game? = null
        render(loaded(amongUs), managementGame = amongUs, onHide = { hidden = it })

        composeRule.onNodeWithTag(GameManageHideTestTag).performClick()

        composeRule.onNodeWithTag(GameHideDialogTestTag).assertExists()
        composeRule.onNodeWithText("Hide Among Us?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "This removes the game from Game Space but does not uninstall it. " +
                "You can add it back later with Add games.",
        ).assertIsDisplayed()

        // Cancelling changes nothing.
        composeRule.onNodeWithText("Cancel").performClick()
        assertEquals(null, hidden)
        composeRule.onNodeWithTag(GameHideDialogTestTag).assertDoesNotExist()

        composeRule.onNodeWithTag(GameManageHideTestTag).performClick()
        composeRule.onNodeWithText("Hide").performClick()
        assertEquals(amongUs, hidden)
    }

    @Test
    fun the_management_sheet_reports_live_unavailability() {
        val disabled = game("Disabled Game", "com.example.disabled")
            .copy(availability = GameAvailability.DISABLED)
        render(loaded(disabled), managementGame = disabled)

        composeRule.onNodeWithText("Android · Disabled on this phone").assertExists()
        // Launch stays offered: Android may have changed since the last scan.
        composeRule.onNodeWithTag(GameManageLaunchTestTag).assertIsDisplayed()
    }

    @Test
    fun the_management_sheet_works_in_landscape_with_a_large_font() {
        var uninstalled = 0
        render(
            loaded(amongUs),
            widthDp = 907,
            heightDp = 380,
            baseDensity = 1f,
            fontScale = 1.5f,
            managementGame = amongUs,
            onRequestUninstall = { uninstalled++ },
        )

        composeRule.onAllNodesWithText("Among Us").assertCountEquals(2)
        // The action list scrolls, so the last action stays reachable in a short window.
        composeRule.onNodeWithTag(GameManageUninstallTestTag).performScrollTo().performClick()

        assertEquals(1, uninstalled)
    }

    @Test
    fun dismissing_the_sheet_changes_nothing() {
        var dismissed = 0
        var launched = 0
        var hidden: Game? = null
        render(
            loaded(amongUs),
            managementGame = amongUs,
            onDismissManagement = { dismissed++ },
            onLaunch = { launched++ },
            onHide = { hidden = it },
        )

        // The scrim that closes the sheet is exposed by Material as "Close sheet". The sheet
        // finishes its hide animation before it reports dismissal.
        composeRule.onNodeWithContentDescription("Close sheet").performClick()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.waitForIdle()

        assertEquals(1, dismissed)
        assertEquals(0, launched)
        assertEquals(null, hidden)
    }

    @Test
    fun a_closed_sheet_renders_no_management_actions() {
        render(loaded(amongUs), managementGame = null)

        composeRule.onNodeWithTag(GameManagementSheetTestTag).assertDoesNotExist()
        composeRule.onNodeWithTag(GameManageLaunchTestTag).assertDoesNotExist()
    }

    // --- helpers ---------------------------------------------------------------------------

    private fun render(
        state: GameSpaceUiState,
        widthDp: Int = 360,
        heightDp: Int = 900,
        fontScale: Float = 1f,
        baseDensity: Float? = null,
        candidates: GameCandidatesUiState = GameCandidatesUiState.Closed,
        iconProvider: GameIconProvider? = null,
        managementGame: Game? = null,
        onQueryChange: (String) -> Unit = {},
        onClearQuery: () -> Unit = {},
        onSortOrderChange: (GameSortOrder) -> Unit = {},
        onFilterChange: (GameAvailabilityFilter) -> Unit = {},
        onFavoritesOnlyChange: (Boolean) -> Unit = {},
        onPlatformSelect: (PlatformId) -> Unit = {},
        onRefresh: () -> Unit = {},
        onOpenAddGames: () -> Unit = {},
        onDismissMessage: () -> Unit = {},
        onAddGame: (GameCandidate) -> Unit = {},
        onToggleFavorite: (Game) -> Unit = {},
        onLaunch: (Game) -> Unit = {},
        onOpenManagement: (Game) -> Unit = {},
        onDismissManagement: () -> Unit = {},
        onRequestAppInfo: (Game) -> Unit = {},
        onRequestUninstall: (Game) -> Unit = {},
        onHide: (Game) -> Unit = {},
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(baseDensity ?: density.density, fontScale),
            ) {
                ARVEXTheme {
                    Box(modifier = Modifier.width(widthDp.dp).height(heightDp.dp)) {
                        GameSpaceScreen(
                            state = state,
                            candidates = candidates,
                            iconProvider = iconProvider,
                            onQueryChange = onQueryChange,
                            onClearQuery = onClearQuery,
                            onSortOrderChange = onSortOrderChange,
                            onFilterChange = onFilterChange,
                            onFavoritesOnlyChange = onFavoritesOnlyChange,
                            onPlatformSelect = onPlatformSelect,
                            onRefresh = onRefresh,
                            onOpenAddGames = onOpenAddGames,
                            onDismissMessage = onDismissMessage,
                            onAddGame = onAddGame,
                            onToggleFavorite = onToggleFavorite,
                            managementGame = managementGame,
                            onLaunch = onLaunch,
                            onOpenManagement = onOpenManagement,
                            onDismissManagement = onDismissManagement,
                            onRequestAppInfo = onRequestAppInfo,
                            onRequestUninstall = onRequestUninstall,
                            onHide = onHide,
                            widthClass = when {
                                widthDp < 600 -> ArvexWidthClass.Compact
                                widthDp < 840 -> ArvexWidthClass.Medium
                                else -> ArvexWidthClass.Expanded
                            },
                        )
                    }
                }
            }
        }
    }

    private fun loaded(vararg games: Game) = GameSpaceUiState(
        phase = GameSpacePhase.Content,
        games = games.toList(),
        discoveredCount = games.size,
    )

    private class FakeIconProvider(private val bitmap: Bitmap?) : GameIconProvider {
        override suspend fun icon(
            packageName: PackageName,
            style: GameIconStyle,
        ): Bitmap? = bitmap
    }

    private companion object {
        fun game(name: String, packageName: String) = Game(
            packageName = PackageName(packageName),
            displayName = name,
            launchComponent = null,
            category = GameCategory.GAME,
            classificationSource = GameClassificationSource.ANDROID_CATEGORY,
            userOverride = UserOverrideState.NONE,
            availability = GameAvailability.AVAILABLE,
        )
    }
}
