package com.arvex.gaming.feature.gamespace

import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import com.arvex.gaming.navigation.ArvexWidthClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Search, filter and ordering are pure functions, so they are verified here without Compose or a
 * device. These are the behaviours the screen relies on for every keystroke.
 */
class GameSpaceUiStateTest {

    private val amongUs = game("Among Us", "com.innersloth.spacemafia")
    private val wuthering = game("Wuthering Waves", "com.kurogame.wutheringwaves.global")
    private val silver = game(
        name = "Silver Palace",
        packageName = "com.elementagames.silverpalace.google",
        availability = GameAvailability.DISABLED,
    )
    private val library = listOf(amongUs, wuthering, silver)

    @Test
    fun `blank query keeps every game`() {
        assertEquals(library, library.matchingQuery(""))
        assertEquals(library, library.matchingQuery("   "))
    }

    @Test
    fun `query matches display name case insensitively`() {
        assertEquals(listOf(amongUs), library.matchingQuery("among"))
        assertEquals(listOf(amongUs), library.matchingQuery("AMONG US"))
        assertEquals(listOf(wuthering), library.matchingQuery("wuther"))
    }

    @Test
    fun `query matches package name so an identifier is searchable`() {
        assertEquals(listOf(silver), library.matchingQuery("elementagames"))
        assertEquals(listOf(wuthering), library.matchingQuery("kurogame"))
    }

    @Test
    fun `query trims surrounding whitespace`() {
        assertEquals(listOf(amongUs), library.matchingQuery("  among  "))
    }

    @Test
    fun `query with no match returns an empty list, not the whole library`() {
        assertTrue(library.matchingQuery("no such game").isEmpty())
    }

    @Test
    fun `available filter keeps only launchable games`() {
        assertEquals(listOf(amongUs, wuthering), library.matchingFilter(GameAvailabilityFilter.Available))
    }

    @Test
    fun `unavailable filter keeps only games that cannot launch`() {
        assertEquals(listOf(silver), library.matchingFilter(GameAvailabilityFilter.Unavailable))
    }

    @Test
    fun `all filter keeps the library unchanged`() {
        assertEquals(library, library.matchingFilter(GameAvailabilityFilter.All))
    }

    @Test
    fun `name ascending is case insensitive`() {
        val sorted = library.sortedWith(GameSortOrder.NameAscending.comparator())
        assertEquals(listOf(amongUs, silver, wuthering), sorted)
    }

    @Test
    fun `name descending reverses the exact order`() {
        val sorted = library.sortedWith(GameSortOrder.NameDescending.comparator())
        assertEquals(listOf(wuthering, silver, amongUs), sorted)
    }

    @Test
    fun `equal names keep a stable package tie-break`() {
        val first = game("Same", "com.example.aaa")
        val second = game("Same", "com.example.zzz")

        val ascending = listOf(second, first).sortedWith(GameSortOrder.NameAscending.comparator())
        assertEquals(listOf(first, second), ascending)

        val descending = listOf(first, second).sortedWith(GameSortOrder.NameDescending.comparator())
        assertEquals(listOf(second, first), descending)
    }

    @Test
    fun `controls compose search then filter then sort`() {
        val controls = GameSpaceControls(
            query = "a",
            filter = GameAvailabilityFilter.Available,
            sortOrder = GameSortOrder.NameDescending,
        )
        // "a" matches all three; Available removes Silver Palace; descending puts Wuthering first.
        assertEquals(listOf(wuthering, amongUs), library.applyControls(controls))
    }

    @Test
    fun `empty library and no matches are different states`() {
        val emptyLibrary = GameSpaceUiState(
            phase = GameSpacePhase.Content,
            games = emptyList(),
            discoveredCount = 0,
        )
        assertTrue(emptyLibrary.isLibraryEmpty)
        assertFalse(emptyLibrary.hasNoMatches)

        val noMatches = GameSpaceUiState(
            phase = GameSpacePhase.Content,
            games = emptyList(),
            discoveredCount = 3,
            query = "zzz",
        )
        assertFalse(noMatches.isLibraryEmpty)
        assertTrue(noMatches.hasNoMatches)
    }

    @Test
    fun `a failure is never an empty library`() {
        val failed = GameSpaceUiState(phase = GameSpacePhase.DiscoveryFailed(
            com.arvex.gaming.core.domain.GameDiscoveryFailure.QUERY_FAILED,
        ))
        assertFalse(failed.isLoaded)
        assertFalse(failed.isLibraryEmpty)
        assertFalse(failed.hasNoMatches)
    }

    @Test
    fun `default state is the loading phase with no games`() {
        val state = GameSpaceUiState()
        assertEquals(GameSpacePhase.Loading, state.phase)
        assertFalse(state.isLoaded)
        assertEquals(GameSortOrder.NameAscending, state.sortOrder)
        assertEquals(GameAvailabilityFilter.All, state.filter)
    }

    @Test
    fun `grid columns follow the approved responsive rule`() {
        assertEquals(3, gamespaceColumnCount(ArvexWidthClass.Compact))
        assertEquals(4, gamespaceColumnCount(ArvexWidthClass.Medium))
        assertEquals(6, gamespaceColumnCount(ArvexWidthClass.Expanded))
    }

    private fun game(
        name: String,
        packageName: String,
        availability: GameAvailability = GameAvailability.AVAILABLE,
    ) = Game(
        packageName = PackageName(packageName),
        displayName = name,
        launchComponent = null,
        category = GameCategory.GAME,
        classificationSource = GameClassificationSource.ANDROID_CATEGORY,
        userOverride = UserOverrideState.NONE,
        availability = availability,
    )
}
