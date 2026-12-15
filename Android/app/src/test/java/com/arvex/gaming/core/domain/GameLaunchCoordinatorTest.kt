package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The application-wide launch gate Home and Game Space share.
 *
 * These tests cover the behaviour that used to live inside `GameSpaceViewModel`: one dispatch at a
 * time, a short window after a successful dispatch, and a released slot after a failure or a
 * cancellation. They also prove that a failed attempt never opens the duplicate window.
 */
class GameLaunchCoordinatorTest {

    private val target = GameLaunchTarget(
        packageName = PackageName("com.example.game"),
        activityName = "com.example.game.MainActivity",
    )

    @Test
    fun `one request reaches the launcher and reports its outcome`() = runTest {
        val launcher = RecordingLauncher()
        val coordinator = GameLaunchCoordinator(launcher, clock = { 0L })

        val attempt = coordinator.launch(PlatformId.Android, target)

        assertEquals(GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched), attempt)
        assertEquals(listOf(PlatformId.Android to target), launcher.requests)
    }

    @Test
    fun `a second request is suppressed while the first is still running`() = runTest {
        val gate = CompletableDeferred<GameLaunchOutcome>()
        val launcher = object : GameLauncher {
            var calls = 0

            override suspend fun launch(
                platformId: PlatformId,
                target: GameLaunchTarget,
            ): GameLaunchOutcome {
                calls++
                return gate.await()
            }
        }
        var now = 0L
        val coordinator = GameLaunchCoordinator(launcher, clock = { now })
        val first = async { coordinator.launch(PlatformId.Android, target) }
        advanceUntilIdle()

        val duplicate = coordinator.launch(PlatformId.Android, target)

        assertEquals(GameLaunchAttempt.Suppressed, duplicate)
        assertEquals(1, launcher.calls)
        now += GameLaunchCoordinator.DUPLICATE_WINDOW_MILLIS
        gate.complete(GameLaunchOutcome.Dispatched)
        assertEquals(
            GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched),
            first.await(),
        )
    }

    @Test
    fun `a dispatched launch blocks repeats for the window and then allows one`() = runTest {
        var now = 10_000L
        val launcher = RecordingLauncher()
        val coordinator = GameLaunchCoordinator(launcher, clock = { now })

        assertEquals(
            GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched),
            coordinator.launch(PlatformId.Android, target),
        )

        now += GameLaunchCoordinator.DUPLICATE_WINDOW_MILLIS - 1
        assertEquals(GameLaunchAttempt.Suppressed, coordinator.launch(PlatformId.Android, target))

        now += 1
        assertEquals(
            GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched),
            coordinator.launch(PlatformId.Android, target),
        )
        assertEquals(2, launcher.requests.size)
    }

    @Test
    fun `a thrown launcher error is a failure and never opens the duplicate window`() = runTest {
        val launcher = object : GameLauncher {
            var calls = 0

            override suspend fun launch(
                platformId: PlatformId,
                target: GameLaunchTarget,
            ): GameLaunchOutcome {
                calls++
                if (calls == 1) throw IllegalStateException("launcher broke")
                return GameLaunchOutcome.Dispatched
            }
        }
        val coordinator = GameLaunchCoordinator(launcher, clock = { 0L })

        val failed = coordinator.launch(PlatformId.Android, target)
        val retry = coordinator.launch(PlatformId.Android, target)

        assertEquals(GameLaunchAttempt.Completed(GameLaunchOutcome.Failed), failed)
        assertEquals(GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched), retry)
        assertEquals(2, launcher.calls)
    }

    @Test
    fun `a non-dispatch outcome does not block the next request`() = runTest {
        val launcher = RecordingLauncher(GameLaunchOutcome.NotInstalled)
        val coordinator = GameLaunchCoordinator(launcher, clock = { 0L })

        coordinator.launch(PlatformId.Android, target)
        coordinator.launch(PlatformId.Android, target)

        assertEquals(2, launcher.requests.size)
    }

    @Test
    fun `cancellation is rethrown and releases the in-flight slot`() = runTest {
        val gate = CompletableDeferred<GameLaunchOutcome>()
        val launcher = object : GameLauncher {
            var calls = 0

            override suspend fun launch(
                platformId: PlatformId,
                target: GameLaunchTarget,
            ): GameLaunchOutcome {
                calls++
                return if (calls == 1) gate.await() else GameLaunchOutcome.Dispatched
            }
        }
        val coordinator = GameLaunchCoordinator(launcher, clock = { 0L })
        val first = async { coordinator.launch(PlatformId.Android, target) }
        advanceUntilIdle()

        first.cancel()
        advanceUntilIdle()

        val retry = coordinator.launch(PlatformId.Android, target)

        assertEquals(GameLaunchAttempt.Completed(GameLaunchOutcome.Dispatched), retry)
        assertEquals(2, launcher.calls)
    }

    private class RecordingLauncher(
        private val outcome: GameLaunchOutcome = GameLaunchOutcome.Dispatched,
    ) : GameLauncher {
        val requests = mutableListOf<Pair<PlatformId, GameLaunchTarget>>()

        override suspend fun launch(
            platformId: PlatformId,
            target: GameLaunchTarget,
        ): GameLaunchOutcome {
            requests += platformId to target
            return outcome
        }
    }
}
