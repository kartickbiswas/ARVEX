package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.domain.GameAllowlist
import com.arvex.gaming.core.domain.GameDiscoveryResult
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Grouping, selection, label fallback, availability and classification of launcher snapshots. These
 * are host JVM tests; the mapper uses no Android class.
 */
class LauncherGameMapperTest {

    private val packageName = PackageName("com.example.game")

    private fun snapshot(
        packageName: String = "com.example.game",
        activityName: String = "com.example.game.MainActivity",
        label: String? = "Example Game",
        category: GameCategory = GameCategory.GAME,
        applicationEnabled: Boolean = true,
        activityEnabled: Boolean = true,
    ) = LauncherAppSnapshot(
        packageName = packageName,
        activityName = activityName,
        label = label,
        category = category,
        applicationEnabled = applicationEnabled,
        activityEnabled = activityEnabled,
    )

    private fun map(
        snapshots: List<LauncherAppSnapshot>,
        allowlist: GameAllowlist = GameAllowlist.Empty,
        overrides: Map<PackageName, UserGameOverrides> = emptyMap(),
    ): GameDiscoveryResult.Discovered =
        LauncherGameMapper(allowlist).map(snapshots, overrides) as GameDiscoveryResult.Discovered

    @Test
    fun `a valid launchable app maps to the expected domain values`() {
        val game = map(listOf(snapshot())).games.single()

        assertEquals(packageName, game.packageName)
        assertEquals("Example Game", game.displayName)
        assertEquals("com.example.game.MainActivity", game.launchComponent?.activityName)
        assertEquals(GameCategory.GAME, game.category)
        assertEquals(GameClassificationSource.ANDROID_CATEGORY, game.classificationSource)
        assertEquals(UserOverrideState.NONE, game.userOverride)
        assertEquals(GameAvailability.AVAILABLE, game.availability)
    }

    @Test
    fun `undefined category stays eligible for allowlist classification`() {
        val allowlist = GameAllowlist.of("com.example.game")

        val result = map(
            snapshots = listOf(snapshot(category = GameCategory.UNDEFINED)),
            allowlist = allowlist,
        )

        val game = result.games.single()
        assertEquals(GameClassificationSource.CURATED_ALLOWLIST, game.classificationSource)
        assertEquals(GameCategory.UNDEFINED, game.category)
    }

    @Test
    fun `an unknown undefined package is excluded`() {
        val result = map(listOf(snapshot(category = GameCategory.UNDEFINED)))

        assertTrue(result.games.isEmpty())
        assertEquals(1, result.excludedPackageCount)
        assertEquals(0, result.invalidMetadataCount)
    }

    @Test
    fun `multiple launcher activities do not create duplicate package entries`() {
        val result = map(
            listOf(
                snapshot(activityName = "com.example.game.SecondActivity"),
                snapshot(activityName = "com.example.game.MainActivity"),
                snapshot(activityName = "com.example.game.ZActivity"),
            ),
        )

        assertEquals(1, result.games.size)
    }

    @Test
    fun `activity selection prefers enabled then the smallest name and ignores input order`() {
        val activities = listOf(
            snapshot(activityName = "com.example.game.ZActivity"),
            snapshot(activityName = "com.example.game.DisabledActivity", activityEnabled = false),
            snapshot(activityName = "com.example.game.MainActivity"),
        )

        val first = map(activities).games.single()
        val second = map(activities.reversed()).games.single()

        assertEquals("com.example.game.MainActivity", first.launchComponent?.activityName)
        assertEquals(first, second)
    }

    @Test
    fun `a disabled application is a game with disabled availability`() {
        val game = map(listOf(snapshot(applicationEnabled = false))).games.single()

        assertEquals(GameAvailability.DISABLED, game.availability)
    }

    @Test
    fun `a missing launch target is represented without failing the scan`() {
        val game = map(listOf(snapshot(activityName = " "))).games.single()

        assertNull(game.launchComponent)
        assertEquals(GameAvailability.LAUNCH_TARGET_MISSING, game.availability)
    }

    @Test
    fun `blank labels fall back to the last package segment`() {
        val result = map(
            listOf(
                snapshot(packageName = "com.example.blank", label = "   "),
                snapshot(packageName = "com.example.missing", label = null,
                    activityName = "com.example.missing.MainActivity"),
            ),
        )

        assertEquals(
            listOf("blank", "missing"),
            result.games.map { it.displayName },
        )
    }

    @Test
    fun `labels are trimmed but otherwise preserved`() {
        val game = map(listOf(snapshot(label = "  Wuthering Waves  "))).games.single()

        assertEquals("Wuthering Waves", game.displayName)
    }

    @Test
    fun `an invalid package identifier is counted and does not crash the scan`() {
        val result = map(
            listOf(
                snapshot(packageName = "com..invalid"),
                snapshot(packageName = "com.example.valid", activityName = "com.example.valid.MainActivity"),
            ),
        )

        assertEquals(1, result.invalidMetadataCount)
        assertEquals(1, result.games.size)
        assertEquals("com.example.valid", result.games.single().packageName.value)
    }

    @Test
    fun `category game becomes a game`() {
        val game = map(listOf(snapshot(category = GameCategory.GAME))).games.single()

        assertEquals(GameClassificationSource.ANDROID_CATEGORY, game.classificationSource)
    }

    @Test
    fun `user added override includes an undefined package`() {
        val overrides = mapOf(packageName to UserGameOverrides(added = true))

        val game = map(
            snapshots = listOf(snapshot(category = GameCategory.UNDEFINED)),
            overrides = overrides,
        ).games.single()

        assertEquals(GameClassificationSource.USER_ADDED, game.classificationSource)
        assertEquals(UserOverrideState.ADDED, game.userOverride)
    }

    @Test
    fun `user hidden wins over a category game`() {
        val result = map(
            snapshots = listOf(snapshot(category = GameCategory.GAME)),
            overrides = mapOf(packageName to UserGameOverrides(hidden = true)),
        )

        assertTrue(result.games.isEmpty())
        assertEquals(1, result.excludedPackageCount)
    }

    @Test
    fun `games are sorted by label then package`() {
        val result = map(
            listOf(
                snapshot(packageName = "com.example.z", activityName = "com.example.z.Main", label = "Beta"),
                snapshot(packageName = "com.example.a", activityName = "com.example.a.Main", label = "alpha"),
                snapshot(packageName = "com.example.b", activityName = "com.example.b.Main", label = "Alpha"),
            ),
        )

        assertEquals(listOf("alpha", "Alpha", "Beta"), result.games.map { it.displayName })
    }
}
