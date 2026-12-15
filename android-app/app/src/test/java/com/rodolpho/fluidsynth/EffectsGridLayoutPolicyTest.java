package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EffectsGridLayoutPolicyTest {
    @Test public void portraitAlwaysUsesTwoColumns() {
        assertEquals(EffectsGridLayoutPolicy.TWO_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(false, 1000));
        assertEquals(EffectsGridLayoutPolicy.TWO_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(false, 520));
    }

    @Test public void landscapeUsesTwoColumnsBelowThreshold() {
        assertEquals(EffectsGridLayoutPolicy.TWO_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(true, 519));
        assertEquals(EffectsGridLayoutPolicy.TWO_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(true, 0));
        assertEquals(EffectsGridLayoutPolicy.TWO_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(true, -1));
    }

    @Test public void landscapeUsesFourColumnsAtAndAboveThreshold() {
        assertEquals(EffectsGridLayoutPolicy.FOUR_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(true, 520));
        assertEquals(EffectsGridLayoutPolicy.FOUR_COLUMNS,
                EffectsGridLayoutPolicy.columnCount(true, 640));
    }
}
