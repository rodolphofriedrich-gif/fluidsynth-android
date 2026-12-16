package com.rodolphofriedrich.fluidsynth;

/**
 * Estado puro dos valores e da predefinição selecionada em cada efeito.
 * Não mantém Views nem executa chamadas ao sintetizador.
 */
final class EffectsParameterState {
    private static final float CHANGE_EPSILON = 0.0001f;

    private final EffectParameterSpec[][] specs;
    private final float[][] values;
    private final int[] selectedPresets;

    EffectsParameterState(EffectParameterSpec[][] specifications) {
        if (specifications == null || specifications.length == 0) {
            throw new IllegalArgumentException("É necessário informar os parâmetros dos efeitos");
        }

        specs = new EffectParameterSpec[specifications.length][];
        values = new float[specifications.length][];
        selectedPresets = new int[specifications.length];

        for (int effect = 0; effect < specifications.length; effect++) {
            EffectParameterSpec[] effectSpecs = specifications[effect];
            if (effectSpecs == null || effectSpecs.length == 0) {
                throw new IllegalArgumentException("Efeito sem parâmetros: " + effect);
            }
            specs[effect] = effectSpecs.clone();
            values[effect] = new float[effectSpecs.length];
            selectedPresets[effect] = -1;
            for (int parameter = 0; parameter < effectSpecs.length; parameter++) {
                if (effectSpecs[parameter] == null) {
                    throw new IllegalArgumentException(
                            "Especificação ausente: efeito " + effect + ", parâmetro " + parameter);
                }
                values[effect][parameter] = effectSpecs[parameter].def;
            }
        }
    }

    float value(int effect, int parameter) {
        checkParameter(effect, parameter);
        return values[effect][parameter];
    }

    float[] values(int effect) {
        checkEffect(effect);
        return values[effect].clone();
    }

    /**
     * Armazena o valor normalizado e invalida a predefinição selecionada,
     * pois qualquer edição manual transforma o conjunto em configuração própria.
     */
    float setValue(int effect, int parameter, float value) {
        checkParameter(effect, parameter);
        float safe = EffectsSettingsStore.normalize(effect, parameter, value);
        values[effect][parameter] = safe;
        selectedPresets[effect] = -1;
        return safe;
    }

    int selectedPreset(int effect) {
        checkEffect(effect);
        return selectedPresets[effect];
    }

    void setSelectedPreset(int effect, int preset) {
        checkEffect(effect);
        if (preset < -1 || preset >= EffectPresetCatalog.count(effect)) {
            throw new IllegalArgumentException("Predefinição inválida: " + preset);
        }
        selectedPresets[effect] = preset;
    }

    boolean isModified(int effect) {
        checkEffect(effect);
        for (int parameter = 0; parameter < values[effect].length; parameter++) {
            if (Math.abs(values[effect][parameter] - specs[effect][parameter].def)
                    > CHANGE_EPSILON) {
                return true;
            }
        }
        return false;
    }

    private void checkEffect(int effect) {
        if (effect < 0 || effect >= values.length) {
            throw new IllegalArgumentException("Efeito inválido: " + effect);
        }
    }

    private void checkParameter(int effect, int parameter) {
        checkEffect(effect);
        if (parameter < 0 || parameter >= values[effect].length) {
            throw new IllegalArgumentException("Parâmetro inválido: " + parameter);
        }
    }
}
