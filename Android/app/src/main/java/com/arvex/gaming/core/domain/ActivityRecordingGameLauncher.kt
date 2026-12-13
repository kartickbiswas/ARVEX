package com.arvex.gaming.core.domain

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Records activity for every accepted launch, without changing the launch contract.
 *
 * It wraps [delegate] instead of living in the Game Space ViewModel, so Game Space, Home, Portal
 * and any future launch entry point share the same tracking. Only
 * [GameLaunchOutcome.Dispatched] is recorded: failures, unsupported platforms and rejected requests
 * are not activity.
 *
 * One accepted dispatch records one event because a dispatch returns once. The ViewModel's
 * duplicate guard acts before the launcher is called, so a rejected duplicate never reaches this
 * class.
 *
 * A persistence failure is reported through [onFailure] and never changes the launch result: a
 * successfully dispatched game must not look failed because history could not be written.
 *
 * The write itself runs under [NonCancellable] once the dispatch is accepted: a navigation or
 * ViewModel cancellation right after Android accepts the intent must not discard an accepted
 * event. The caller still receives [GameLaunchOutcome.Dispatched] only after the attempt, so the
 * extra wait is one local database write (milliseconds). If the process dies between the dispatch
 * and this write, the event is lost; no local mechanism can record a launch in a dead process.
 *
 * There is deliberately **no retry** of a failed write. The Room write is one transaction, but an
 * exception thrown after that transaction commits (or a racing clear) cannot be told apart from a
 * genuine failure by the caller alone. Retrying the same accepted dispatch would then either
 * duplicate the event and double-count the launch, or restore history the user has just cleared.
 * [dispatchedAt] is captured exactly once, so the single attempt always carries the original
 * dispatch time; a lost event is reported through [onFailure] instead of being guessed at.
 *
 * @param clock injectable wall clock for event timestamps; distinct from the monotonic duplicate
 *   clock in the ViewModel.
 * @param onFailure called when history could not be written. The application container logs it.
 */
class ActivityRecordingGameLauncher(
    private val delegate: GameLauncher,
    private val activityRepository: GameActivityRepository,
    private val clock: () -> Instant = Instant::now,
    private val onFailure: (Throwable) -> Unit = {},
) : GameLauncher {

    override suspend fun launch(
        platformId: PlatformId,
        target: GameLaunchTarget,
    ): GameLaunchOutcome {
        val outcome = delegate.launch(platformId, target)
        if (outcome != GameLaunchOutcome.Dispatched) return outcome

        val identity = GameIdentity(platformId, target.gameId)
        val dispatchedAt = clock()
        // The dispatch is already accepted by Android. Persist it even if the caller is cancelled
        // in the same moment (navigation, ViewModel cleared): NonCancellable protects exactly
        // this one write, and CancellationException is rethrown to the caller afterwards.
        // Exactly one attempt, with the one captured timestamp. No retry: a later attempt could
        // not distinguish "write never committed" from "write committed, then failed", could
        // duplicate the event/count, and could resurrect history cleared in the meantime. See class
        // doc. The delay is bounded to this single local transaction.
        withContext(NonCancellable) {
            try {
                activityRepository.recordSuccessfulDispatch(
                    identity = identity,
                    dispatchedAt = dispatchedAt,
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                // A tracking failure must not be silent and must not turn success into failure.
                onFailure(error)
            }
        }
        return outcome
    }
}
