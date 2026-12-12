package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import com.arvex.gaming.core.model.UserOverrideState

/** Result of classifying one launchable package. */
sealed interface GameClassification {
    /** The package is a game, for the given [source]. */
    data class Game(val source: GameClassificationSource) : GameClassification

    /** The package is not part of the ARVEX game library. */
    data object NotAGame : GameClassification
}

/**
 * Pure, deterministic game classifier.
 *
 * It reads no Context, PackageManager, file, network, database or preference. Discovery supplies
 * the Android facts; persistence supplies the user decisions; this object only decides.
 *
 * Precedence, highest first:
 * 1. **User hidden** — never a game, even when Android or the allowlist says otherwise.
 * 2. **User added** — a game when it has a launcher activity, even with no category or allowlist
 *    entry. A package that cannot be launched is not added.
 * 3. **Android `CATEGORY_GAME`** — high-confidence automatic signal.
 * 4. **Curated allowlist** — fallback for verified games that omit the category.
 * 5. Anything else is not classified as a game.
 *
 * An undefined or unknown category is never enough on its own.
 */
object GameClassifier {

    fun classify(
        packageName: PackageName,
        category: GameCategory,
        overrides: UserGameOverrides = UserGameOverrides(),
        allowlist: GameAllowlist = GameAllowlist.Empty,
        hasLauncherActivity: Boolean = true,
    ): GameClassification = when {
        overrides.effective == UserOverrideState.HIDDEN ->
            GameClassification.NotAGame

        overrides.effective == UserOverrideState.ADDED && hasLauncherActivity ->
            GameClassification.Game(GameClassificationSource.USER_ADDED)

        category == GameCategory.GAME ->
            GameClassification.Game(GameClassificationSource.ANDROID_CATEGORY)

        allowlist.contains(packageName) ->
            GameClassification.Game(GameClassificationSource.CURATED_ALLOWLIST)

        else -> GameClassification.NotAGame
    }
}
