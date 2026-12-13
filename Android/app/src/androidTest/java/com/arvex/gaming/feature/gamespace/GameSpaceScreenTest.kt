package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.arvex.gaming.core.data.game.GameIconProvider
import com.arvex.gaming.core.domain.GameCandidate
import com.arvex.gaming.core.domain.GameDiscoveryFailure
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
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
        composeRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Search games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("More options").assertIsDisplayed()

        // The large title block, subtitle and visible refresh action are gone.
        composeRule.onNodeWithText("Your library").assertDoesNotExist()
        composeRule.onNodeWithText("Refresh library").assertDoesNotExist()
    }

    @Test
    fun the_three_library_tabs_are_present_and_all_games_is_selected() {
        render(loaded(amongUs))

        composeRule.onNodeWithText("All Games").assertIsDisplayed()
        composeRule.onNodeWithText("Favorites").assertIsDisplayed()
        composeRule.onNodeWithText("Collections").assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpaceTabTestTag(GameSpaceTab.AllGames)).assertIsSelected()
        composeRule.onNodeWithTag(gameSpaceTabTestTag(GameSpaceTab.Favorites)).assertIsNotSelected()
    }

    @Test
    fun selecting_favorites_reports_the_tab() {
        var selected: GameSpaceTab? = null
        render(loaded(amongUs), onTabSelect = { selected = it })

        composeRule.onNodeWithTag(gameSpaceTabTestTag(GameSpaceTab.Favorites)).performClick()

        assertEquals(GameSpaceTab.Favorites, selected)
    }

    @Test
    fun favorites_tab_renders_the_supplied_favorite_games() {
        render(
            loaded(amongUs).copy(
                selectedTab = GameSpaceTab.Favorites,
                games = listOf(amongUs),
                installedFavoriteCount = 1,
                favoriteState = GameSpaceFavoritesUiState.Available(setOf(amongUs.packageName)),
            ),
        )

        composeRule.onNodeWithTag(gameSpaceCardTestTag(amongUs.packageName)).assertIsDisplayed()
        composeRule.onNodeWithTag(gameSpaceCardTestTag(wuthering.packageName)).assertDoesNotExist()
    }

    @Test
    fun an_empty_favorites_tab_explains_how_to_add_one() {
        render(
            GameSpaceUiState(
                phase = GameSpacePhase.Content,
                games = emptyList(),
                discoveredCount = 2,
                selectedTab = GameSpaceTab.Favorites,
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
                selectedTab = GameSpaceTab.Favorites,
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
    fun favorites_loading_is_not_an_empty_favorites_tab() {
        render(
            loaded(amongUs).copy(
                selectedTab = GameSpaceTab.Favorites,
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
                selectedTab = GameSpaceTab.Favorites,
                games = emptyList(),
                favoriteState = GameSpaceFavoritesUiState.Failed,
            ),
        )

        composeRule.onNodeWithText("Favorites could not be loaded").assertIsDisplayed()
        composeRule.onNodeWithText("No favorite games yet").assertDoesNotExist()
    }

    @Test
    fun collections_is_an_honest_unavailable_state() {
        render(
            loaded(amongUs).copy(
                selectedTab = GameSpaceTab.Collections,
                games = emptyList(),
            ),
        )

        composeRule.onNodeWithText("Collections aren\u2019t available yet").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "ARVEX does not have a collections feature yet. " +
                    "Your library and favorites are unaffected.",
            )
            .assertIsDisplayed()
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
    fun library_cards_show_names_installed_badge_and_independent_favorite_button() {
        render(loaded(amongUs).copy(favoriteState = GameSpaceFavoritesUiState.Available(emptySet())))

        composeRule.onNodeWithText("Among Us").assertIsDisplayed()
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

        composeRule.onNodeWithText("Among Us").assertIsDisplayed()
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
    fun the_overflow_offers_only_the_connected_phone_source() {
        render(loaded(amongUs))

        composeRule.onNodeWithContentDescription("More options").performClick()

        composeRule.onNodeWithText("Source: Phone").assertIsDisplayed()
        composeRule.onNodeWithText("Steam").assertDoesNotExist()
        composeRule.onNodeWithText("Epic Games").assertDoesNotExist()
        composeRule.onNodeWithText("Emulators").assertDoesNotExist()
    }

    @Test
    fun the_overflow_source_reports_selection() {
        var source: GameSpaceSource? = null
        render(loaded(amongUs), onSourceSelect = { source = it })

        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onNodeWithText("Source: Phone").performClick()

        assertEquals(GameSpaceSource.Phone, source)
    }

    @Test
    fun the_overflow_refresh_stays_available_without_a_header_button() {
        var refreshes = 0
        render(loaded(amongUs), onRefresh = { refreshes++ })

        composeRule.onNodeWithContentDescription("More options").performClick()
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
    fun the_bottom_filter_is_independent_and_opens_the_same_sheet() {
        render(loaded(amongUs))

        composeRule.onNodeWithTag(GameSpaceBottomFilterTestTag).performClick()

        composeRule.onNodeWithText("Filter games").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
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
    fun an_active_filter_is_announced_on_the_bottom_button() {
        render(loaded(amongUs).copy(filter = GameAvailabilityFilter.Unavailable))

        composeRule
            .onNodeWithContentDescription("Filter by availability, Unavailable selected")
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
    fun the_app_bar_search_action_focuses_the_search_field() {
        render(loaded(amongUs))

        composeRule.onNodeWithContentDescription("Search games").performClick()

        composeRule.onNode(hasSetTextAction()).assertIsFocused()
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
    fun the_back_action_reports_navigation() {
        var backs = 0
        render(loaded(amongUs), onNavigateBack = { backs++ })

        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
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
        // A short name, a medium name and a long name must all produce the same card height; the
        // title area reserves its lines instead of letting the text size the card.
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
                            onSourceSelect = {},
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
    fun a_large_font_scale_keeps_the_header_and_tabs_readable() {
        render(loaded(amongUs), fontScale = 2f)

        composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        composeRule.onNodeWithText("All Games").assertIsDisplayed()
        composeRule.onNodeWithText("Collections").assertIsDisplayed()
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

    // --- helpers ---------------------------------------------------------------------------

    private fun render(
        state: GameSpaceUiState,
        widthDp: Int = 360,
        fontScale: Float = 1f,
        candidates: GameCandidatesUiState = GameCandidatesUiState.Closed,
        iconProvider: GameIconProvider? = null,
        onQueryChange: (String) -> Unit = {},
        onClearQuery: () -> Unit = {},
        onSortOrderChange: (GameSortOrder) -> Unit = {},
        onFilterChange: (GameAvailabilityFilter) -> Unit = {},
        onSourceSelect: (GameSpaceSource) -> Unit = {},
        onRefresh: () -> Unit = {},
        onOpenAddGames: () -> Unit = {},
        onDismissMessage: () -> Unit = {},
        onNavigateBack: () -> Unit = {},
        onTabSelect: (GameSpaceTab) -> Unit = {},
        onAddGame: (GameCandidate) -> Unit = {},
        onToggleFavorite: (Game) -> Unit = {},
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale),
            ) {
                ARVEXTheme {
                    Box(modifier = Modifier.width(widthDp.dp).height(900.dp)) {
                        GameSpaceScreen(
                            state = state,
                            candidates = candidates,
                            iconProvider = iconProvider,
                            onQueryChange = onQueryChange,
                            onClearQuery = onClearQuery,
                            onSortOrderChange = onSortOrderChange,
                            onFilterChange = onFilterChange,
                            onSourceSelect = onSourceSelect,
                            onRefresh = onRefresh,
                            onOpenAddGames = onOpenAddGames,
                            onDismissMessage = onDismissMessage,
                            onNavigateBack = onNavigateBack,
                            onTabSelect = onTabSelect,
                            onAddGame = onAddGame,
                            onToggleFavorite = onToggleFavorite,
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
        override suspend fun icon(packageName: PackageName): Bitmap? = bitmap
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
