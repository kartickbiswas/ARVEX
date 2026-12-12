package com.arvex.gaming.core.model

/**
 * Android package name, validated once at construction.
 *
 * The domain never carries Android framework types. A validated value class gives the classifier
 * one canonical, comparable identifier and rejects malformed input before it reaches a comparison.
 *
 * Validation follows the Android package rule: at least two dot-separated segments, each starting
 * with an ASCII letter and continuing with letters, digits or underscores.
 */
@JvmInline
value class PackageName(val value: String) {
    init {
        require(isValid(value)) { "Invalid Android package name: $value" }
    }

    override fun toString(): String = value

    companion object {
        private val SEGMENT = Regex("[A-Za-z][A-Za-z0-9_]*")
        private const val MAX_LENGTH = 255

        /** Returns `true` when [value] is a well-formed Android package name. */
        fun isValid(value: String): Boolean {
            if (value.length !in 1..MAX_LENGTH) return false
            val segments = value.split('.')
            return segments.size >= 2 && segments.all(SEGMENT::matches)
        }
    }
}

/**
 * Android's declared application category, without the framework constant.
 *
 * [UNDEFINED] means the app declares no category. It is the common case and never a game signal on
 * its own.
 */
enum class GameCategory {
    GAME,
    AUDIO,
    VIDEO,
    IMAGE,
    SOCIAL,
    NEWS,
    MAPS,
    PRODUCTIVITY,
    ACCESSIBILITY,
    UNDEFINED,
}

/**
 * Whether the app can be launched right now.
 *
 * Discovery supplies this state. The classifier only needs "is there a launcher activity"; the
 * remaining states explain why a known game cannot be started.
 */
enum class GameAvailability {
    AVAILABLE,
    DISABLED,
    LAUNCH_TARGET_MISSING,
}

/** Why an app is treated as a game. */
enum class GameClassificationSource {
    ANDROID_CATEGORY,
    CURATED_ALLOWLIST,
    USER_ADDED,
}

/** The user's effective decision about one package. */
enum class UserOverrideState {
    NONE,
    ADDED,
    HIDDEN,
}

/**
 * Raw user decisions, stored independently so that the two sets can conflict.
 *
 * Persistence keeps two sets of packages: added and hidden. A package can appear in both after an
 * import or a mistake, so conflict resolution belongs here and is tested.
 *
 * [effective] defines the single precedence rule: **hidden always wins**.
 */
data class UserGameOverrides(
    val added: Boolean = false,
    val hidden: Boolean = false,
) {
    val effective: UserOverrideState
        get() = when {
            hidden -> UserOverrideState.HIDDEN
            added -> UserOverrideState.ADDED
            else -> UserOverrideState.NONE
        }
}

/**
 * The launcher target of an installed game.
 *
 * Both values are plain strings, so the model stays usable without Android. Discovery resolves the
 * component; launching is a later, data-layer concern.
 */
data class GameLaunchComponent(
    val packageName: PackageName,
    val activityName: String,
) {
    init {
        require(activityName.isNotBlank()) { "Launcher activity name must not be blank" }
        require(activityName.none(Char::isWhitespace)) {
            "Launcher activity name must not contain whitespace"
        }
    }

    override fun toString(): String = "$packageName/$activityName"
}

/**
 * One game in the ARVEX library, as the domain understands it.
 *
 * It carries no Android object and no UI state. Artwork, icons, persistence and launching stay
 * outside the model.
 *
 * @param launchComponent `null` when the app has no launcher activity; such an app cannot be
 *   launched, but the model still describes it honestly.
 * @param userOverride the user's effective decision; [UserOverrideState.HIDDEN] entries must be
 *   filtered out before they reach the UI.
 */
data class Game(
    val packageName: PackageName,
    val displayName: String,
    val launchComponent: GameLaunchComponent?,
    val category: GameCategory,
    val classificationSource: GameClassificationSource,
    val userOverride: UserOverrideState,
    val availability: GameAvailability,
) {
    init {
        require(displayName.isNotBlank()) { "Game display name must not be blank" }
        require(launchComponent == null || launchComponent.packageName == packageName) {
            "Launch component must belong to $packageName"
        }
    }
}
