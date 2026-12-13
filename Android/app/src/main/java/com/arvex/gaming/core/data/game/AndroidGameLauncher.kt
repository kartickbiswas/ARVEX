package com.arvex.gaming.core.data.game

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageManager.NameNotFoundException
import androidx.core.net.toUri
import com.arvex.gaming.core.domain.GameLaunchOutcome
import com.arvex.gaming.core.domain.GameLaunchTarget
import com.arvex.gaming.core.domain.PlatformGameLauncher
import com.arvex.gaming.core.domain.PlatformId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Launches installed Android games through the platform launcher APIs.
 *
 * **Live checks, not cached data.** Every request reads the package again, because the library scan
 * can be minutes old: the app may be uninstalled, disabled, or have changed its launcher activity.
 * A stale [GameLaunchTarget.activityName] is treated as a hint only.
 *
 * **Honest result.** [GameLaunchOutcome.Dispatched] means `startActivity` accepted the intent. It
 * does not prove that the game ran. No launch history or playtime is recorded.
 *
 * No permission is used and no other platform is implemented. The application context starts the
 * activity with `FLAG_ACTIVITY_NEW_TASK`, so the request does not need an Activity reference.
 */
class AndroidGameLauncher(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PlatformGameLauncher {

    override val platformId: PlatformId = PlatformId.Android

    override suspend fun launch(target: GameLaunchTarget): GameLaunchOutcome =
        withContext(dispatcher) {
            val packageName = target.packageName.value
            val packageManager = context.packageManager

            val applicationInfo = try {
                packageManager.getApplicationInfo(packageName, 0)
            } catch (missing: NameNotFoundException) {
                return@withContext GameLaunchOutcome.NotInstalled
            }

            if (!applicationInfo.enabled) return@withContext GameLaunchOutcome.Disabled

            val intent = resolveIntent(packageManager, packageName, target.activityName)
                ?: return@withContext GameLaunchOutcome.LaunchTargetMissing

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            try {
                context.startActivity(intent)
            } catch (restricted: SecurityException) {
                return@withContext GameLaunchOutcome.SecurityRestricted
            } catch (missingActivity: ActivityNotFoundException) {
                return@withContext GameLaunchOutcome.ActivityNotFound
            } catch (recoverable: RuntimeException) {
                return@withContext GameLaunchOutcome.Failed
            }

            GameLaunchOutcome.Dispatched
        }

    /**
     * The explicit launcher activity when it still resolves, otherwise the package's current launch
     * intent. `null` means Android offers no way to open this package.
     */
    private fun resolveIntent(
        packageManager: PackageManager,
        packageName: String,
        activityName: String?,
    ): Intent? {
        if (activityName != null) {
            val explicit = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(packageName, activityName)
            }
            if (explicit.resolveActivity(packageManager) != null) return explicit
        }
        return packageManager.getLaunchIntentForPackage(packageName)
    }
}

/**
 * Android intents for the management actions that leave ARVEX.
 *
 * They live here, not in the domain, so the pure contracts stay framework-free. Building an intent
 * starts nothing: the caller launches it from an Activity so Android owns the confirmation.
 */
object GameManagementIntents {

    /** Opens the system application details page for [packageName]. */
    fun appDetails(packageName: String): Intent =
        Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = "package:$packageName".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /**
     * Opens the system uninstall confirmation.
     *
     * `EXTRA_RETURN_RESULT` asks Android to report whether the user confirmed. The app never
     * uninstalls silently. `REQUEST_DELETE_PACKAGES` is declared because the package installer
     * otherwise closes its confirmation immediately: it is a normal install-time permission, not a
     * runtime prompt, and it does not allow a silent delete.
     */
    fun uninstall(packageName: String): Intent =
        Intent(Intent.ACTION_DELETE).apply {
            data = "package:$packageName".toUri()
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
        }
}
