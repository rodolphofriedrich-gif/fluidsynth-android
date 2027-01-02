package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class MixerGridLayoutPolicyTest {
    @Test public void wideTabletLandscapeUsesEightColumnsAndFlexibleHeight() {
        assertEquals(8, MixerGridLayoutPolicy.columnCount(true, 1000));
        assertEquals(8, MixerGridLayoutPolicy.columnCount(true, 1280));
        assertTrue(MixerGridLayoutPolicy.fillsAvailableHeight(true, 1280));
        assertEquals(0, MixerGridLayoutPolicy.minimumStripHeightDp(true, 1280));
        assertEquals(0, MixerGridLayoutPolicy.minimumFaderHeightDp(true, 1280));
    }

    @Test public void mediumLandscapeUsesFourColumnsAndScrollableRows() {
        assertEquals(4, MixerGridLayoutPolicy.columnCount(true, 600));
        assertEquals(4, MixerGridLayoutPolicy.columnCount(true, 999));
        assertFalse(MixerGridLayoutPolicy.fillsAvailableHeight(true, 999));
    }

    @Test public void portraitUsesTwoColumnsOnTabletAndOneOnNarrowPhones() {
        assertEquals(2, MixerGridLayoutPolicy.columnCount(false, 600));
        assertEquals(2, MixerGridLayoutPolicy.columnCount(false, 900));
        assertEquals(1, MixerGridLayoutPolicy.columnCount(false, 599));
        assertEquals(1, MixerGridLayoutPolicy.columnCount(false, 390));
    }

    @Test public void compactLayoutsKeepComfortableStripAndFaderHeights() {
        assertEquals(360, MixerGridLayoutPolicy.minimumStripHeightDp(false, 800));
        assertEquals(120, MixerGridLayoutPolicy.minimumFaderHeightDp(false, 800));
        assertEquals(360, MixerGridLayoutPolicy.minimumStripHeightDp(true, 800));
        assertEquals(120, MixerGridLayoutPolicy.minimumFaderHeightDp(true, 800));
    }
}
