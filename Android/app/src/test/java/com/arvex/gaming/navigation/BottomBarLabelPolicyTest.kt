package com.arvex.gaming.navigation

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The label policy of the compact bottom bar.
 *
 * Labels are drawn only when the widest measured label fits on one line inside one item, with
 * the item's horizontal padding kept clear. Anything wider switches the whole bar to the aligned
 * icon-only presentation instead of wrapping a word across lines.
 */
class BottomBarLabelPolicyTest {

    @Test
    fun `labels stay when the widest label fits inside one item`() {
        assertTrue(bottomBarShowsLabels(itemWidth = 80.dp, widestLabelWidth = 40.dp))
        assertTrue(bottomBarShowsLabels(itemWidth = 80.dp, widestLabelWidth = 76.dp))
    }

    @Test
    fun `labels hide when the widest label would not fit on one line`() {
        assertFalse(bottomBarShowsLabels(itemWidth = 80.dp, widestLabelWidth = 77.dp))
        assertFalse(bottomBarShowsLabels(itemWidth = 80.dp, widestLabelWidth = 120.dp))
    }

    @Test
    fun `the largest font on a phone width hides the labels`() {
        // 408 dp window / 5 items at the padding the item applies on each side.
        assertFalse(bottomBarShowsLabels(itemWidth = 81.dp, widestLabelWidth = 80.dp))
        assertTrue(bottomBarShowsLabels(itemWidth = 81.dp, widestLabelWidth = 70.dp))
    }
}
