package com.arvex.gaming.navigation

import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import org.junit.Assert.assertEquals
import org.junit.Test

/** Width and height decisions of the adaptive shell, kept pure so they run on the host JVM. */
class ArvexNavigationPresentationTest {

    @Test
    fun width_below_600_dp_is_compact() {
        assertEquals(ArvexWidthClass.Compact, arvexWidthClass(0))
        assertEquals(ArvexWidthClass.Compact, arvexWidthClass(360))
        assertEquals(ArvexWidthClass.Compact, arvexWidthClass(599))
    }

    @Test
    fun medium_class_starts_at_600_dp_and_ends_before_840_dp() {
        assertEquals(600, WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
        assertEquals(ArvexWidthClass.Medium, arvexWidthClass(600))
        assertEquals(ArvexWidthClass.Medium, arvexWidthClass(720))
        assertEquals(ArvexWidthClass.Medium, arvexWidthClass(839))
    }

    @Test
    fun expanded_class_starts_at_840_dp() {
        assertEquals(840, WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
        assertEquals(ArvexWidthClass.Expanded, arvexWidthClass(840))
        assertEquals(ArvexWidthClass.Expanded, arvexWidthClass(1280))
    }

    @Test
    fun compact_width_with_comfortable_height_keeps_the_bottom_bar() {
        assertEquals(
            ArvexNavigationPresentation.BottomBar,
            arvexNavigationPresentation(ArvexWidthClass.Compact, compactHeight = false),
        )
    }

    @Test
    fun compact_height_uses_the_narrow_rail_in_every_width_class() {
        ArvexWidthClass.entries.forEach { widthClass ->
            assertEquals(
                "compact height must use the narrow rail at $widthClass width",
                ArvexNavigationPresentation.CompactRail,
                arvexNavigationPresentation(widthClass, compactHeight = true),
            )
            assertEquals(56.dp, ArvexNavigationPresentation.CompactRail.railWidth)
        }
    }

    @Test
    fun medium_width_with_comfortable_height_uses_the_wide_rail() {
        assertEquals(
            ArvexNavigationPresentation.NavigationRail,
            arvexNavigationPresentation(ArvexWidthClass.Medium, compactHeight = false),
        )
        assertEquals(80.dp, ArvexNavigationPresentation.NavigationRail.railWidth)
    }

    @Test
    fun expanded_width_with_comfortable_height_uses_the_wide_rail() {
        assertEquals(
            ArvexNavigationPresentation.NavigationRail,
            arvexNavigationPresentation(ArvexWidthClass.Expanded, compactHeight = false),
        )
    }

    @Test
    fun the_four_representative_window_configurations_choose_the_expected_navigation() {
        // 408 x 850 dp: compact portrait phone.
        assertEquals(
            ArvexNavigationPresentation.BottomBar,
            arvexNavigationPresentation(arvexWidthClass(408), compactHeight = 850 < 480),
        )
        // 850 x 408 dp: compact-height landscape phone.
        assertEquals(
            ArvexNavigationPresentation.CompactRail,
            arvexNavigationPresentation(arvexWidthClass(850), compactHeight = 408 < 480),
        )
        // 1000 x 600 dp: larger landscape window.
        assertEquals(
            ArvexNavigationPresentation.NavigationRail,
            arvexNavigationPresentation(arvexWidthClass(1000), compactHeight = 600 < 480),
        )
        // 1200 x 800 dp: expanded tablet-like window.
        assertEquals(
            ArvexNavigationPresentation.NavigationRail,
            arvexNavigationPresentation(arvexWidthClass(1200), compactHeight = 800 < 480),
        )
    }

    @Test
    fun the_height_breakpoint_is_the_window_size_class_medium_height() {
        assertEquals(480, WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)
        assertEquals(
            ArvexNavigationPresentation.CompactRail,
            arvexNavigationPresentation(arvexWidthClass(850), compactHeight = 479 < 480),
        )
        assertEquals(
            ArvexNavigationPresentation.NavigationRail,
            arvexNavigationPresentation(arvexWidthClass(850), compactHeight = 480 < 480),
        )
    }

    @Test
    fun the_bottom_bar_has_no_rail_width() {
        assertEquals(0.dp, ArvexNavigationPresentation.BottomBar.railWidth)
    }
}
