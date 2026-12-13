package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Identity rules and the join between persisted history and the current library. */
class GameActivityTest {

    private val base = Instant.parse("2026-12-13T10:00:00Z")

    @Test
    fun `android identity uses the package and never the display name`() {
        val identity = GameIdentity.android(PackageName("com.example.game"))

        assertEquals(PlatformId.Android, identity.platformId)
        assertEquals("com.example.game", identity.gameId)
    }

    @Test
    fun `the same identifier on two platforms is two identities`() {
        val android = GameIdentity(PlatformId.Android, "com.example.game")
        val steam = GameIdentity(PlatformId.Steam, "com.example.game")

        assertTrue(android != steam)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a blank game id is rejected`() {
        GameIdentity(PlatformId.Android, " ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a summary cannot claim zero launches`() {
        GameActivitySummary(
            identity = GameIdentity(PlatformId.Android, "com.example.game"),
            firstLaunchAt = base,
            lastLaunchAt = base,
            launchCount = 0,
        )
    }

    @Test
    fun `recent games are newest first with a deterministic name fallback`() {
        val first = game("Alpha", "com.example.alpha")
        val second = game("Beta", "com.example.beta")
        val activity = listOf(
            summary(first, base.plusSeconds(10)),
            summary(second, base.plusSeconds(10)),
        )

        val recent = activity.resolveRecentGames(listOf(second, first))

        assertEquals(listOf(first, second), recent.map { it.game })
    }

    @Test
    fun `never launched and unavailable games are not offered as recent`() {
        val installed = game("Alpha", "com.example.alpha")
        val disabled = game("Beta", "com.example.beta", GameAvailability.DISABLED)
        val activity = listOf(
            summary(installed, base),
            summary(disabled, base.plusSeconds(5)),
        )

        val recent = activity.resolveRecentGames(listOf(installed, disabled))

        assertEquals(listOf(installed), recent.map { it.game })
    }

    @Test
    fun `history survives when the game is missing from the current library`() {
        val missing = game("Alpha", "com.example.alpha")
        val activity = listOf(summary(missing, base))

        assertTrue(activity.resolveRecentGames(emptyList()).isEmpty())
        // The summary itself is untouched and comes back with the game.
        assertEquals(activity, activity.resolveRecentGames(listOf(missing)).map { it.activity })
    }

    @Test
    fun `a hidden game is excluded even if the caller passes an unfiltered list`() {
        val hidden = game(
            name = "Alpha",
            packageName = "com.example.alpha",
            userOverride = UserOverrideState.HIDDEN,
        )
        val activity = listOf(summary(hidden, base))

        assertTrue(activity.resolveRecentGames(listOf(hidden)).isEmpty())
    }

    @Test
    fun `unavailable games can be kept when launchability is not required`() {
        val disabled = game("Beta", "com.example.beta", GameAvailability.DISABLED)
        val activity = listOf(summary(disabled, base))

        val recent = activity.resolveRecentGames(listOf(disabled), launchableOnly = false)

        assertEquals(listOf(disabled), recent.map { it.game })
    }

    @Test
    fun `the visible limit is taken after filtering, not before`() {
        val newest = game("Newest", "com.example.newest")
        val middle = game("Middle", "com.example.middle")
        val oldest = game("Oldest", "com.example.oldest")
        val hidden = game(
            name = "Hidden",
            packageName = "com.example.hidden",
            userOverride = UserOverrideState.HIDDEN,
        )
        val activity = listOf(
            summary(newest, base.plusSeconds(30)),
            summary(hidden, base.plusSeconds(20)),
            summary(middle, base.plusSeconds(10)),
            summary(oldest, base),
        )

        val recent = activity.resolveRecentGames(listOf(newest, middle, oldest, hidden))
            .limitRecent(limit = 2)

        // A limit-first caller would have dropped Middle. Filtering first keeps both visible games.
        assertEquals(listOf(newest, middle), recent.map { it.game })
    }

    private fun summary(game: Game, at: Instant) = GameActivitySummary(
        identity = GameIdentity.android(game.packageName),
        firstLaunchAt = at,
        lastLaunchAt = at,
        launchCount = 1,
    )

    private fun game(
        name: String,
        packageName: String,
        availability: GameAvailability = GameAvailability.AVAILABLE,
        userOverride: UserOverrideState = UserOverrideState.NONE,
    ) = Game(
        packageName = PackageName(packageName),
        displayName = name,
        launchComponent = null,
        category = GameCategory.GAME,
        classificationSource = GameClassificationSource.ANDROID_CATEGORY,
        userOverride = userOverride,
        availability = availability,
    )
}
