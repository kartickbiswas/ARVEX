package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameLaunchComponent
import com.arvex.gaming.core.model.PackageName

/*
 * Launcher rules shared by the game library mapper and the add-game candidate list.
 *
 * Both read the same query, so they must also agree on which activity represents a package, what a
 * package is called when its label is unusable, and what its availability means. Keeping the rules
 * here means the two features can never drift apart.
 */

/**
 * Ordering that picks one representative activity per package:
 * 1. prefer an enabled activity (`applicationEnabled` and `activityEnabled`),
 * 2. then the lexicographically smallest fully qualified activity class name.
 *
 * Input order is irrelevant, so the choice is deterministic.
 */
internal val launcherActivityPreference: Comparator<LauncherAppSnapshot> =
    compareBy<LauncherAppSnapshot> { !it.applicationEnabled || !it.activityEnabled }
        .thenBy { it.activityName }

/**
 * A blank or whitespace activity name cannot be launched, and [GameLaunchComponent] would reject
 * it. Returning `null` records the missing target instead of failing the whole scan.
 */
internal fun LauncherAppSnapshot.launchComponentOrNull(
    packageName: PackageName,
): GameLaunchComponent? {
    if (activityName.isBlank() || activityName.any(Char::isWhitespace)) return null
    return GameLaunchComponent(packageName = packageName, activityName = activityName)
}

/**
 * Availability of the chosen launcher activity.
 *
 * A disabled app or activity is reported as [GameAvailability.DISABLED], which is honest: the app
 * is installed but cannot be launched. A component that cannot be represented is
 * [GameAvailability.LAUNCH_TARGET_MISSING].
 */
internal fun LauncherAppSnapshot.availability(packageName: PackageName): GameAvailability = when {
    !applicationEnabled || !activityEnabled -> GameAvailability.DISABLED
    launchComponentOrNull(packageName) == null -> GameAvailability.LAUNCH_TARGET_MISSING
    else -> GameAvailability.AVAILABLE
}

/**
 * Whether this app can be offered as an add-game candidate: it must have a launch target the user
 * could actually open. An app without one cannot become a game.
 */
internal fun LauncherAppSnapshot.hasUsableLaunchTarget(packageName: PackageName): Boolean =
    applicationEnabled && launchComponentOrNull(packageName) != null

/** Localized label, trimmed; falls back to the last package segment when it is missing. */
internal fun gameDisplayName(label: String?, packageName: PackageName): String {
    val trimmed = label?.trim().orEmpty()
    return trimmed.ifEmpty { packageName.value.substringAfterLast('.') }
}

/** [PackageName] of this snapshot, or `null` when Android reports an invalid identifier. */
internal fun LauncherAppSnapshot.packageNameOrNull(): PackageName? = safePackageNameOrNull(packageName)

/** `PackageName(raw)`, or `null` instead of an exception for unusable metadata. */
internal fun safePackageNameOrNull(raw: String): PackageName? = try {
    PackageName(raw)
} catch (exception: IllegalArgumentException) {
    null
}
