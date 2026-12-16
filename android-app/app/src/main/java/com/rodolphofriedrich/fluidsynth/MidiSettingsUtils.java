package com.rodolphofriedrich.fluidsynth;

/** Validações comuns para configurações associadas aos 16 canais MIDI. */
final class MidiSettingsUtils {
    private MidiSettingsUtils() {}

    static boolean isValidChannel(int channel) {
        return channel >= 0 && channel < 16;
    }

    static void checkChannel(int channel) {
        if (!isValidChannel(channel)) {
            throw new IllegalArgumentException("Canal MIDI inválido: " + channel);
        }
    }

    static int clampMidiValue(int value) {
        return Math.max(0, Math.min(127, value));
    }

    static float clampFinite(float value, float min, float max) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return min;
        return Math.max(min, Math.min(max, value));
    }
}
