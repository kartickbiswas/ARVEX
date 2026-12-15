package com.arvex.gaming.core.domain

import kotlinx.coroutines.CancellationException

/**
 * The result of one request to [GameLaunchCoordinator.launch].
 *
 * [Suppressed] is not a failure: the request was an in-flight duplicate or arrived inside the short
 * window after Android accepted a dispatch. A screen stays silent for it.
 */
sealed interface GameLaunchAttempt {
    data object Suppressed : GameLaunchAttempt
    data class Completed(val outcome: GameLaunchOutcome) : GameLaunchAttempt
}

/**
 * One application-wide gateway for launching games.
 *
 * Game Space used to keep the duplicate guard inside its own ViewModel. Home now launches games
 * too, so two separate guards would let a rapid Home-to-Game-Space switch dispatch the same game
 * twice. This coordinator is created once in [com.arvex.gaming.app.AppContainer] and shared by
 * every screen, so both checks stay in one place:
 *
 * - a request is dropped while another request is still in flight;
 * - a request is dropped for [DUPLICATE_WINDOW_MILLIS] after Android accepted a dispatch.
 *
 * The window is measured with a monotonic clock. [GameLaunchOutcome.Dispatched] is still only a
 * dispatched intent, never proof of gameplay. The coordinator never records history itself; the
 * shared [ActivityRecordingGameLauncher] wrapped into [launcher] does that.
 */
class GameLaunchCoordinator(
    private val launcher: GameLauncher,
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
) {

    private val lock = Any()
    private var inFlight = false
    private var lastDispatchedAtMillis: Long? = null

    /**
     * Requests one launch, or reports that it is a duplicate.
     *
     * A thrown launcher error becomes [GameLaunchOutcome.Failed], so a screen never needs a
     * try/catch around it. Cancellation is rethrown and always releases the in-flight slot.
     */
    suspend fun launch(
        platformId: PlatformId,
        target: GameLaunchTarget,
    ): GameLaunchAttempt {
        synchronized(lock) {
            if (inFlight) return GameLaunchAttempt.Suppressed
            val last = lastDispatchedAtMillis
            if (last != null && clock() - last < DUPLICATE_WINDOW_MILLIS) {
                return GameLaunchAttempt.Suppressed
            }
            inFlight = true
        }

        var outcome: GameLaunchOutcome = GameLaunchOutcome.Failed
        try {
            outcome = try {
                launcher.launch(platformId, target)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                GameLaunchOutcome.Failed
            }
        } finally {
            synchronized(lock) {
                if (outcome == GameLaunchOutcome.Dispatched) {
                    lastDispatchedAtMillis = clock()
                }
                inFlight = false
            }
        }
        return GameLaunchAttempt.Completed(outcome)
    }

    companion object {
        /** Window after a dispatched launch in which another request is ignored. */
        const val DUPLICATE_WINDOW_MILLIS: Long = 1_000L
    }
}
