package com.arvex.gaming.feature.gamespace

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arvex.gaming.core.model.Game
import com.arvex.gaming.core.model.GameAvailability
import com.arvex.gaming.core.model.GameCategory
import com.arvex.gaming.core.model.GameClassificationSource
import com.arvex.gaming.core.model.PackageName
import com.arvex.gaming.core.model.UserOverrideState
import com.arvex.gaming.ui.theme.ARVEXTheme
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Controlled capture of the launch-failure feedback.
 *
 * The state is supplied directly, so the failure is deterministic and the device keeps its real
 * games. The image stays in the app's cache and is pulled for review; it is never part of the app.
 */
@RunWith(AndroidJUnit4::class)
class GameSpaceLaunchFeedbackScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun launch_failure_feedback_is_rendered_and_captured() {
        val amongUs = Game(
            packageName = PackageName("com.innersloth.spacemafia"),
            displayName = "Among Us",
            launchComponent = null,
            category = GameCategory.GAME,
            classificationSource = GameClassificationSource.ANDROID_CATEGORY,
            userOverride = UserOverrideState.NONE,
            availability = GameAvailability.AVAILABLE,
        )

        composeRule.setContent {
            ARVEXTheme {
                Box(modifier = Modifier.width(360.dp).height(900.dp)) {
                    GameSpaceScreen(
                        state = GameSpaceUiState(
                            phase = GameSpacePhase.Content,
                            games = listOf(amongUs),
                            discoveredCount = 1,
                            message = GameSpaceMessage(
                                kind = GameSpaceMessageKind.LaunchNotInstalled,
                                gameName = amongUs.displayName,
                            ),
                        ),
                        onQueryChange = {},
                        onClearQuery = {},
                        onSortOrderChange = {},
                        onFilterChange = {},
                        onFavoritesOnlyChange = {},
                        onPlatformSelect = {},
                        onRefresh = {},
                        onOpenAddGames = {},
                        onDismissMessage = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Among Us is not installed on this phone.").assertExists()

        val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
        val target = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "gamespace-launch-failure.png",
        )
        FileOutputStream(target).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }

        assertTrue("screenshot was not written", target.length() > 0L)
    }
}
