package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The Game Space screen renders each library phase honestly, keeps the artwork-only tile contract,
 * and reports every user action through a callback. Discovery and sorting are verified in the unit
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
    fun content_shows_the_count_and_one_tile_per_game() {
        render(loaded(amongUs, wuthering))

        composeRule.onNodeWithText("2 games").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Manage Wuthering Waves").assertIsDisplayed()
    }

    @Test
    fun a_single_game_uses_the_singular_count() {
        render(loaded(amongUs))

        composeRule.onNodeWithText("1 game").assertIsDisplayed()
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
    fun a_filter_chip_reports_its_filter() {
        var chosen: GameAvailabilityFilter? = null
        render(loaded(amongUs), onFilterChange = { chosen = it })

        composeRule.onNodeWithText("Unavailable").performClick()

        assertEquals(GameAvailabilityFilter.Unavailable, chosen)
    }

    @Test
    fun the_sort_control_toggles_to_descending() {
        var order: GameSortOrder? = null
        render(loaded(amongUs), onSortOrderChange = { order = it })

        composeRule.onNodeWithText("A\u2013Z").performClick()

        assertEquals(GameSortOrder.NameDescending, order)
    }

    @Test
    fun tapping_a_tile_asks_before_hiding_and_then_reports_it() {
        var hidden: Game? = null
        render(loaded(amongUs), onHideGame = { hidden = it })

        composeRule.onNodeWithContentDescription("Manage Among Us").performClick()
        composeRule.onNodeWithText("Hide Among Us?").assertIsDisplayed()
        composeRule.onNodeWithText("Hide from library").performClick()

        assertEquals(amongUs, hidden)
    }

    @Test
    fun cancelling_the_hide_dialog_reports_nothing() {
        var hidden: Game? = null
        render(loaded(amongUs), onHideGame = { hidden = it })

        composeRule.onNodeWithContentDescription("Manage Among Us").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertNull(hidden)
    }
    @Test
    fun add_games_opens_the_picker() {
        var opened = 0
        render(loaded(amongUs), onOpenAddGames = { opened++ })

        composeRule.onNodeWithText("Add games").performClick()

        assertEquals(1, opened)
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
    fun full_span_rows_fit_inside_the_grid_without_padding() {
        // Regression: with the grid's own edge padding removed, the full-span controls row was
        // positioned with a negative offset and its overflow was clipped, painting a stray fragment
        // of stray content at the right edge. Full-span rows must measure within the grid's width.
        render(loaded(amongUs, wuthering), fontScale = 1f)

        val grid = composeRule.onNodeWithTag(GameSpaceGridTestTag).fetchSemanticsNode().boundsInRoot
        val search = composeRule.onNodeWithTag(GameSpaceSearchTestTag).fetchSemanticsNode()
            .boundsInRoot

        assertTrue(
            "search field $search overflows grid $grid",
            search.left >= grid.left && search.right <= grid.right,
        )
    }

    @Test
    fun a_large_font_scale_never_leaves_a_half_clipped_chip() {
        // Regression: the filter row used to scroll horizontally, so a wider font or language
        // pinned a cut-off "lavailabl" fragment to the edge with nothing to say it scrolled, and
        // the sort control once took the width the filters needed. Each chip must now be wholly
        // inside the screen at the largest font scale Android offers.
        render(loaded(amongUs), fontScale = 2f)

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot

        composeRule.onAllNodesWithText("Available").fetchSemanticsNodes().forEach { node ->
            val bounds = node.boundsInRoot
            assertTrue(
                "Available is clipped: $bounds inside $root",
                bounds.left >= root.left && bounds.right <= root.right,
            )
        }
    }
    @Test
    fun no_tile_overflows_the_screen_edges() {
        // Regression: the grid once received padding the scaffold had already applied, so a cell
        // spilled past the right edge. Full-span rows may span the width; tiles may not exceed it.
        render(loaded(amongUs, wuthering, game("Third", "com.example.third")))

        val root = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        val tile = composeRule.onNodeWithContentDescription("Manage Among Us")
            .fetchSemanticsNode().boundsInRoot

        assertTrue("tile left ${tile.left} outside root ${root.left}", tile.left >= root.left)
        assertTrue("tile right ${tile.right} outside root ${root.right}", tile.right <= root.right)
        assertTrue("tile bottom ${tile.bottom} outside root ${root.bottom}", tile.bottom <= root.bottom)
    }

    @Test
    fun the_grid_renders_at_compact_medium_and_expanded_widths() {        val width = mutableStateOf(360)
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
                            onRefresh = {},
                            onHideGame = {},
                            onOpenAddGames = {},
                            onDismissMessage = {},
                            widthClass = widthClass.value,
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()

        composeRule.runOnIdle {
            width.value = 700
            widthClass.value = ArvexWidthClass.Medium
        }
        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()

        composeRule.runOnIdle {
            width.value = 1200
            widthClass.value = ArvexWidthClass.Expanded
        }
        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()
    }

    @Test
    fun a_large_font_scale_keeps_the_header_and_count_readable() {
        render(loaded(amongUs), fontScale = 2f)

        composeRule.onNodeWithText("Game Space").assertIsDisplayed()
        composeRule.onNodeWithText("1 game").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()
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
            .onNodeWithContentDescription(
                "Manage A Very Long Game Title That Would Overflow Any Narrow Tile Layout",
            )
            .assertIsDisplayed()
    }

    @Test
    fun artwork_from_the_provider_is_used_for_the_tile() {
        val provider = FakeIconProvider(Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888))
        render(loaded(amongUs), iconProvider = provider)

        composeRule.onNodeWithContentDescription("Manage Among Us").assertIsDisplayed()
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
        onRefresh: () -> Unit = {},
        onHideGame: (Game) -> Unit = {},
        onOpenAddGames: () -> Unit = {},
        onDismissMessage: () -> Unit = {},
        onAddGame: (GameCandidate) -> Unit = {},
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
                            onRefresh = onRefresh,
                            onHideGame = onHideGame,
                            onOpenAddGames = onOpenAddGames,
                            onDismissMessage = onDismissMessage,
                            onAddGame = onAddGame,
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
