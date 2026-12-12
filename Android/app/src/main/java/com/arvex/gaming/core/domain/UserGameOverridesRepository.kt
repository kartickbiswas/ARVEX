package com.arvex.gaming.core.domain

import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserGameOverrides
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the user's add/hide decisions.
 *
 * The repository stores decisions only. It never classifies: [GameClassifier] remains the single
 * source of precedence. It also never checks whether a package is installed; a saved decision stays
 * valid until the user removes it, so a reinstall keeps the user's choice.
 *
 * The flow value maps each package with at least one decision to its raw flags. A package can be in
 * both sets after a manual edit or an import; [UserGameOverrides.effective] resolves that to
 * `HIDDEN`, and the classifier applies the same rule.
 */
interface UserGameOverridesRepository {

    /** Current decisions, keyed by package. Emits again after every successful write. */
    val overrides: Flow<Map<PackageName, UserGameOverrides>>

    /** Marks [packageName] as added and removes any hidden decision for it. */
    suspend fun add(packageName: PackageName)

    /** Marks [packageName] as hidden and removes any added decision for it. */
    suspend fun hide(packageName: PackageName)

    /** Removes every decision for [packageName], restoring automatic classification. */
    suspend fun remove(packageName: PackageName)

    /** Removes all decisions at once. */
    suspend fun clear()
}
