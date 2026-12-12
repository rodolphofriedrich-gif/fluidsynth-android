package com.rodolphofriedrich.fluidsynth;

/** Operações comuns para valores normalizados de controles visuais. */
final class ControlValueUtils {
    private ControlValueUtils() {}

    static float clamp01(float value) {
        return Math.max(0f, Math.min(1f, value));
    }
}
