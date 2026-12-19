package com.arvex.gaming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.arvex.gaming.app.ArvexApplication
import com.arvex.gaming.app.LocalAppContainer
import com.arvex.gaming.core.domain.OnboardingCompletion
import com.arvex.gaming.core.domain.shouldCompleteOnboardingImmediately
import com.arvex.gaming.feature.onboarding.OnboardingRoute
import com.arvex.gaming.navigation.ArvexAdaptiveNavigation
import com.arvex.gaming.navigation.ArvexWidthClass
import com.arvex.gaming.navigation.currentArvexCompactHeight
import com.arvex.gaming.navigation.currentArvexWidthClass
import com.arvex.gaming.app.AppContainer
import com.arvex.gaming.ui.theme.ARVEXTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            // The app is dark-only, so the system bars always need light icons. The default
            // SystemBarStyle.auto would switch to dark icons whenever the system theme is light.
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        container = (application as ArvexApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                ARVEXTheme {
                    ArvexRoot()
                }
            }
        }
    }

    /**
     * Refreshes live permission and special-access state when the app resumes, so a change made
     * in Android Settings or outside ARVEX is reflected. It runs off the main thread in the
     * application scope and coalesces with onboarding's own refresh; it never blocks startup and
     * launches no Settings screen or request.
     */
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            container.permissionManager.refreshOnResume()
        }
    }
}

/**
 * Decides the first screen before the adaptive shell exists.
 *
 * A completed flag (or an upgrader with existing local data, who is completed on the spot) enters
 * the normal shell at Home. A fresh install sees onboarding instead, outside the shell and with no
 * bottom bar. The shell's single NavController is created only below this gate, so completing
 * onboarding pops nothing: it simply replaces the first composition with Home.
 *
 * The existing-data check reads favorites, add/hide overrides and launch history once. A read
 * failure is treated as "no existing data", so an upgrader is shown onboarding rather than being
 * silently marked complete by a broken read.
 */
@Composable
fun ArvexRoot(
    modifier: Modifier = Modifier,
    widthClass: ArvexWidthClass = currentArvexWidthClass(),
    compactHeight: Boolean = currentArvexCompactHeight(),
) {
    val container = LocalAppContainer.current
    val completion by container.onboarding.observeCompletion()
        .collectAsStateWithLifecycle(initialValue = OnboardingCompletion(false, null))

    var decided: OnboardingCompletion? by remember { mutableStateOf(null) }
    LaunchedEffect(Unit) {
        // Read the flag itself, not the collected state: the initial value is also "not
        // completed", so deciding from it races the first real emission.
        val current = runCatching { container.onboarding.observeCompletion().first() }
            .getOrDefault(OnboardingCompletion(false, null))
        if (current.completed) {
            decided = current
        } else {
            val hasExisting = runCatching {
                val favorites = container.gameFavorites.favorites.first()
                val overrides = container.userGameOverrides.overrides.first()
                val recent = container.gameActivity.observeRecent(1).first()
                favorites.isNotEmpty() || overrides.isNotEmpty() || recent.isNotEmpty()
            }.getOrDefault(false)
            if (shouldCompleteOnboardingImmediately(current, hasExisting)) {
                runCatching {
                    container.onboarding.markCompleted(System.currentTimeMillis())
                }.onSuccess {
                    decided = OnboardingCompletion(true, System.currentTimeMillis())
                }.onFailure {
                    decided = current
                }
            } else {
                decided = current
            }
        }
    }

    val showOnboarding = decided?.completed == false
    if (decided != null && showOnboarding) {
        OnboardingRoute(onCompleted = { decided = OnboardingCompletion(true, null) })
    } else if (decided != null) {
        val navController = rememberNavController()
        ArvexAdaptiveNavigation(
            navController = navController,
            modifier = modifier,
            widthClass = widthClass,
            compactHeight = compactHeight,
        )
    }
    // While decided is null the first read is in flight; showing nothing avoids a Home flash
    // followed by onboarding on a fresh install.
}

@Preview(showBackground = true)
@Composable
fun ArvexRootPreview() {
    ARVEXTheme {
        ArvexRoot()
    }
}
