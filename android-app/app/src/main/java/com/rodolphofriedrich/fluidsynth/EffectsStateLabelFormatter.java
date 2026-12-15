package com.rodolphofriedrich.fluidsynth;

/** Formatação dos rótulos de estado dos parâmetros de efeitos. */
final class EffectsStateLabelFormatter {
    private EffectsStateLabelFormatter() {}

    static String statusText(String presetName, boolean modified) {
        if (presetName != null) {
            return "Predefinição ativa: " + presetName;
        }
        return modified ? "Configuração personalizada" : "Padrão de fábrica";
    }

    static String contentDescription(String effectName, String statusText) {
        return "Estado dos parâmetros de " + effectName + ": " + statusText;
    }
}
