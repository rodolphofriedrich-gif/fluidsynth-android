package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ControlValueUtilsTest {
    @Test
    public void clamp01KeepsValuesInsideNormalizedRange() {
        assertEquals(0f, ControlValueUtils.clamp01(-0.5f), 0f);
        assertEquals(0f, ControlValueUtils.clamp01(0f), 0f);
        assertEquals(0.5f, ControlValueUtils.clamp01(0.5f), 0f);
        assertEquals(1f, ControlValueUtils.clamp01(1f), 0f);
        assertEquals(1f, ControlValueUtils.clamp01(1.5f), 0f);
    }

    @Test
    public void clamp01RejectsNonFiniteValues() {
        assertEquals(0f, ControlValueUtils.clamp01(Float.NaN), 0f);
        assertEquals(0f, ControlValueUtils.clamp01(Float.POSITIVE_INFINITY), 0f);
        assertEquals(0f, ControlValueUtils.clamp01(Float.NEGATIVE_INFINITY), 0f);
    }
}
