package com.rodolphofriedrich.fluidsynth;

import java.util.Locale;

/**
 * Metadados e conversões dos parâmetros exibidos nas páginas de Reverb e Chorus.
 * Mantém a faixa e a precisão centralizadas fora da camada de interface.
 */
final class EffectParameterSpec {
    private static final String[][] PARAMETER_NAMES = {
        {"Tamanho da sala", "Amortecimento", "Largura", "Nível"},
        {"Vozes", "Nível", "Velocidade", "Profundidade"}
    };

    private static final String[][] UNITS = {
        {"", "", "", ""},
        {"", "", " Hz", " ms"}
    };

    final String name;
    final String unit;
    final float min;
    final float max;
    final float def;
    final int decimals;

    private EffectParameterSpec(String name, String unit, float min, float max,
            float def, int decimals) {
        this.name = name;
        this.unit = unit;
        this.min = min;
        this.max = max;
        this.def = def;
        this.decimals = decimals;
    }

    static EffectParameterSpec[][] createAll() {
        EffectParameterSpec[][] specs = new EffectParameterSpec[PARAMETER_NAMES.length][];
        for (int effect = 0; effect < PARAMETER_NAMES.length; effect++) {
            float[] defaults = EffectsSettingsStore.defaults(effect);
            specs[effect] = new EffectParameterSpec[PARAMETER_NAMES[effect].length];
            for (int parameter = 0; parameter < PARAMETER_NAMES[effect].length; parameter++) {
                specs[effect][parameter] = new EffectParameterSpec(
                        PARAMETER_NAMES[effect][parameter],
                        UNITS[effect][parameter],
                        EffectsSettingsStore.minimum(effect, parameter),
                        EffectsSettingsStore.maximum(effect, parameter),
                        defaults[parameter],
                        EffectsSettingsStore.decimals(effect, parameter));
            }
        }
        return specs;
    }

    float toValue(float normalized) {
        float value = min + (max - min) * Math.max(0f, Math.min(1f, normalized));
        float precision = (float) Math.pow(10, decimals);
        return Math.round(value * precision) / precision;
    }

    float norm(float value) {
        return Math.max(0f, Math.min(1f, (value - min) / (max - min)));
    }

    String format(float value) {
        return format(value, Locale.getDefault());
    }

    String format(float value, Locale locale) {
        return String.format(locale, "%." + decimals + "f%s", value, unit);
    }
}
