package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ArvexColors

/**
 * Test tag of the fallback artwork, so a test can prove that a missing image shows the approved
 * glyph instead of an empty box.
 */
internal const val ArvexFallbackArtworkTestTag: String = "arvex.fallback_artwork"

/**
 * The approved fallback for missing game artwork: the generic gamepad glyph on the surface, no
 * visible name and no nested card (Design System §7).
 *
 * It is decorative: the owning tile or card carries the game name for accessibility services.
 */
@Composable
internal fun ArvexFallbackArtwork(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag(ArvexFallbackArtworkTestTag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.arvex_nav_gamepad),
            contentDescription = null,
            tint = ArvexColors.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
    }
}
