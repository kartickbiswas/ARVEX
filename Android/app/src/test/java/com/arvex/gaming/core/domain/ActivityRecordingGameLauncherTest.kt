package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.PackageName
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Activity is recorded only for an accepted dispatch, exactly once, and a history failure never
 * changes the launch result.
 */
class ActivityRecordingGameLauncherTest {

    private val target = GameLaunchTarget(
        packageName = PackageName("com.example.game"),
        activityName = "com.example.game.MainActivity",
    )
    private val dispatchedAt = Instant.parse("2026-12-13T10:15:30Z")

    @Test
    fun `one accepted dispatch records one event with the platform and stable id`() = runTest {
        val recorder = FakeActivityRepository()
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = { dispatchedAt },
        )

        val outcome = launcher.launch(PlatformId.Android, target)

        assertEquals(GameLaunchOutcome.Dispatched, outcome)
        assertEquals(
            listOf(GameIdentity(PlatformId.Android, "com.example.game") to dispatchedAt),
            recorder.recorded,
        )
    }

    @Test
    fun `a non-Android platform keeps its own identity`() = runTest {
        val recorder = FakeActivityRepository()
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = { dispatchedAt },
        )

        launcher.launch(
            PlatformId.Steam,
            target.copy(gameId = "steam-app-123"),
        )

        assertEquals(
            GameIdentity(PlatformId.Steam, "steam-app-123"),
            recorder.recorded.single().first,
        )
    }

    @Test
    fun `failed and unsupported outcomes are never recorded`() = runTest {
        val failures = listOf(
            GameLaunchOutcome.UnsupportedPlatform,
            GameLaunchOutcome.NotInstalled,
            GameLaunchOutcome.Disabled,
            GameLaunchOutcome.LaunchTargetMissing,
            GameLaunchOutcome.SecurityRestricted,
            GameLaunchOutcome.ActivityNotFound,
            GameLaunchOutcome.Failed,
        )

        failures.forEach { failure ->
            val recorder = FakeActivityRepository()
            val launcher = ActivityRecordingGameLauncher(
                delegate = FakeLauncher(failure),
                activityRepository = recorder,
                clock = { dispatchedAt },
            )

            assertEquals(failure, launcher.launch(PlatformId.Android, target))
            assertEquals("recorded $failure", emptyList<Any>(), recorder.recorded)
        }
    }

    @Test
    fun `a history write failure is reported and does not turn dispatch into failure`() = runTest {
        val error = IOException("database closed")
        val recorder = FakeActivityRepository(failure = error)
        var reported: Throwable? = null
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = { dispatchedAt },
            onFailure = { reported = it },
        )

        val outcome = launcher.launch(PlatformId.Android, target)

        assertEquals(GameLaunchOutcome.Dispatched, outcome)
        assertSame(error, reported)
        assertNull(recorder.recorded.singleOrNull())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `cancelling the caller after dispatch does not lose the accepted event`() = runTest {
        val recorder = FakeActivityRepository(writeDelayMillis = 50)
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = { dispatchedAt },
        )
        val caller = launch(Dispatchers.Unconfined) {
            launcher.launch(PlatformId.Android, target)
        }
        caller.cancelAndJoin()

        // The write ran under NonCancellable, so the event landed despite the cancellation.
        assertEquals(
            listOf(GameIdentity(PlatformId.Android, "com.example.game") to dispatchedAt),
            recorder.recorded,
        )
    }

    @Test
    fun `a failed write is attempted exactly once so a later clear cannot be undone`() = runTest {
        // Regression for the removed best-effort retry: the recorder must make EXACTLY ONE
        // attempt. A deferred/second attempt, even delayed, would re-insert a summary and event
        // after the user cleared that game's history, resurrecting cleared history — and even
        // without a clear it could double-count when the first attempt committed then threw.
        val recorder = FakeActivityRepository(failuresBeforeSuccess = 1)
        val appScope = CoroutineScope(Job() + UnconfinedTestDispatcher(testScheduler))
        val failures = mutableListOf<Throwable>()
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = { dispatchedAt },
            onFailure = { failures += it },
        )

        val outcome = launcher.launch(PlatformId.Android, target)
        advanceUntilIdle()

        assertEquals(GameLaunchOutcome.Dispatched, outcome)
        // Exactly one attempt was made and it failed; nothing is pending that could land later.
        assertEquals(1, recorder.attempts)
        assertEquals(1, failures.size)
        assertTrue(recorder.recorded.isEmpty())
    }

    @Test
    fun `the captured dispatch timestamp is preserved on the single recording attempt`() = runTest {
        val recorder = FakeActivityRepository()
        val clockCalls = mutableListOf<Instant>()
        val launcher = ActivityRecordingGameLauncher(
            delegate = FakeLauncher(GameLaunchOutcome.Dispatched),
            activityRepository = recorder,
            clock = {
                clockCalls += dispatchedAt
                dispatchedAt
            },
        )

        launcher.launch(PlatformId.Android, target)

        assertEquals(listOf(dispatchedAt), clockCalls)
        assertEquals(
            listOf(GameIdentity(PlatformId.Android, "com.example.game") to dispatchedAt),
            recorder.recorded,
        )
    }

    private class FakeLauncher(
        private val outcome: GameLaunchOutcome,
    ) : GameLauncher {
        override suspend fun launch(
            platformId: PlatformId,
            target: GameLaunchTarget,
        ): GameLaunchOutcome = outcome
    }

    private class FakeActivityRepository(
        private val failure: Throwable? = null,
        private val failuresBeforeSuccess: Int = 0,
        private val writeDelayMillis: Long = 0,
    ) : GameActivityRepository {
        val recorded = mutableListOf<Pair<GameIdentity, Instant>>()
        var attempts = 0
        var clearCount = 0
        private var failuresLeft = failuresBeforeSuccess

        override fun observeRecent(limit: Int): Flow<List<GameActivitySummary>> =
            flow { emit(emptyList()) }

        override fun observeVisibleRecent(
            library: List<Game>,
            limit: Int,
        ): Flow<List<GameActivitySummary>> = flow { emit(emptyList()) }

        override fun observeActivity(identity: GameIdentity): Flow<GameActivitySummary?> =
            flow { emit(null) }

        override fun observeLastLaunch(identity: GameIdentity): Flow<Instant?> =
            flow { emit(null) }

        override fun observeLaunchCount(identity: GameIdentity): Flow<Int> =
            flow { emit(0) }

        override fun observeLaunchEvents(
            identity: GameIdentity,
            limit: Int,
        ): Flow<List<GameLaunchEvent>> = flow { emit(emptyList()) }

        override suspend fun recordSuccessfulDispatch(
            identity: GameIdentity,
            dispatchedAt: Instant,
        ) {
            attempts++
            var continuation: CancellableContinuation<Unit>? = null
            if (writeDelayMillis > 0) {
                delay(writeDelayMillis)
            }
            if (failuresLeft > 0) {
                failuresLeft--
                throw IOException("database temporarily unavailable")
            }
            failure?.let { throw it }
            recorded += identity to dispatchedAt
            assertTrue(continuation == null)
        }

        override suspend fun clearGame(identity: GameIdentity) {
            clearCount++
        }

        override suspend fun clearAll() {
            clearCount++
        }
    }
}
