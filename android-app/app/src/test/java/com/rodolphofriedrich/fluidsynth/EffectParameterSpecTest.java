package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import java.util.Locale;
import org.junit.Test;

public class EffectParameterSpecTest {
    private static final float DELTA = 0.0001f;

    @Test
    public void createAllPreservesReverbAndChorusMetadata() {
        EffectParameterSpec[][] specs = EffectParameterSpec.createAll();

        assertEquals(2, specs.length);
        assertEquals(4, specs[EffectsScreen.REVERB].length);
        assertEquals(4, specs[EffectsScreen.CHORUS].length);

        assertEquals("Tamanho da sala", specs[EffectsScreen.REVERB][0].name);
        assertEquals("", specs[EffectsScreen.REVERB][0].unit);
        assertEquals("Vozes", specs[EffectsScreen.CHORUS][0].name);
        assertEquals("Velocidade", specs[EffectsScreen.CHORUS][2].name);
        assertEquals(" Hz", specs[EffectsScreen.CHORUS][2].unit);
        assertEquals("Profundidade", specs[EffectsScreen.CHORUS][3].name);
        assertEquals(" ms", specs[EffectsScreen.CHORUS][3].unit);

        for (int effect = 0; effect < specs.length; effect++) {
            float[] defaults = EffectsSettingsStore.defaults(effect);
            for (int parameter = 0; parameter < specs[effect].length; parameter++) {
                EffectParameterSpec spec = specs[effect][parameter];
                assertEquals(EffectsSettingsStore.minimum(effect, parameter), spec.min, DELTA);
                assertEquals(EffectsSettingsStore.maximum(effect, parameter), spec.max, DELTA);
                assertEquals(defaults[parameter], spec.def, DELTA);
                assertEquals(EffectsSettingsStore.decimals(effect, parameter), spec.decimals);
            }
        }
    }

    @Test
    public void normalizedEndpointsAndOutOfRangeValuesAreClamped() {
        EffectParameterSpec roomSize = EffectParameterSpec.createAll()[EffectsScreen.REVERB][0];

        assertEquals(roomSize.min, roomSize.toValue(0f), DELTA);
        assertEquals(roomSize.max, roomSize.toValue(1f), DELTA);
        assertEquals(roomSize.min, roomSize.toValue(-0.5f), DELTA);
        assertEquals(roomSize.max, roomSize.toValue(1.5f), DELTA);
        assertEquals(0f, roomSize.norm(roomSize.min), DELTA);
        assertEquals(1f, roomSize.norm(roomSize.max), DELTA);
        assertEquals(0f, roomSize.norm(roomSize.min - 10f), DELTA);
        assertEquals(1f, roomSize.norm(roomSize.max + 10f), DELTA);
    }

    @Test
    public void normalizedValuesKeepTheConfiguredDecimalPrecision() {
        EffectParameterSpec[][] specs = EffectParameterSpec.createAll();

        assertEquals(0.12f, specs[EffectsScreen.REVERB][0].toValue(0.1025f), DELTA);
        assertEquals(25f, specs[EffectsScreen.CHORUS][0].toValue(0.255f), DELTA);
        assertEquals(33.3f, specs[EffectsScreen.REVERB][2].toValue(0.333f), DELTA);
    }

    @Test
    public void formattingUsesTheRequestedLocaleAndConfiguredPrecision() {
        EffectParameterSpec[][] specs = EffectParameterSpec.createAll();

        assertEquals("0.26", specs[EffectsScreen.REVERB][0].format(0.256f, Locale.US));
        assertEquals("0,26", specs[EffectsScreen.REVERB][0].format(0.256f, Locale.GERMANY));
        assertEquals("1.5 Hz", specs[EffectsScreen.CHORUS][2].format(1.5f, Locale.US));
        assertEquals("1,5 Hz", specs[EffectsScreen.CHORUS][2].format(1.5f, Locale.GERMANY));
        assertEquals("8.0 ms", specs[EffectsScreen.CHORUS][3].format(8f, Locale.US));
        assertEquals("8", specs[EffectsScreen.CHORUS][0].format(8f, Locale.US));
    }
}
