package com.rodolphofriedrich.fluidsynth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class EffectsStateLabelFormatterTest {
    @Test public void selectedPresetTakesPriorityOverModifiedState() {
        assertEquals("Predefinição ativa: Sala",
                EffectsStateLabelFormatter.statusText("Sala", true));
        assertEquals("Predefinição ativa: Sala",
                EffectsStateLabelFormatter.statusText("Sala", false));
    }

    @Test public void modifiedParametersShowCustomConfiguration() {
        assertEquals("Configuração personalizada",
                EffectsStateLabelFormatter.statusText(null, true));
    }

    @Test public void defaultParametersShowFactoryDefault() {
        assertEquals("Padrão de fábrica",
                EffectsStateLabelFormatter.statusText(null, false));
    }

    @Test public void contentDescriptionIdentifiesEffectAndStatus() {
        assertEquals("Estado dos parâmetros de REVERB: Configuração personalizada",
                EffectsStateLabelFormatter.contentDescription(
                        "REVERB", "Configuração personalizada"));
        assertEquals("Estado dos parâmetros de CHORUS: Predefinição ativa: Sala",
                EffectsStateLabelFormatter.contentDescription(
                        "CHORUS", "Predefinição ativa: Sala"));
    }
}
