package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.GameLaunchComponent
import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Routing is pure domain logic: it must send a request to the platform's own launcher and must
 * never invent a success for a platform that has no launcher.
 */
class GameLaunchTest {

    private val packageName = PackageName("com.example.game")

    @Test
    fun `a target is built from the game's last known component`() {
        val component = GameLaunchComponent(packageName, "com.example.game.MainActivity")

        assertEquals(
            GameLaunchTarget(packageName, "com.example.game.MainActivity"),
            GameLaunchTarget.from(packageName, component),
        )
        assertEquals(GameLaunchTarget(packageName, null), GameLaunchTarget.from(packageName, null))
    }

    @Test
    fun `the matching platform launcher receives the request`() = runTest {
        val android = RecordingLauncher(PlatformId.Android)
        val launcher = DefaultGameLauncher(listOf(android))
        val target = GameLaunchTarget(packageName, "com.example.game.MainActivity")

        val outcome = launcher.launch(PlatformId.Android, target)

        assertEquals(GameLaunchOutcome.Dispatched, outcome)
        assertEquals(listOf(PlatformId.Android to target), android.requests)
    }

    @Test
    fun `an unregistered platform is unsupported and nothing is called`() = runTest {
        val android = RecordingLauncher(PlatformId.Android)
        val launcher = DefaultGameLauncher(listOf(android))

        val outcome = launcher.launch(PlatformId.Steam, GameLaunchTarget(packageName))

        assertEquals(GameLaunchOutcome.UnsupportedPlatform, outcome)
        assertTrue(android.requests.isEmpty())
    }

    @Test
    fun `a platform launcher's typed failure is passed through unchanged`() = runTest {
        val android = RecordingLauncher(PlatformId.Android, GameLaunchOutcome.Disabled)
        val launcher = DefaultGameLauncher(listOf(android))

        assertEquals(
            GameLaunchOutcome.Disabled,
            launcher.launch(PlatformId.Android, GameLaunchTarget(packageName)),
        )
    }

    private class RecordingLauncher(
        override val platformId: PlatformId,
        private val outcome: GameLaunchOutcome = GameLaunchOutcome.Dispatched,
    ) : PlatformGameLauncher {
        val requests = mutableListOf<Pair<PlatformId, GameLaunchTarget>>()

        override suspend fun launch(target: GameLaunchTarget): GameLaunchOutcome {
            requests += platformId to target
            return outcome
        }
    }
}
