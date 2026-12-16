package com.rodolphofriedrich.fluidsynth;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class TimbreParameterScaleTest {
    @Test public void logarithmicScaleRoundTripsEndpointsAndMidpoint() {
        assertEquals(0f, TimbreParameterScale.toNormalizedLog(20f, 20f, 20000f), 0.0001f);
        assertEquals(1f, TimbreParameterScale.toNormalizedLog(20000f, 20f, 20000f), 0.0001f);
        assertEquals(0.5f, TimbreParameterScale.toNormalizedLog(
                TimbreParameterScale.fromNormalizedLog(0.5f, 20f, 20000f), 20f, 20000f), 0.0001f);
    }

    @Test public void linearScaleRoundTripsAndClamps() {
        assertEquals(0f, TimbreParameterScale.toNormalizedLinear(-10f, 0f, 100f), 0.0001f);
        assertEquals(1f, TimbreParameterScale.toNormalizedLinear(120f, 0f, 100f), 0.0001f);
        assertEquals(50f, TimbreParameterScale.fromNormalizedLinear(0.5f, 0f, 100f), 0.0001f);
        assertEquals(100f, TimbreParameterScale.fromNormalizedLinear(2f, 0f, 100f), 0.0001f);
    }

    @Test public void invalidNormalizedValuesAreSafe() {
        assertEquals(0f, TimbreParameterScale.clampNormalized(Float.NaN), 0f);
        assertEquals(0f, TimbreParameterScale.clampNormalized(Float.NEGATIVE_INFINITY), 0f);
        assertEquals(1f, TimbreParameterScale.clampNormalized(Float.POSITIVE_INFINITY), 0f);
        assertEquals(0.1f, TimbreParameterScale.fromNormalizedLog(Float.NaN, 0.1f, 20f), 0.0001f);
    }

    @Test public void invalidRangesReturnSafeMinimum() {
        assertEquals(0f, TimbreParameterScale.toNormalizedLog(1f, 0f, 20f), 0f);
        assertEquals(5f, TimbreParameterScale.fromNormalizedLog(0.5f, 5f, 5f), 0f);
        assertEquals(5f, TimbreParameterScale.fromNormalizedLinear(0.5f, 5f, 5f), 0f);
    }
}