package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VelocityCurvePolicyTest {
    @Test public void linearCurvePreservesNoteOnVelocity() {
        for (int velocity = 1; velocity <= 127; velocity++) {
            assertEquals(velocity, VelocityCurvePolicy.apply(
                    velocity, VelocityCurvePolicy.LINEAR));
        }
    }

    @Test public void softCurveRaisesIntermediateVelocities() {
        assertTrue(VelocityCurvePolicy.apply(64, VelocityCurvePolicy.SOFT) > 64);
        assertEquals(1, VelocityCurvePolicy.apply(1, VelocityCurvePolicy.SOFT));
        assertEquals(127, VelocityCurvePolicy.apply(127, VelocityCurvePolicy.SOFT));
    }

    @Test public void hardCurveLowersIntermediateVelocities() {
        assertTrue(VelocityCurvePolicy.apply(64, VelocityCurvePolicy.HARD) < 64);
        assertEquals(1, VelocityCurvePolicy.apply(1, VelocityCurvePolicy.HARD));
        assertEquals(127, VelocityCurvePolicy.apply(127, VelocityCurvePolicy.HARD));
    }

    @Test public void curveAndVelocityInputsAreClamped() {
        assertEquals(VelocityCurvePolicy.LINEAR, VelocityCurvePolicy.normalize(-10));
        assertEquals(VelocityCurvePolicy.HARD, VelocityCurvePolicy.normalize(10));
        assertEquals(1, VelocityCurvePolicy.apply(-20, VelocityCurvePolicy.LINEAR));
        assertEquals(127, VelocityCurvePolicy.apply(200, VelocityCurvePolicy.LINEAR));
    }

    @Test public void eachCurveIsMonotonicAcrossMidiNoteOnRange() {
        for (int curve = VelocityCurvePolicy.LINEAR;
                curve <= VelocityCurvePolicy.HARD; curve++) {
            int previous = VelocityCurvePolicy.apply(1, curve);
            for (int velocity = 2; velocity <= 127; velocity++) {
                int current = VelocityCurvePolicy.apply(velocity, curve);
                assertTrue(current >= previous);
                previous = current;
            }
        }
    }
}
