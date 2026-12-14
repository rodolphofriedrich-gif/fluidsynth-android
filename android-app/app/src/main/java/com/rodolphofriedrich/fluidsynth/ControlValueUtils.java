package com.rodolphofriedrich.fluidsynth;

/** Operações comuns para valores normalizados de controles visuais. */
final class ControlValueUtils {
    private ControlValueUtils() {}

    static float clamp01(float value) {
        return MidiSettingsUtils.clampFinite(value, 0f, 1f);
    }
}
