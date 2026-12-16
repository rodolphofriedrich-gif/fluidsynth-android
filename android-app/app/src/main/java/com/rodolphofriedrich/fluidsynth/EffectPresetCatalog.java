package com.rodolphofriedrich.fluidsynth;

/** Catálogo imutável das predefinições visuais de Reverb e Chorus. */
final class EffectPresetCatalog {
    private static final int[][] LABEL_RESOURCES = {
        {R.string.preset_room_small, R.string.preset_hall, R.string.preset_plate},
        {R.string.preset_chorus_light, R.string.preset_chorus_deep}
    };

    private static final float[][][] VALUES = {
        {
            {.16f, .28f, .5f, .68f},
            {.92f, .32f, 100f, .9f},
            {.58f, .14f, 72f, .82f}
        },
        {
            {3f, 1.4f, .25f, 5f},
            {8f, 4.5f, .65f, 15f}
        }
    };

    private EffectPresetCatalog() {}

    static int count(int effect) {
        checkEffect(effect);
        return VALUES[effect].length;
    }

    static int labelResource(int effect, int preset) {
        checkPreset(effect, preset);
        return LABEL_RESOURCES[effect][preset];
    }

    /** Retorna os quatro valores sem expor o array interno do catálogo. */
    static float[] values(int effect, int preset) {
        checkPreset(effect, preset);
        return VALUES[effect][preset].clone();
    }

    private static void checkEffect(int effect) {
        if (effect < EffectsScreen.REVERB || effect > EffectsScreen.CHORUS) {
            throw new IllegalArgumentException("Efeito inválido: " + effect);
        }
    }

    private static void checkPreset(int effect, int preset) {
        checkEffect(effect);
        if (preset < 0 || preset >= VALUES[effect].length) {
            throw new IllegalArgumentException("Predefinição inválida: " + preset);
        }
    }
}
