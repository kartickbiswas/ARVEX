package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Behaviour of the pure game classifier. These are host JVM tests: no Android class is loaded, so a
 * framework dependency in the classifier would fail the build.
 */
class GameClassifierTest {

    private val game = PackageName("com.example.game")
    private val other = PackageName("com.example.other")

    private fun classify(
        packageName: PackageName = game,
        category: GameCategory = GameCategory.UNDEFINED,
        overrides: UserGameOverrides = UserGameOverrides(),
        allowlist: GameAllowlist = GameAllowlist.Empty,
        hasLauncherActivity: Boolean = true,
    ): GameClassification = GameClassifier.classify(
        packageName = packageName,
        category = category,
        overrides = overrides,
        allowlist = allowlist,
        hasLauncherActivity = hasLauncherActivity,
    )

    @Test
    fun `category game is classified as a game`() {
        assertEquals(
            GameClassification.Game(GameClassificationSource.ANDROID_CATEGORY),
            classify(category = GameCategory.GAME),
        )
    }

    @Test
    fun `undefined category is not a game on its own`() {
        assertEquals(GameClassification.NotAGame, classify(category = GameCategory.UNDEFINED))
    }

    @Test
    fun `no other category is classified as a game`() {
        val nonGameCategories = GameCategory.entries.filterNot {
            it == GameCategory.GAME || it == GameCategory.UNDEFINED
        }

        assertTrue("the test must cover every non-game category", nonGameCategories.size >= 8)
        nonGameCategories.forEach { category ->
            assertEquals(
                "$category must not classify a game",
                GameClassification.NotAGame,
                classify(category = category),
            )
        }
    }

    @Test
    fun `allowlisted package is a game`() {
        val allowlist = GameAllowlist.of(game.value)

        assertEquals(
            GameClassification.Game(GameClassificationSource.CURATED_ALLOWLIST),
            classify(allowlist = allowlist),
        )
    }

    @Test
    fun `non allowlisted package is not classified by the allowlist`() {
        val allowlist = GameAllowlist.of(other.value)

        assertEquals(GameClassification.NotAGame, classify(allowlist = allowlist))
    }

    @Test
    fun `duplicate allowlist entries behave like one entry`() {
        val allowlist = GameAllowlist.of(game.value, game.value, game.value)

        assertEquals(1, allowlist.size)
        assertEquals(
            GameClassification.Game(GameClassificationSource.CURATED_ALLOWLIST),
            classify(allowlist = allowlist),
        )
    }

    @Test
    fun `invalid allowlist package identifiers are rejected`() {
        val invalid = listOf("", "game", ".com.example", "com..example", "com.1example")

        invalid.forEach { value ->
            assertThrows(IllegalArgumentException::class.java) {
                GameAllowlist.of(value)
            }
        }
    }

    @Test
    fun `user added package is a game even without category metadata`() {
        assertEquals(
            GameClassification.Game(GameClassificationSource.USER_ADDED),
            classify(overrides = UserGameOverrides(added = true), category = GameCategory.UNDEFINED),
        )
    }

    @Test
    fun `user added package without a launcher activity is not a game`() {
        assertEquals(
            GameClassification.NotAGame,
            classify(
                overrides = UserGameOverrides(added = true),
                hasLauncherActivity = false,
            ),
        )
    }

    @Test
    fun `user hidden package is excluded`() {
        assertEquals(
            GameClassification.NotAGame,
            classify(overrides = UserGameOverrides(hidden = true)),
        )
    }

    @Test
    fun `user hidden overrides the android game category`() {
        assertEquals(
            GameClassification.NotAGame,
            classify(
                category = GameCategory.GAME,
                overrides = UserGameOverrides(hidden = true),
            ),
        )
    }

    @Test
    fun `user hidden overrides the curated allowlist`() {
        assertEquals(
            GameClassification.NotAGame,
            classify(
                allowlist = GameAllowlist.of(game.value),
                overrides = UserGameOverrides(hidden = true),
            ),
        )
    }

    @Test
    fun `user added overrides an undefined category`() {
        val result = classify(
            category = GameCategory.UNDEFINED,
            overrides = UserGameOverrides(added = true),
        )

        assertEquals(
            GameClassification.Game(GameClassificationSource.USER_ADDED),
            result,
        )
    }

    @Test
    fun `user added wins over the android category as the classification source`() {
        assertEquals(
            GameClassification.Game(GameClassificationSource.USER_ADDED),
            classify(
                category = GameCategory.GAME,
                overrides = UserGameOverrides(added = true),
            ),
        )
    }

    @Test
    fun `conflicting user decisions resolve to hidden`() {
        val overrides = UserGameOverrides(added = true, hidden = true)

        assertEquals(UserOverrideState.HIDDEN, overrides.effective)
        assertEquals(
            GameClassification.NotAGame,
            classify(
                category = GameCategory.GAME,
                allowlist = GameAllowlist.of(game.value),
                overrides = overrides,
            ),
        )
    }

    @Test
    fun `package identifiers compare by value`() {
        assertEquals(PackageName("com.example.game"), PackageName("com.example.game"))
        assertEquals(PackageName("com.example.game").hashCode(), game.hashCode())
        assertTrue(PackageName("com.example.game") != PackageName("com.example.other"))
    }

    @Test
    fun `classification is deterministic`() {
        val allowlist = GameAllowlist.of(other.value)
        val overrides = UserGameOverrides(added = true)

        val results = List(5) {
            classify(
                packageName = other,
                category = GameCategory.SOCIAL,
                overrides = overrides,
                allowlist = allowlist,
            )
        }

        assertEquals(1, results.toSet().size)
        assertEquals(GameClassification.Game(GameClassificationSource.USER_ADDED), results.first())
    }
}
