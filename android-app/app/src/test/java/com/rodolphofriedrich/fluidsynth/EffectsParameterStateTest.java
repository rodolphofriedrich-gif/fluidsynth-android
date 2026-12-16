package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

public class EffectsParameterStateTest {
    private static final float DELTA = 0.0001f;

    private EffectsParameterState state;

    @Before
    public void setUp() {
        state = new EffectsParameterState(EffectParameterSpec.createAll());
    }

    @Test
    public void startsWithEachEffectsDefaultsAndNoSelectedPreset() {
        for (int effect = 0; effect < 2; effect++) {
            float[] defaults = EffectsSettingsStore.defaults(effect);
            assertEquals(-1, state.selectedPreset(effect));
            assertFalse(state.isModified(effect));
            for (int parameter = 0; parameter < 4; parameter++) {
                assertEquals(defaults[parameter], state.value(effect, parameter), DELTA);
            }
        }
    }

    @Test
    public void valuesReturnsACopyAndEffectsRemainIndependent() {
        float[] firstRead = state.values(EffectsScreen.REVERB);
        firstRead[0] = 99f;

        assertEquals(.2f, state.value(EffectsScreen.REVERB, 0), DELTA);
        state.setValue(EffectsScreen.REVERB, 0, .75f);

        assertEquals(.75f, state.value(EffectsScreen.REVERB, 0), DELTA);
        assertEquals(3f, state.value(EffectsScreen.CHORUS, 0), DELTA);
        assertFalse(state.isModified(EffectsScreen.CHORUS));
    }

    @Test
    public void setValueNormalizesAndMarksTheEffectAsCustom() {
        state.setSelectedPreset(EffectsScreen.REVERB, 1);

        assertEquals(1, state.selectedPreset(EffectsScreen.REVERB));
        assertEquals(1.2f, state.setValue(EffectsScreen.REVERB, 0, 4f), DELTA);
        assertEquals(1.2f, state.value(EffectsScreen.REVERB, 0), DELTA);
        assertEquals(-1, state.selectedPreset(EffectsScreen.REVERB));
        assertTrue(state.isModified(EffectsScreen.REVERB));
    }

    @Test
    public void normalizationKeepsDecimalPrecisionAndNonFiniteFallback() {
        assertEquals(.26f, state.setValue(EffectsScreen.REVERB, 0, .256f), DELTA);
        assertEquals(.2f, state.setValue(EffectsScreen.REVERB, 0, Float.NaN), DELTA);
        assertEquals(.2f, state.setValue(EffectsScreen.REVERB, 0, Float.POSITIVE_INFINITY), DELTA);
        assertFalse(state.isModified(EffectsScreen.REVERB));
    }

    @Test
    public void selectingAndClearingPresetsDoesNotChangeParameterValues() {
        state.setValue(EffectsScreen.CHORUS, 2, 1.2f);
        float beforeSelection = state.value(EffectsScreen.CHORUS, 2);

        state.setSelectedPreset(EffectsScreen.CHORUS, 1);
        assertEquals(1, state.selectedPreset(EffectsScreen.CHORUS));
        assertEquals(beforeSelection, state.value(EffectsScreen.CHORUS, 2), DELTA);

        state.setSelectedPreset(EffectsScreen.CHORUS, -1);
        assertEquals(-1, state.selectedPreset(EffectsScreen.CHORUS));
        assertTrue(state.isModified(EffectsScreen.CHORUS));
    }

    @Test
    public void restoringDefaultsClearsCustomStateAndPresetSelection() {
        state.setValue(EffectsScreen.CHORUS, 1, 4f);
        state.setSelectedPreset(EffectsScreen.CHORUS, 0);

        float[] defaults = EffectsSettingsStore.defaults(EffectsScreen.CHORUS);
        for (int parameter = 0; parameter < defaults.length; parameter++) {
            state.setValue(EffectsScreen.CHORUS, parameter, defaults[parameter]);
        }

        assertEquals(-1, state.selectedPreset(EffectsScreen.CHORUS));
        assertFalse(state.isModified(EffectsScreen.CHORUS));
    }

    @Test
    public void rejectsInvalidEffectParameterAndPresetIndices() {
        assertThrows(IllegalArgumentException.class,
                () -> state.value(-1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> state.value(EffectsScreen.REVERB, 4));
        assertThrows(IllegalArgumentException.class,
                () -> state.setSelectedPreset(EffectsScreen.REVERB, 3));
        assertThrows(IllegalArgumentException.class,
                () -> state.setSelectedPreset(EffectsScreen.CHORUS, -2));
    }
}
