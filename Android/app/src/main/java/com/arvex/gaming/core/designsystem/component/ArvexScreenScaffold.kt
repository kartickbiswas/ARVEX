package com.arvex.gaming.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arvex.gaming.R
import com.arvex.gaming.ui.theme.ARVEXTheme
import com.arvex.gaming.ui.theme.ArvexColors
import com.arvex.gaming.ui.theme.ArvexSpacing

/**
 * Standard container for an ARVEX screen.
 *
 * It paints the approved background, applies the screen horizontal padding of the current window
 * size class, and stacks sections with the approved section gap. It does not create a `Scaffold`:
 * the application shell already owns the one scaffold, the navigation and the navigation insets.
 *
 * Insets are off by default, because the shell already applies them; a screen shown outside the
 * shell can pass [windowInsets] to add them exactly once.
 *
 * @param horizontalPadding screen padding for the current width class: 16 dp compact, 24 dp
 *   medium, 32 dp expanded (`ArvexSpacing.screenCompact` … `screenExpanded`).
 * @param scrollable scrolls vertically when the content is taller than the window.
 * @param windowInsets insets to add around the content; empty by default to avoid double insets.
 */
@Composable
fun ArvexScreenScaffold(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = ArvexSpacing.screenCompact,
    scrollable: Boolean = true,
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArvexColors.background)
            .windowInsetsPadding(windowInsets),
    ) {
        val columnModifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding)

        if (scrollable) {
            Column(
                modifier = columnModifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraLarge),
                content = content,
            )
        } else {
            Column(
                modifier = columnModifier,
                verticalArrangement = Arrangement.spacedBy(ArvexSpacing.extraLarge),
                content = content,
            )
        }
    }
}

@Preview(name = "Scaffold compact", widthDp = 360, heightDp = 640)
@Composable
private fun ArvexScreenScaffoldPreview() {
    ARVEXTheme {
        ArvexScreenScaffold {
            ArvexSectionHeader(title = stringResource(R.string.preview_section_discover))
            ArvexSectionHeader(
                title = stringResource(R.string.preview_section_suggested),
                supportingText = stringResource(R.string.preview_section_supporting),
            )
        }
    }
}
