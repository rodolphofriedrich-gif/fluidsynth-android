package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

/**
 * Coordena a leitura, aplicação e persistência dos parâmetros globais de efeitos.
 * Mantém a comunicação com o motor encapsulada fora da Activity.
 */
final class EffectsSettingsController {
    private final Context context;
    private final NativeBridge nativeBridge;
    private final EffectsScreen effectsScreen;

    EffectsSettingsController(Context context, NativeBridge nativeBridge,
            EffectsScreen effectsScreen) {
        this.context = context.getApplicationContext();
        this.nativeBridge = nativeBridge;
        this.effectsScreen = effectsScreen;
    }

    void apply(int effect) {
        float[] values = effectsScreen.values(effect);
        if (effect == EffectsScreen.REVERB) {
            nativeBridge.nativeSetReverb(values[0], values[1], values[2], values[3]);
        } else {
            nativeBridge.nativeSetChorus(Math.round(values[0]), values[1], values[2], values[3]);
        }
        EffectsSettingsStore.saveValues(context, effect, values);
    }

    void restore() {
        for (int effect = 0; effect < 2; effect++) {
            float[] values = EffectsSettingsStore.loadValues(context, effect);
            for (int param = 0; param < 4; param++) {
                effectsScreen.setParam(effect, param, values[param]);
            }
            boolean active = EffectsSettingsStore.loadActive(context, effect);
            effectsScreen.setActive(effect, active);
            if (effect == EffectsScreen.REVERB) {
                nativeBridge.nativeSetReverb(values[0], values[1], values[2], values[3]);
                nativeBridge.nativeSetReverbActive(active);
            } else {
                nativeBridge.nativeSetChorus(Math.round(values[0]), values[1], values[2], values[3]);
                nativeBridge.nativeSetChorusActive(active);
            }
        }
    }
}
