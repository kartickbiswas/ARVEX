package com.arvex.gaming.feature.home

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The adaptive column policy for the Home performance overview.
 *
 * These cases pin the behaviour that the Compose tests observe on screen: two compact columns in
 * portrait, four cards in one landscape row when there is room, and fewer columns as the system
 * font grows or the window narrows.
 */
class HomeLayoutTest {

    @Test
    fun `phone portrait uses two compact columns`() {
        assertEquals(2, homePerformanceColumns(width = 360.dp, fontScale = 1f))
        assertEquals(2, homePerformanceColumns(width = 411.dp, fontScale = 1f))
    }

    @Test
    fun `larger portrait fonts keep two columns up to the limit then use one`() {
        assertEquals(2, homePerformanceColumns(width = 360.dp, fontScale = 1.5f))
        assertEquals(1, homePerformanceColumns(width = 360.dp, fontScale = 1.6f))
        assertEquals(1, homePerformanceColumns(width = 360.dp, fontScale = 2f))
    }

    @Test
    fun `phone landscape fits four cards in one row at normal type`() {
        assertEquals(4, homePerformanceColumns(width = 640.dp, fontScale = 1f))
        assertEquals(2, homePerformanceColumns(width = 640.dp, fontScale = 1.5f))
        assertEquals(2, homePerformanceColumns(width = 640.dp, fontScale = 2f))
    }

    @Test
    fun `tablet landscape keeps four columns slightly further into larger type`() {
        assertEquals(4, homePerformanceColumns(width = 900.dp, fontScale = 1.3f))
        assertEquals(2, homePerformanceColumns(width = 900.dp, fontScale = 1.4f))
        assertEquals(2, homePerformanceColumns(width = 900.dp, fontScale = 2f))
    }

    @Test
    fun `very narrow windows fall back to one column`() {
        assertEquals(1, homePerformanceColumns(width = 320.dp, fontScale = 1f))
        assertEquals(1, homePerformanceColumns(width = 280.dp, fontScale = 1f))
    }

    @Test
    fun `a landscape banner is a strip and a portrait banner grows with the font`() {
        assertEquals(122.dp, homeBannerHeight(compactHeight = true, fontScale = 1f))
        assertEquals(148.dp, homeBannerHeight(compactHeight = true, fontScale = 2f))
        assertEquals(184.dp, homeBannerHeight(compactHeight = false, fontScale = 1f))
        assertEquals(236.dp, homeBannerHeight(compactHeight = false, fontScale = 2f))
    }

    @Test
    fun `a landscape banner never outgrows its strip even at the largest font`() {
        assertTrue(homeBannerHeight(compactHeight = true, fontScale = 4f) <= 148.dp)
        assertTrue(homeBannerHeight(compactHeight = false, fontScale = 4f) <= 240.dp)
    }

    @Test
    fun `the two game rows pair up from the medium width class`() {
        assertFalse(homeUsesSideBySideRows(width = 407.dp))
        assertFalse(homeUsesSideBySideRows(width = 599.dp))
        assertTrue(homeUsesSideBySideRows(width = 600.dp))
        assertTrue(homeUsesSideBySideRows(width = 960.dp))
    }

    @Test
    fun `a compact height window tightens the section gap`() {
        assertEquals(16.dp, homeSectionSpacing(compactHeight = true))
        assertEquals(24.dp, homeSectionSpacing(compactHeight = false))
    }
}
