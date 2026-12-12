package com.arvex.gaming.core.data.game

import com.arvex.gaming.core.model.GameCategory

/**
 * Plain snapshot of one resolved launcher activity.
 *
 * Android values are copied into this holder immediately, so the mapping step below needs no
 * `PackageManager`, `ResolveInfo` or `ApplicationInfo`. That keeps the mapping pure and testable on
 * the host JVM.
 *
 * @param label the localized label, or `null` when the label could not be read.
 */
internal data class LauncherAppSnapshot(
    val packageName: String,
    val activityName: String,
    val label: String?,
    val category: GameCategory,
    val applicationEnabled: Boolean,
    val activityEnabled: Boolean,
)
