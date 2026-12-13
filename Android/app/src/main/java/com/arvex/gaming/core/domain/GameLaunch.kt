package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.GameLaunchComponent
import com.arvex.gaming.core.model.PackageName

/**
 * What happened when ARVEX asked Android to open a game.
 *
 * The outcome is a value, not an exception, so a screen can show an honest message without
 * catching Android errors itself. [Dispatched] means only that Android accepted the launch request:
 * it is never proof that the game started, drew a frame or stayed in the foreground.
 */
sealed interface GameLaunchOutcome {

    /** Android accepted the request. Gameplay is not confirmed. */
    data object Dispatched : GameLaunchOutcome

    /** No launcher is registered for the selected platform. Never a fake success. */
    data object UnsupportedPlatform : GameLaunchOutcome

    /** The package is not installed (it may have been removed after the last scan). */
    data object NotInstalled : GameLaunchOutcome

    /** The application exists but is disabled for this user. */
    data object Disabled : GameLaunchOutcome

    /** The package has no launchable activity that Android can resolve right now. */
    data object LaunchTargetMissing : GameLaunchOutcome

    /** Android refused the launch, for example because of a package or user restriction. */
    data object SecurityRestricted : GameLaunchOutcome

    /** The resolved activity no longer exists. */
    data object ActivityNotFound : GameLaunchOutcome

    /** Any other recoverable failure while starting the activity. */
    data object Failed : GameLaunchOutcome
}

/**
 * One launch request, expressed without Android types.
 *
 * [activityName] is the last known launcher activity. A launcher may ignore it and resolve the
 * target again, because a game update can move its launcher entry.
 *
 * [gameId] is the stable identity used for activity history. It defaults to the Android package
 * name; a future Portal launcher supplies its own store or library id so two platforms never share
 * a record.
 */
data class GameLaunchTarget(
    val packageName: PackageName,
    val activityName: String? = null,
    val gameId: String = packageName.value,
) {
    init {
        require(gameId.isNotBlank()) { "Launch target game id must not be blank." }
    }

    companion object {
        /** Builds a target from a library game, which may carry no launcher component. */
        fun from(packageName: PackageName, component: GameLaunchComponent?): GameLaunchTarget =
            GameLaunchTarget(packageName = packageName, activityName = component?.activityName)
    }
}

/**
 * Starts games of exactly one platform.
 *
 * A future Portal integration implements this interface in its own data package and registers it
 * with `DefaultGameLauncher`; Game Space depends only on this contract and never on provider code.
 */
interface PlatformGameLauncher {

    /** The platform this launcher serves. */
    val platformId: PlatformId

    /** Requests one launch. Implementations return an outcome and never throw for user errors. */
    suspend fun launch(target: GameLaunchTarget): GameLaunchOutcome
}

/** Routes a launch request to the launcher of the requested platform. */
interface GameLauncher {

    /** Launches [target] on [platformId], or reports why it cannot. */
    suspend fun launch(platformId: PlatformId, target: GameLaunchTarget): GameLaunchOutcome
}

/**
 * Default routing between platform launchers.
 *
 * Only registered platforms can launch. An unregistered platform returns
 * [GameLaunchOutcome.UnsupportedPlatform], so the UI never pretends a feature exists.
 * Registering a launcher later (for example a configured Portal integration) needs no change here.
 */
class DefaultGameLauncher(
    launchers: List<PlatformGameLauncher>,
) : GameLauncher {

    private val byPlatform: Map<PlatformId, PlatformGameLauncher> =
        launchers.associateBy { it.platformId }

    override suspend fun launch(
        platformId: PlatformId,
        target: GameLaunchTarget,
    ): GameLaunchOutcome =
        byPlatform[platformId]?.launch(target) ?: GameLaunchOutcome.UnsupportedPlatform
}
