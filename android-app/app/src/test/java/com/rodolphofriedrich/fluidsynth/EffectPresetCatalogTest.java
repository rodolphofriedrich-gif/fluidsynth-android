package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EffectPresetCatalogTest {
    private static final float DELTA = 0.0001f;

    @Test
    public void catalogKeepsTheExistingPresetCountsAndLabels() {
        assertEquals(3, EffectPresetCatalog.count(EffectsScreen.REVERB));
        assertEquals(2, EffectPresetCatalog.count(EffectsScreen.CHORUS));

        assertEquals(R.string.preset_room_small,
                EffectPresetCatalog.labelResource(EffectsScreen.REVERB, 0));
        assertEquals(R.string.preset_hall,
                EffectPresetCatalog.labelResource(EffectsScreen.REVERB, 1));
        assertEquals(R.string.preset_plate,
                EffectPresetCatalog.labelResource(EffectsScreen.REVERB, 2));
        assertEquals(R.string.preset_chorus_light,
                EffectPresetCatalog.labelResource(EffectsScreen.CHORUS, 0));
        assertEquals(R.string.preset_chorus_deep,
                EffectPresetCatalog.labelResource(EffectsScreen.CHORUS, 1));
    }

    @Test
    public void presetValuesPreserveTheExistingParameterOrderAndValues() {
        assertValues(EffectsScreen.REVERB, 0, .16f, .28f, .5f, .68f);
        assertValues(EffectsScreen.REVERB, 1, .92f, .32f, 100f, .9f);
        assertValues(EffectsScreen.REVERB, 2, .58f, .14f, 72f, .82f);
        assertValues(EffectsScreen.CHORUS, 0, 3f, 1.4f, .25f, 5f);
        assertValues(EffectsScreen.CHORUS, 1, 8f, 4.5f, .65f, 15f);
    }

    @Test
    public void valuesReturnsACopyInsteadOfExposingTheCatalogArray() {
        float[] firstRead = EffectPresetCatalog.values(EffectsScreen.REVERB, 0);
        firstRead[0] = 99f;

        float[] secondRead = EffectPresetCatalog.values(EffectsScreen.REVERB, 0);
        assertEquals(.16f, secondRead[0], DELTA);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidEffectIsRejected() {
        EffectPresetCatalog.count(2);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidPresetIsRejected() {
        EffectPresetCatalog.values(EffectsScreen.CHORUS, 2);
    }

    private static void assertValues(int effect, int preset,
            float first, float second, float third, float fourth) {
        float[] values = EffectPresetCatalog.values(effect, preset);
        assertEquals(4, values.length);
        assertEquals(first, values[0], DELTA);
        assertEquals(second, values[1], DELTA);
        assertEquals(third, values[2], DELTA);
        assertEquals(fourth, values[3], DELTA);
    }
}
